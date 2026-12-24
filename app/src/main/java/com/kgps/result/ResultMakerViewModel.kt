package com.kgps.result

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.IntentSender
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import com.kgps.result.ui.screens.CsvBridgeSessionState
import com.kgps.result.ai.AiChatMessage
import com.kgps.result.ai.AiModelMode
import com.kgps.result.ai.AiRepository
import com.kgps.result.ai.AutoScanResult
import com.kgps.result.ai.BirthCertOfflineTextParser
import com.kgps.result.ai.BirthCertPostProcessor
import com.kgps.result.ai.BirthCertPreprocessor
import com.kgps.result.ai.ClassSheetImportScope
import com.kgps.result.ai.ClassSheetKind
import com.kgps.result.ai.ConfirmedImageStore
import com.kgps.result.ai.DirectGeminiAiRepository
import com.kgps.result.ai.DiscoveredGeminiModel
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.ai.ExtractedClassSheet
import com.kgps.result.ai.ExtractedMarksheet
import com.kgps.result.ai.GeminiApiConfig
import com.kgps.result.ai.GeminiQuotaTracker
import com.kgps.result.ai.ModelRateUsageSnapshot
import com.kgps.result.ai.MultiPageScanQueue
import com.kgps.result.ai.MultiScanProgressState
import com.kgps.result.ai.NormalizedCropBounds
import com.kgps.result.ai.NormalizedCropQuad
import com.kgps.result.ai.PlaceholderAiRepository
import com.kgps.result.ai.PreparedImageStats
import com.kgps.result.ai.QueuedPageStatus
import com.kgps.result.ai.QueuedScanPage
import com.kgps.result.ai.ScanConstraintSolver
import com.kgps.result.ai.ScannedSheetGroup
import com.kgps.result.ai.ScannedSheetMergeHelper
import com.kgps.result.ai.ScannedStudentRow
import com.kgps.result.ai.SheetQrScanner
import com.kgps.result.ai.SheetScanDetection
import com.kgps.result.ai.VisionFilterMode
import com.kgps.result.ai.VisionImageOptimizer
import com.kgps.result.ai.validateScannedStudentRow
import com.kgps.result.backup.AutoBackupManager
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.backup.BackupFileRetentionMode
import com.kgps.result.backup.BackupScheduleConfig
import com.kgps.result.backup.BackupScheduleMode
import com.kgps.result.backup.BackupSystemKind
import com.kgps.result.backup.BackupWorkScheduler
import com.kgps.result.backup.CsvBackupFormat
import com.kgps.result.backup.DriveAuthOutcome
import com.kgps.result.backup.DriveBackupFile
import com.kgps.result.backup.GoogleDriveBackupClient
import com.kgps.result.backup.ModularDriveSyncManager
import com.kgps.result.backup.PhotoArchiveItem
import com.kgps.result.backup.PhotoDriveIndex
import com.kgps.result.backup.RawImportBackupStore
import com.kgps.result.backup.RawImportDriveStatus
import com.kgps.result.backup.RawImportRecord
import com.kgps.result.backup.RawImportSource
import com.kgps.result.backup.RemoteDriveBackupDiscovery
import com.kgps.result.backup.RestoredSchoolSnapshot
import com.kgps.result.backup.StudentPhotoDriveSyncManager
import com.kgps.result.cloud.CloudSessionState
import com.kgps.result.cloud.JoinRequestItem
import com.kgps.result.cloud.LocalUserSchoolGateway
import com.kgps.result.cloud.MemberRole
import com.kgps.result.cloud.SchoolCodePreview
import com.kgps.result.cloud.SchoolDataGateway
import com.kgps.result.cloud.SchoolWorkspace
import com.kgps.result.cloud.SheetTemplateCache
import com.kgps.result.cloud.StudentSyncMeta
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.cloud.UserCloudProfile
import com.kgps.result.cloud.friendlyFirestoreErrorMessage
import com.kgps.result.ui.screens.BatchStudentUpdatePatch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class NavSection(val route: String, val labelBn: String) {
    DASHBOARD("dashboard", "হোম"),
    ROSTER("roster", "শিক্ষার্থী"),
    SHEET("sheet", "নম্বর"),
    OFFICE_HUB("office", "অফিস"),
    STUDIO("studio", "রিপোর্ট স্টুডিও"),
    BLANK_SHEET("blank_sheet", "ফাঁকা ফর্ম / শিট PDF"),
    SEAT_PLAN("seat_plan", "আসন বিন্যাস (সিট প্ল্যান)"),
    TABULATION("tabulation", "ফলাফল টেবিল PDF"),
    RESULT_SUMMARY("result_summary", "ফলাফল সারসংক্ষেপ"),
    TEMPLATE_MAKER("template_maker", "টেমপ্লেট মেকার"),
    ADMIT_CARD("admit_card", "প্রবেশপত্র PDF"),
    TESTIMONIAL("testimonial", "প্রশংসাপত্র মেকার"),
    MONTHLY_RETURN("monthly_return", "মাসিক রিটার্ন"),
    CHILD_SURVEY("child_survey", "শিশু জরিপ"),
    ATTENDANCE("attendance", "হাজিরা"),
    AGE_CALC("age_calc", "বয়স ও তারিখ ক্যালকুলেটর"),
    PERSONAL_LEDGER("personal_ledger", "হিসাব খাতা"),
    ASSISTANT("assistant", "AI সহায়ক"),
    SETTINGS("settings", "সেটিংস")
}

data class CsvImportModalState(
    val isOpen: Boolean = false,
    val initialText: String = ""
)

data class BirthCertScanModalState(
    val isOpen: Boolean = false,
    val selectedBitmap: Bitmap? = null,
    val cropSourceBitmap: Bitmap? = null,
    val originalCropBitmap: Bitmap? = null,
    val needsInitialGalleryCrop: Boolean = false,
    val filterMode: VisionFilterMode = VisionFilterMode.DOCUMENT_CLEAN,
    val autoCleaned: Boolean = false,
    val hasOriginalBackup: Boolean = false,
    val preparedStats: PreparedImageStats? = null,
    val loadingImage: Boolean = false,
    val scanning: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    val extracted: ExtractedBirthCertificate? = null,
    val isDarkThemeDetected: Boolean = false,
    val imageHash: String? = null,
    val isConfirmedAdded: Boolean = false,
    val confirmedNote: String? = null
)

data class AiAssistantState(
    val activeTab: Int = 1,
    val numeralStyle: BlankNumeralStyle = BlankNumeralStyle.BENGALI,
    val onlyImportNewCells: Boolean = false,
    val modelMode: AiModelMode = AiModelMode.GENERAL,
    val contextStudentId: String? = null,
    val chatMessages: List<AiChatMessage> = listOf(
        AiChatMessage(
            id = "welcome-msg",
            isUser = false,
            text = "আসসালামু আলাইকুম! আমি আপনার স্মার্ট বিদ্যালয় সহায়ক। আপনার প্রশ্ন অনুযায়ী শুধু প্রাসঙ্গিক তথ্য (ফলাফল, হাজিরা, শিশু জরিপ, হিসাব খাতা, আর্কাইভ বা মাসিক রিটার্ন) বাছাই করে রঙিন ছক, KPI কার্ড ও বার/পাই/ডোনাট/লাইন চার্টে উত্তর দিতে পারি।",
            modelLabel = "Smart Gemini AI",
            isPlaceholder = false
        )
    ),
    val chatLoading: Boolean = false,
    val chatStageText: String? = null,
    val chatError: String? = null,
    val selectedImageBitmap: Bitmap? = null,
    val cropSourceBitmap: Bitmap? = null,
    val originalCropBitmap: Bitmap? = null,
    val documentEnhance: Boolean = true,
    val filterMode: VisionFilterMode = VisionFilterMode.DOCUMENT_CLEAN,
    val autoCleanedActive: Boolean = false,
    val preparedImageStats: PreparedImageStats? = null,
    val hasOriginalImageBackup: Boolean = false,
    val detectedSheetQr: BlankSheetQrMeta? = null,
    val sheetDetectionSource: String? = null,
    val sheetDetection: SheetScanDetection? = null,
    val resolvedTemplateMeta: BlankSheetQrMeta? = null,
    val resolvedTemplateSource: String? = null,
    val resolvingSheetTemplate: Boolean = false,
    val loadingImage: Boolean = false,
    val loadingStepBn: String? = null,
    val analyzingImage: Boolean = false,
    val analysisError: String? = null,
    val analysisResult: ExtractedMarksheet? = null,
    val classSheetResult: ExtractedClassSheet? = null,
    val scannedGroups: List<ScannedSheetGroup> = emptyList(),
    val activeGroupKey: String? = null,
    val savingClassSheet: Boolean = false,
    val queuedPages: List<QueuedScanPage> = emptyList(),
    val activePageId: String? = null,
    val pendingGalleryCropPageIds: List<String> = emptyList(),
    val multiScanProgress: MultiScanProgressState = MultiScanProgressState()
)

data class SettingsFocusRequest(
    val groupKey: String,
    val tabIndex: Int = 0,
    val focusClassId: Int? = null,
    val nonce: Long = System.currentTimeMillis()
)

data class StartupDriveRestorePromptState(
    val discovery: RemoteDriveBackupDiscovery? = null,
    val needsDriveConsentFirst: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null
)

data class BulkSheetUiState(
    val mode: String = "subject",
    val term: Int = 1,
    val subKey: String = "",
    val navDir: String = "down",
    val useBnDigits: Boolean = true
)

@OptIn(ExperimentalCoroutinesApi::class, kotlinx.coroutines.FlowPreview::class)
class ResultMakerViewModel(
    private val appContext: Context,
    private val cloudRepo: SchoolDataGateway,
    private val autoBackupManager: AutoBackupManager,
    private val contentResolver: ContentResolver,
    val currentUserId: String,
    val currentUserDisplayName: String,
    val currentUserEmail: String,
    private val initialLocalSnapshot: Pair<List<Student>, Settings>? = null,
    val isLocalPreviewMode: Boolean = false,
    private val isBlankSeedInstall: Boolean = false,
    private val onUiFontsChanged: () -> Unit = {},
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val directAiRepository = DirectGeminiAiRepository(appContext)
    private val aiRepository: AiRepository get() = directAiRepository
    private val sampleAiRepository = PlaceholderAiRepository()
    private val sheetTemplateCache = SheetTemplateCache(appContext)
    private val syncedTemplateIdsInSession = mutableSetOf<String>()
    private val preloadedTemplateSchoolKeys = mutableSetOf<String>()
    private var originalMarksheetBitmap: Bitmap? = null
    private var activeMasterBitmap: Bitmap? = null
    private var birthCertOriginalBitmap: Bitmap? = null
    private var birthCertMasterBitmap: Bitmap? = null
    private var loadImageJob: Job? = null
    private var scanQueueJob: Job? = null

    val localSeedCount: Int get() = initialLocalSnapshot?.first?.size ?: 0
    val localSeedSettings: Settings? get() = initialLocalSnapshot?.second

    private val _isSigningOut = MutableStateFlow(false)
    private val _suppressedSchoolId = MutableStateFlow<String?>(null)
    private val _selectedSchoolOverrideId = MutableStateFlow<String?>(null)
    private val _schoolsLoaded = MutableStateFlow(false)
    private val _cloudInitError = MutableStateFlow<String?>(null)
    private val _cloudRetryTrigger = MutableStateFlow(0)

    private val _inSchoolHub = MutableStateFlow(false)
    val inSchoolHub: StateFlow<Boolean> = _inSchoolHub.asStateFlow()

    private val _hubBusy = MutableStateFlow(false)
    val hubBusy: StateFlow<Boolean> = _hubBusy.asStateFlow()

    private val _lookupBusy = MutableStateFlow(false)
    val lookupBusy: StateFlow<Boolean> = _lookupBusy.asStateFlow()

    private val _codePreview = MutableStateFlow<SchoolCodePreview?>(null)
    val codePreview: StateFlow<SchoolCodePreview?> = _codePreview.asStateFlow()

    private val _lookupError = MutableStateFlow<String?>(null)
    val lookupError: StateFlow<String?> = _lookupError.asStateFlow()

    private val _pendingJoinSchoolName = MutableStateFlow<String?>(null)
    private val _pendingJoinSchoolId = MutableStateFlow<String?>(null)

    val backupStatus: StateFlow<AutoBackupStatus> = autoBackupManager.status

    private data class StudentsStreamState(
        val loadedSchoolId: String? = null,
        val hadError: Boolean = false,
        val students: List<Student> = emptyList(),
        val meta: Map<String, StudentSyncMeta> = emptyMap()
    )

    private sealed interface PendingDriveAction {
        data object UploadOnly : PendingDriveAction
        data object EnableAutoAndUpload : PendingDriveAction
        data object ModularSyncNow : PendingDriveAction
        data object PhotoSyncNow : PendingDriveAction
        data object PhotoImportFromDrive : PendingDriveAction
        data object OpenPhotoArchive : PendingDriveAction
        data object CheckStartupRestore : PendingDriveAction
        data object RestoreAllFromDrive : PendingDriveAction
        data object ListFiles : PendingDriveAction
        data class RestoreFile(val fileId: String) : PendingDriveAction
        data object SyncRawImportBackup : PendingDriveAction
    }

    private data class BatchCommitUndoSnapshot(
        val schoolId: String,
        val prevStudents: List<Student>?,
        val prevSettings: Settings?,
        val addedCustomFormRecordId: String? = null
    )

    private val _pendingDriveConsent = MutableStateFlow<IntentSender?>(null)
    val pendingDriveConsent: StateFlow<IntentSender?> = _pendingDriveConsent.asStateFlow()
    private val _pendingDriveAction = MutableStateFlow<PendingDriveAction?>(null)
    private var driveAutoBackupJob: Job? = null
    private var modularDriveSyncJob: Job? = null
    private var photoRosterSyncJob: Job? = null
    private var modularSyncBaselineSchoolId: String? = null
    private var secondaryDriveAutoBackupJob: Job? = null
    private val photoAutoImportAttemptedSchoolIds = mutableSetOf<String>()

    private val _pendingSecondaryDriveConsent = MutableStateFlow<IntentSender?>(null)
    val pendingSecondaryDriveConsent: StateFlow<IntentSender?> = _pendingSecondaryDriveConsent.asStateFlow()
    private var pendingSecondaryEnableOnConsent = false

    private val _startupDriveRestorePrompt = MutableStateFlow<StartupDriveRestorePromptState?>(null)
    val startupDriveRestorePrompt: StateFlow<StartupDriveRestorePromptState?> = _startupDriveRestorePrompt.asStateFlow()

    private val _driveFiles = MutableStateFlow<List<DriveBackupFile>>(emptyList())
    val driveFiles: StateFlow<List<DriveBackupFile>> = _driveFiles.asStateFlow()

    private val _driveFilesLoading = MutableStateFlow(false)
    val driveFilesLoading: StateFlow<Boolean> = _driveFilesLoading.asStateFlow()

    private var photoArchiveAccessToken: String? = null
    private val _photoArchiveOpen = MutableStateFlow(false)
    val photoArchiveOpen: StateFlow<Boolean> = _photoArchiveOpen.asStateFlow()

    private val _photoArchiveLoading = MutableStateFlow(false)
    val photoArchiveLoading: StateFlow<Boolean> = _photoArchiveLoading.asStateFlow()

    private val _photoArchiveError = MutableStateFlow<String?>(null)
    val photoArchiveError: StateFlow<String?> = _photoArchiveError.asStateFlow()

    private val _photoArchiveIndex = MutableStateFlow<PhotoDriveIndex?>(null)
    val photoArchiveIndex: StateFlow<PhotoDriveIndex?> = _photoArchiveIndex.asStateFlow()

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    val userProfile: StateFlow<UserCloudProfile?> = _cloudRetryTrigger
        .flatMapLatest {
            cloudRepo.observeUserProfile()
                .catch { e ->
                    val fsErr = unwrapFirestoreError(e)
                    if (fsErr == null && e is CancellationException) throw e
                    if (!_isSigningOut.value) {
                        _snackbarMessage.value = friendlyFirestoreErrorMessage(fsErr ?: e)
                    }
                    emit(null)
                }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val pendingJoinSchoolName: StateFlow<String?> = combine(
        userProfile,
        _pendingJoinSchoolName
    ) { profile, localPending ->
        localPending?.takeIf { it.isNotBlank() }
            ?: profile?.pendingSchoolName?.takeIf { it.isNotBlank() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val pendingJoinSchoolId: StateFlow<String?> = combine(
        userProfile,
        _pendingJoinSchoolId
    ) { profile, localId ->
        localId?.takeIf { it.isNotBlank() }
            ?: profile?.pendingSchoolId?.takeIf { it.isNotBlank() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val mySchools: StateFlow<List<SchoolWorkspace>> = _cloudRetryTrigger
        .flatMapLatest {
            cloudRepo.observeMySchools()
                .map { list ->
                    _schoolsLoaded.value = true
                    _cloudInitError.value = null
                    list.sortedBy { it.settings.school }
                }
                .catch { e ->
                    val fsErr = unwrapFirestoreError(e)
                    if (fsErr == null && e is CancellationException) throw e
                    _schoolsLoaded.value = true
                    if (!_isSigningOut.value) {
                        _cloudInitError.value = friendlyFirestoreErrorMessage(fsErr ?: e)
                    }
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val activeSchool: StateFlow<SchoolWorkspace?> = combine(
        mySchools,
        userProfile,
        _selectedSchoolOverrideId,
        _suppressedSchoolId
    ) { schools, profile, overrideId, suppressedId ->
        val filtered = if (suppressedId != null) schools.filter { it.id != suppressedId } else schools
        val preferredId = overrideId ?: profile?.activeSchoolId
        filtered.find { it.id == preferredId } ?: filtered.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sessionState: StateFlow<CloudSessionState> = combine(
        _schoolsLoaded,
        mySchools,
        activeSchool,
        _cloudInitError
    ) { loaded, schools, active, err ->
        when {
            !loaded -> CloudSessionState.Loading
            err != null && schools.isEmpty() -> CloudSessionState.Error(err)
            else -> CloudSessionState.Ready(schools, active)
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CloudSessionState.Loading)

    private val studentsAndMetaFlow: StateFlow<StudentsStreamState> =
        combine(
            activeSchool.map { it?.id }.distinctUntilChanged(),
            _cloudRetryTrigger
        ) { schoolId, _ -> schoolId }
            .flatMapLatest { schoolId ->
                if (schoolId.isNullOrBlank()) {
                    flowOf(StudentsStreamState(loadedSchoolId = null, hadError = false))
                } else {
                    cloudRepo.observeSchoolStudents(schoolId)
                        .map { (list, meta) ->
                            StudentsStreamState(
                                loadedSchoolId = schoolId,
                                hadError = false,
                                students = list,
                                meta = meta
                            )
                        }
                        .catch { e ->
                            val fsErr = unwrapFirestoreError(e)
                            if (fsErr == null && e is CancellationException) throw e
                            if (!_isSigningOut.value && _suppressedSchoolId.value != schoolId) {
                                _snackbarMessage.value = friendlyFirestoreErrorMessage(fsErr ?: e)
                            }
                            emit(StudentsStreamState(loadedSchoolId = null, hadError = true))
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, StudentsStreamState())

    val students: StateFlow<List<Student>> = studentsAndMetaFlow
        .map { it.students }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val studentSyncMeta: StateFlow<Map<String, StudentSyncMeta>> = studentsAndMetaFlow
        .map { it.meta }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    private val _localPdfFontOverride = MutableStateFlow(Repo.loadPdfFontOverride(appContext))
    private val _localPdfEnglishFontOverride = MutableStateFlow(Repo.loadPdfEnglishFontOverride(appContext))
    private val _localSchoolAddressOverride = MutableStateFlow(Repo.loadSchoolAddressOverride(appContext))
    private val _optimisticResultRules = MutableStateFlow<ResultEvaluationRules?>(null)

    val settings: StateFlow<Settings> = combine(
        activeSchool,
        _localPdfFontOverride,
        _localPdfEnglishFontOverride,
        _localSchoolAddressOverride,
        _optimisticResultRules
    ) { school, localFont, localEnFont, localAddress, optimisticRules ->
        val base = school?.settings ?: DEFAULT_SETTINGS
        val decodedBase = decodePdfFontPair(base.pdfFont, base.pdfEnglishFont)
        val effectiveFont = localFont?.takeIf { id -> BENGALI_PDF_FONT_LIST.any { it.id == id } }
            ?: decodedBase.bengaliFontId
        val effectiveEnFont = localEnFont?.takeIf { id -> ENGLISH_PDF_FONT_LIST.any { it.id == id } }
            ?: decodedBase.englishFontId
        val effectiveAddress = localAddress ?: base.schoolAddress
        val st = base.copy(
            pdfFont = effectiveFont,
            pdfEnglishFont = effectiveEnFont,
            schoolAddress = effectiveAddress,
            resultRules = optimisticRules ?: base.resultRules
        )
        SchoolClassRegistry.update(st.customClasses)
        MarkPrecisionRegistry.update(st.resultRules.markDecimalPrecision)
        st
    }.stateIn(viewModelScope, SharingStarted.Eagerly, DEFAULT_SETTINGS)

    val multiYearState: StateFlow<MultiYearWorkspaceState> = combine(
        activeSchool.map { it?.id }.distinctUntilChanged(),
        _cloudRetryTrigger
    ) { schoolId, _ -> schoolId }
        .flatMapLatest { schoolId ->
            if (schoolId.isNullOrBlank()) {
                flowOf(MultiYearWorkspaceState())
            } else {
                cloudRepo.observeAcademicSessions(schoolId)
                    .catch { emit(MultiYearWorkspaceState()) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, MultiYearWorkspaceState())

    val currentAcademicYear: StateFlow<String> = combine(
        multiYearState,
        settings
    ) { state, st ->
        if (state.sessions.isEmpty()) st.year.ifBlank { "২০২৬" }
        else state.currentAcademicYear.ifBlank { st.year.ifBlank { "২০২৬" } }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "২০২৬")

    val selectedAcademicYear: StateFlow<String> = combine(
        multiYearState,
        settings
    ) { state, st ->
        if (state.sessions.isEmpty()) st.year.ifBlank { "২০২৬" }
        else state.selectedAcademicYear.ifBlank {
            state.currentAcademicYear.ifBlank { st.year.ifBlank { "২০২৬" } }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, "২০২৬")

    val availableAcademicYears: StateFlow<List<String>> = combine(
        multiYearState,
        currentAcademicYear,
        selectedAcademicYear
    ) { state, cur, sel ->
        val ordered = mutableListOf<String>()
        val seenKeys = mutableSetOf<String>()
        fun addIfUnique(y: String) {
            val clean = y.trim()
            if (clean.isEmpty()) return
            val key = AcademicYearEngine.canonicalYearKey(clean).lowercase()
            if (key.isNotEmpty() && seenKeys.add(key)) {
                ordered.add(clean)
            }
        }
        addIfUnique(cur)
        state.sessions
            .sortedByDescending {
                AcademicYearEngine.canonicalYearKey(it.year).filter { c -> c.isDigit() }.toIntOrNull() ?: 0
            }
            .forEach { addIfUnique(it.year) }
        addIfUnique(sel)
        ordered
    }.stateIn(viewModelScope, SharingStarted.Eagerly, listOf("২০২৬"))

    val isViewingArchivedYear: StateFlow<Boolean> = combine(
        selectedAcademicYear,
        currentAcademicYear
    ) { selected, current ->
        !AcademicYearEngine.isSameYear(selected, current)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _unlockedArchivedYears = MutableStateFlow<Set<String>>(emptySet())

    val isArchivedYearUnlocked: StateFlow<Boolean> = combine(
        selectedAcademicYear,
        isViewingArchivedYear,
        _unlockedArchivedYears
    ) { selected, isArchived, unlockedKeys ->
        isArchived && AcademicYearEngine.canonicalYearKey(selected).lowercase() in unlockedKeys
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val isYearEditLocked: StateFlow<Boolean> = combine(
        isViewingArchivedYear,
        isArchivedYearUnlocked
    ) { isArchived, isUnlocked ->
        isArchived && !isUnlocked
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val _pendingUnlockYearPrompt = MutableStateFlow<String?>(null)
    val pendingUnlockYearPrompt: StateFlow<String?> = _pendingUnlockYearPrompt.asStateFlow()

    private val _promotionWizardOpen = MutableStateFlow(false)
    val promotionWizardOpen: StateFlow<Boolean> = _promotionWizardOpen.asStateFlow()

    val selectedYearLeavers: StateFlow<List<ArchivedStudentRecord>> = combine(
        multiYearState,
        selectedAcademicYear
    ) { state, selected ->
        state.sessions
            .firstOrNull { AcademicYearEngine.isSameYear(it.year, selected) }
            ?.archivedLeavers
            .orEmpty()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allLeaversAcrossYears: StateFlow<List<ArchivedStudentRecord>> = multiYearState
        .map { state ->
            state.sessions
                .flatMap { it.archivedLeavers }
                .distinctBy { "${it.student.id}|${AcademicYearEngine.canonicalYearKey(it.exitYear)}" }
                .sortedWith(
                    compareByDescending<ArchivedStudentRecord> {
                        AcademicYearEngine.canonicalYearKey(it.exitYear).filter { c -> c.isDigit() }.toIntOrNull() ?: 0
                    }.thenByDescending { it.recordedAtMs }
                        .thenBy { it.finalRoll }
                        .thenBy { it.student.name }
                )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val hasPromotionHistoryInYear: StateFlow<Boolean> = students
        .map { list -> list.any { it.x.containsKey(X_KEY_PROMO_STATUS) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val joinRequests: StateFlow<List<JoinRequestItem>> =
        activeSchool
            .map { school ->
                if (school != null && school.isAdmin(currentUserId)) school.id else null
            }
            .distinctUntilChanged()
            .flatMapLatest { adminSchoolId ->
                if (adminSchoolId.isNullOrBlank()) {
                    flowOf(emptyList())
                } else {
                    cloudRepo.observeJoinRequests(adminSchoolId, currentUserId)
                        .catch { e ->
                            val fsErr = unwrapFirestoreError(e)
                            if (fsErr == null && e is CancellationException) throw e
                            emit(emptyList())
                        }
                }
            }
            .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private fun restoreSavedSection(key: String, default: NavSection): NavSection {
        val raw = savedStateHandle.get<String>(key) ?: return default
        return runCatching { NavSection.valueOf(raw) }.getOrDefault(default)
    }

    private fun restoreNullableSavedSection(key: String): NavSection? {
        val raw = savedStateHandle.get<String>(key) ?: return null
        return runCatching { NavSection.valueOf(raw) }.getOrNull()
    }

    private val _selectedClass = MutableStateFlow(
        (savedStateHandle.get<Int>("nav_selected_class") ?: 1).coerceIn(1, 20)
    )
    val selectedClass: StateFlow<Int> = _selectedClass.asStateFlow()

    private val _currentSection = MutableStateFlow(
        restoreSavedSection("nav_current_section", NavSection.DASHBOARD)
    )
    val currentSection: StateFlow<NavSection> = _currentSection.asStateFlow()

    private val _editingStudent = MutableStateFlow<Student?>(null)
    val editingStudent: StateFlow<Student?> = _editingStudent.asStateFlow()

    private val _editReturnSection = MutableStateFlow(
        restoreSavedSection("nav_edit_return_section", NavSection.DASHBOARD)
    )
    val editReturnSection: StateFlow<NavSection> = _editReturnSection.asStateFlow()

    private val _toolReturnSection = MutableStateFlow(
        restoreSavedSection("nav_tool_return_section", NavSection.DASHBOARD)
    )
    private val _settingsReturnSection = MutableStateFlow<NavSection?>(
        restoreNullableSavedSection("nav_settings_return_section")
    )
    private val _tabulationLaunchOverride = MutableStateFlow<TabulationLaunchOverride?>(null)
    val tabulationLaunchOverride: StateFlow<TabulationLaunchOverride?> = _tabulationLaunchOverride.asStateFlow()

    private val _settingsFocusRequest = MutableStateFlow<SettingsFocusRequest?>(null)
    val settingsFocusRequest: StateFlow<SettingsFocusRequest?> = _settingsFocusRequest.asStateFlow()

    private val _signatureVersion = MutableStateFlow(0)
    val signatureVersion: StateFlow<Int> = _signatureVersion.asStateFlow()

    private val _studioStudentId = MutableStateFlow(savedStateHandle.get<String>("nav_studio_student_id"))
    val studioStudentId: StateFlow<String?> = _studioStudentId.asStateFlow()

    private val _csvImportState = MutableStateFlow(CsvImportModalState())
    val csvImportState: StateFlow<CsvImportModalState> = _csvImportState.asStateFlow()

    private val _csvBridgeSession = MutableStateFlow(CsvBridgeSessionState())
    val csvBridgeSession: StateFlow<CsvBridgeSessionState> = _csvBridgeSession.asStateFlow()

    fun updateCsvBridgeSession(state: CsvBridgeSessionState) {
        _csvBridgeSession.value = state
    }

    fun clearCsvBridgeSession() {
        _csvBridgeSession.value = CsvBridgeSessionState()
    }

    private val _changeLogs = MutableStateFlow<List<ActivityChangeLogEntry>>(emptyList())
    val changeLogs: StateFlow<List<ActivityChangeLogEntry>> = _changeLogs.asStateFlow()

    private val _rawImportRecords = MutableStateFlow<List<RawImportRecord>>(emptyList())
    val rawImportRecords: StateFlow<List<RawImportRecord>> = _rawImportRecords.asStateFlow()

    private val _rawImportDriveStatus = MutableStateFlow(
        RawImportDriveStatus(retentionDays = RawImportBackupStore.loadRetentionDays(appContext))
    )
    val rawImportDriveStatus: StateFlow<RawImportDriveStatus> = _rawImportDriveStatus.asStateFlow()

    fun saveRawImportCopy(
        source: RawImportSource,
        labelBn: String,
        rawText: String
    ) {
        val school = activeSchool.value ?: return
        val cleanText = rawText.trim()
        if (cleanText.isEmpty()) return
        val retention = RawImportBackupStore.loadRetentionDays(appContext)
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                RawImportBackupStore.append(
                    context = appContext,
                    schoolId = school.id,
                    source = source,
                    labelBn = labelBn,
                    rawText = rawText,
                    retentionDays = retention
                )
            }
            if (activeSchool.value?.id == school.id) {
                _rawImportRecords.value = updated
                _rawImportDriveStatus.update { it.copy(retentionDays = retention, recordCount = updated.size) }
            }
            syncRawImportBackupWithDrive(interactive = false)
        }
    }

    fun setRawImportRetentionDays(days: Int) {
        val safeDays = RawImportBackupStore.saveRetentionDays(appContext, days)
        val school = activeSchool.value
        _rawImportDriveStatus.update { it.copy(retentionDays = safeDays, lastError = null) }
        if (school == null) {
            showMessage("কাঁচা স্ক্যান ব্যাকআপের মেয়াদ ${bn(safeDays.toString())} দিন করা হয়েছে")
            return
        }
        viewModelScope.launch {
            val pruned = withContext(Dispatchers.IO) {
                RawImportBackupStore.loadPruned(appContext, school.id, safeDays)
            }
            if (activeSchool.value?.id == school.id) {
                _rawImportRecords.value = pruned
                _rawImportDriveStatus.update { it.copy(retentionDays = safeDays, recordCount = pruned.size) }
            }
            showMessage("কাঁচা স্ক্যান ব্যাকআপের মেয়াদ ${bn(safeDays.toString())} দিন নির্ধারিত হয়েছে")
            syncRawImportBackupWithDrive(interactive = false)
        }
    }

    fun deleteRawImportRecord(recordId: String) {
        val school = activeSchool.value ?: return
        val retention = RawImportBackupStore.loadRetentionDays(appContext)
        viewModelScope.launch {
            val updated = withContext(Dispatchers.IO) {
                RawImportBackupStore.deleteById(appContext, school.id, recordId, retention)
            }
            if (activeSchool.value?.id == school.id) {
                _rawImportRecords.value = updated
                _rawImportDriveStatus.update { it.copy(recordCount = updated.size) }
            }
            // Push updated file (without re-importing the deleted record) if already authorized
            when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                is DriveAuthOutcome.Authorized -> {
                    val fileName = RawImportBackupStore.driveFileNameForSchool(school.joinCode, school.id)
                    val nowMs = System.currentTimeMillis()
                    val json = RawImportBackupStore.encodeBackupJson(updated, retention, nowMs)
                    GoogleDriveBackupClient.uploadBackupJson(auth.accessToken, fileName, json)
                        .onSuccess {
                            RawImportBackupStore.saveLastSyncMeta(appContext, school.id, nowMs, fileName)
                            if (activeSchool.value?.id == school.id) {
                                _rawImportDriveStatus.update {
                                    it.copy(lastSyncedMs = nowMs, lastFileName = fileName, lastError = null, recordCount = updated.size)
                                }
                            }
                        }
                }
                else -> Unit
            }
            showMessage("কাঁচা ইমপোর্ট কপি মুছে ফেলা হয়েছে")
        }
    }

    fun syncRawImportBackupWithDrive(interactive: Boolean = true) {
        val school = activeSchool.value ?: run {
            if (interactive) showMessage("কোনো বিদ্যালয় নির্বাচিত নেই")
            return
        }
        if (_rawImportDriveStatus.value.syncing) return
        viewModelScope.launch {
            when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                is DriveAuthOutcome.Authorized -> {
                    performRawImportDriveSyncWithToken(school, auth.accessToken, interactive)
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    if (interactive) {
                        _pendingDriveAction.value = PendingDriveAction.SyncRawImportBackup
                        _pendingDriveConsent.value = auth.intentSender
                    } else {
                        _rawImportDriveStatus.update {
                            it.copy(lastError = "Drive অনুমতি দিন — সেটিংস বা ইতিহাস ট্যাব থেকে \"এখনই সিঙ্ক\" চাপুন")
                        }
                    }
                }
                is DriveAuthOutcome.Failed -> {
                    _rawImportDriveStatus.update { it.copy(lastError = auth.message) }
                    if (interactive) showMessage(auth.message)
                }
            }
        }
    }

    private suspend fun performRawImportDriveSyncWithToken(
        school: SchoolWorkspace,
        accessToken: String,
        interactive: Boolean
    ) {
        val retention = RawImportBackupStore.loadRetentionDays(appContext)
        val fileName = RawImportBackupStore.driveFileNameForSchool(school.joinCode, school.id)
        _rawImportDriveStatus.update { it.copy(syncing = true, lastError = null, lastFileName = fileName) }
        try {
            val nowMs = System.currentTimeMillis()
            val local = withContext(Dispatchers.IO) {
                RawImportBackupStore.loadPruned(appContext, school.id, retention, nowMs)
            }
            val remoteRaw = GoogleDriveBackupClient.downloadBackupFileByName(accessToken, fileName).getOrNull()
            val remote = if (remoteRaw.isNullOrBlank()) emptyList() else RawImportBackupStore.decodeBackupJson(remoteRaw)
            val merged = RawImportBackupStore.mergeAndPrune(local, remote, retention, nowMs)
            withContext(Dispatchers.IO) {
                RawImportBackupStore.replaceAll(appContext, school.id, merged, retention, nowMs)
            }
            val json = RawImportBackupStore.encodeBackupJson(merged, retention, nowMs)
            GoogleDriveBackupClient.uploadBackupJson(accessToken, fileName, json)
                .onSuccess {
                    RawImportBackupStore.saveLastSyncMeta(appContext, school.id, nowMs, fileName)
                    if (activeSchool.value?.id == school.id) {
                        _rawImportRecords.value = merged
                        _rawImportDriveStatus.value = RawImportDriveStatus(
                            retentionDays = retention,
                            syncing = false,
                            lastSyncedMs = nowMs,
                            lastFileName = fileName,
                            lastError = null,
                            recordCount = merged.size
                        )
                    }
                    if (interactive) {
                        showMessage("কাঁচা ইমপোর্ট ফাইল Drive-এ সিঙ্ক হয়েছে (${bn(merged.size.toString())}টি কপি)")
                    }
                }
                .onFailure { err ->
                    val msg = err.localizedMessage ?: "কাঁচা ইমপোর্ট Drive সিঙ্ক ব্যর্থ হয়েছে"
                    _rawImportDriveStatus.update { it.copy(syncing = false, lastError = msg) }
                    if (interactive) showMessage(msg)
                }
        } catch (e: Exception) {
            val msg = e.localizedMessage ?: "কাঁচা ইমপোর্ট Drive সিঙ্ক ব্যর্থ হয়েছে"
            _rawImportDriveStatus.update { it.copy(syncing = false, lastError = msg) }
            if (interactive) showMessage(msg)
        }
    }

    private fun recordStudentListDiff(
        schoolId: String,
        prevList: List<Student>,
        nextList: List<Student>,
        source: ChangeLogSource
    ) {
        val currentSettings = settings.value
        val entries = ActivityChangeLogStore.diffStudents(
            schoolId = schoolId,
            prevList = prevList,
            nextList = nextList,
            source = source,
            settings = currentSettings
        )
        if (entries.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = ActivityChangeLogStore.append(appContext, schoolId, entries)
            if (activeSchool.value?.id == schoolId) {
                _changeLogs.value = updated
            }
        }
    }

    private fun recordChangeEntries(
        schoolId: String,
        entries: List<ActivityChangeLogEntry>
    ) {
        if (entries.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val updated = ActivityChangeLogStore.append(appContext, schoolId, entries)
            if (activeSchool.value?.id == schoolId) {
                _changeLogs.value = updated
            }
        }
    }

    fun logPreviewFieldChange(
        source: ChangeLogSource,
        cls: Int,
        roll: Int,
        studentName: String,
        studentId: String = "",
        fieldType: String,
        fieldKey: String,
        fieldLabelBn: String,
        oldValue: String,
        newValue: String
    ) {
        val schoolId = activeSchool.value?.id?.trim().orEmpty()
        if (schoolId.isEmpty()) return
        val cleanOld = oldValue.trim()
        val cleanNew = newValue.trim()
        if (cleanOld == cleanNew) return
        val matchedId = studentId.ifBlank {
            if (roll > 0) students.value.firstOrNull { it.cls == cls && it.roll == roll }?.id.orEmpty() else ""
        }
        val entry = ActivityChangeLogEntry(
            schoolId = schoolId,
            timestampMs = System.currentTimeMillis(),
            source = source,
            studentId = matchedId,
            cls = cls,
            roll = roll,
            studentName = studentName.trim(),
            fieldType = fieldType,
            fieldKey = fieldKey,
            fieldLabelBn = fieldLabelBn.ifBlank {
                ActivityChangeLogStore.friendlyFieldLabelBn(fieldType, fieldKey, settings.value)
            },
            oldValue = cleanOld,
            newValue = cleanNew,
            isPreviewOnly = true
        )
        viewModelScope.launch(Dispatchers.IO) {
            val updated = ActivityChangeLogStore.appendPreviewCoalesced(appContext, schoolId, entry)
            if (activeSchool.value?.id == schoolId) {
                _changeLogs.value = updated
            }
        }
    }

    private fun resolveLogTargetStudent(entry: ActivityChangeLogEntry): Student? {
        val list = students.value
        if (entry.studentId.isNotBlank()) {
            list.firstOrNull { it.id == entry.studentId }?.let { return it }
        }
        if (entry.cls > 0 && entry.roll > 0) {
            return list.firstOrNull { it.cls == entry.cls && it.roll == entry.roll }
        }
        return null
    }

    fun restoreChangeLogEntry(entry: ActivityChangeLogEntry) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        val nowMs = System.currentTimeMillis()
        when (entry.fieldType) {
            "student_removed" -> {
                val decoded = entry.deletedStudentJson?.let { ActivityChangeLogStore.decodeStudentJson(it) }
                if (decoded == null) {
                    showMessage("মুছে ফেলা শিক্ষার্থীর পূর্বের ব্যাকআপ পাওয়া যায়নি")
                    return
                }
                if (!perm.canManageStudents || !perm.canAccessClass(decoded.cls)) {
                    showMessage("এই শিক্ষার্থী রিস্টোর করার অনুমতি আপনার নেই")
                    return
                }
                viewModelScope.launch {
                    cloudRepo.upsertStudent(school.id, decoded, null)
                        .onSuccess {
                            val followUp = ActivityChangeLogEntry(
                                schoolId = school.id,
                                timestampMs = nowMs,
                                source = ChangeLogSource.LOG_RESTORE,
                                studentId = decoded.id,
                                cls = decoded.cls,
                                roll = decoded.roll,
                                studentName = decoded.name,
                                fieldType = "student_added",
                                fieldKey = "student",
                                fieldLabelBn = "শিক্ষার্থী পুনরুদ্ধার (রিস্টোর)",
                                oldValue = "",
                                newValue = decoded.name.ifBlank { "রোল ${bn(decoded.roll.toString())}" }
                            )
                            val updatedLogs = withContext(Dispatchers.IO) {
                                ActivityChangeLogStore.markRestoredAndAppend(appContext, school.id, entry.id, listOf(followUp), nowMs)
                            }
                            _changeLogs.value = updatedLogs
                            showMessage("${decoded.name.ifBlank { "শিক্ষার্থী" }} পুনরুদ্ধার করা হয়েছে")
                        }
                        .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
                }
            }

            "student_added" -> {
                val target = resolveLogTargetStudent(entry)
                if (target == null) {
                    showMessage("সংশ্লিষ্ট শিক্ষার্থী আর তালিকায় নেই")
                    return
                }
                if (!perm.canManageStudents || !perm.canAccessClass(target.cls)) {
                    showMessage("এই পরিবর্তন ফিরিয়ে নেওয়ার অনুমতি আপনার নেই")
                    return
                }
                if (_studioStudentId.value == target.id) _studioStudentId.value = null
                viewModelScope.launch {
                    cloudRepo.deleteStudent(school.id, target.id)
                        .onSuccess {
                            val followUp = ActivityChangeLogEntry(
                                schoolId = school.id,
                                timestampMs = nowMs,
                                source = ChangeLogSource.LOG_RESTORE,
                                studentId = target.id,
                                cls = target.cls,
                                roll = target.roll,
                                studentName = target.name,
                                fieldType = "student_removed",
                                fieldKey = "student",
                                fieldLabelBn = "যোগ বাতিল (রিস্টোর)",
                                oldValue = target.name.ifBlank { "রোল ${bn(target.roll.toString())}" },
                                newValue = "",
                                deletedStudentJson = ActivityChangeLogStore.encodeStudentJson(target)
                            )
                            val updatedLogs = withContext(Dispatchers.IO) {
                                ActivityChangeLogStore.markRestoredAndAppend(appContext, school.id, entry.id, listOf(followUp), nowMs)
                            }
                            _changeLogs.value = updatedLogs
                            showMessage("${entry.fieldLabelBn} আগের অবস্থায় ফেরানো হয়েছে")
                        }
                        .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
                }
            }

            else -> {
                val target = resolveLogTargetStudent(entry)
                if (target == null) {
                    showMessage("সংশ্লিষ্ট শিক্ষার্থী খুঁজে পাওয়া যায়নি (হয়তো এখনও ইমপোর্ট করা হয়নি)")
                    return
                }
                val applied = ActivityChangeLogStore.applyFieldChangeToStudent(target, entry, entry.oldValue, settings.value)
                    .getOrElse { err ->
                        showMessage(err.message ?: "আগের মান পুনরুদ্ধার করা যায়নি")
                        return
                    }
                val safeStudent = sanitizeStudentForPermissions(applied, target, perm)
                if (safeStudent == null) {
                    showMessage("এই ফিল্ডটি পুনরুদ্ধার করার অনুমতি আপনার নেই")
                    return
                }
                val stamped = StudentAuditHelper.stampForSave(safeStudent, target, perm.canManageStudents, nowMs)
                viewModelScope.launch {
                    cloudRepo.upsertStudent(school.id, stamped, target)
                        .onSuccess {
                            val followUp = ActivityChangeLogStore.diffStudents(
                                schoolId = school.id,
                                prevList = listOf(target),
                                nextList = listOf(stamped),
                                source = ChangeLogSource.LOG_RESTORE,
                                settings = settings.value,
                                timestampMs = nowMs
                            )
                            val updatedLogs = withContext(Dispatchers.IO) {
                                ActivityChangeLogStore.markRestoredAndAppend(appContext, school.id, entry.id, followUp, nowMs)
                            }
                            _changeLogs.value = updatedLogs
                            showMessage("${entry.fieldLabelBn} আগের মানে (${entry.oldValue.ifBlank { "ফাঁকা" }}) ফেরানো হয়েছে")
                        }
                        .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
                }
            }
        }
    }

    fun editChangeLogEntryValue(
        entry: ActivityChangeLogEntry,
        newRawValue: String,
        onDone: (errorBn: String?) -> Unit
    ) {
        if (!ensureYearUnlockedForEdit()) {
            onDone("এই শিক্ষাবর্ষ সম্পাদনার জন্য লক করা আছে")
            return
        }
        val school = activeSchool.value ?: run {
            onDone("কোনো বিদ্যালয় নির্বাচিত নেই")
            return
        }
        val target = resolveLogTargetStudent(entry) ?: run {
            onDone("সংশ্লিষ্ট শিক্ষার্থী খুঁজে পাওয়া যায়নি")
            return
        }
        val applied = ActivityChangeLogStore.applyFieldChangeToStudent(target, entry, newRawValue, settings.value)
            .getOrElse { err ->
                onDone(err.message ?: "সঠিক মান লিখুন")
                return
            }
        val perm = school.permissionsFor(currentUserId)
        val safeStudent = sanitizeStudentForPermissions(applied, target, perm)
        if (safeStudent == null) {
            onDone("এই ফিল্ডটি সম্পাদনার অনুমতি আপনার নেই")
            return
        }
        val nowMs = System.currentTimeMillis()
        val stamped = StudentAuditHelper.stampForSave(safeStudent, target, perm.canManageStudents, nowMs)
        viewModelScope.launch {
            cloudRepo.upsertStudent(school.id, stamped, target)
                .onSuccess {
                    val followUp = ActivityChangeLogStore.diffStudents(
                        schoolId = school.id,
                        prevList = listOf(target),
                        nextList = listOf(stamped),
                        source = ChangeLogSource.LOG_EDIT,
                        settings = settings.value,
                        timestampMs = nowMs
                    )
                    if (followUp.isNotEmpty()) {
                        val updatedLogs = withContext(Dispatchers.IO) {
                            ActivityChangeLogStore.append(appContext, school.id, followUp)
                        }
                        _changeLogs.value = updatedLogs
                    }
                    showMessage("${entry.fieldLabelBn} হালনাগাদ হয়েছে")
                    onDone(null)
                }
                .onFailure { e ->
                    onDone(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    private val _basicStudentImportState = MutableStateFlow(CsvImportModalState())
    val basicStudentImportState: StateFlow<CsvImportModalState> = _basicStudentImportState.asStateFlow()

    private val _birthCertScanState = MutableStateFlow(BirthCertScanModalState())
    val birthCertScanState: StateFlow<BirthCertScanModalState> = _birthCertScanState.asStateFlow()
    private val _birthCertSurveyFillMode = MutableStateFlow(false)
    val birthCertSurveyFillMode: StateFlow<Boolean> = _birthCertSurveyFillMode.asStateFlow()
    private var birthCertLoadJob: Job? = null
    private var birthCertScanJob: Job? = null

    private val _batchEditOpen = MutableStateFlow(false)
    val batchEditOpen: StateFlow<Boolean> = _batchEditOpen.asStateFlow()

    private val _batchEditInitialClass = MutableStateFlow<Int?>(null)
    val batchEditInitialClass: StateFlow<Int?> = _batchEditInitialClass.asStateFlow()

    private val reportPrefs = appContext.getSharedPreferences("kgps_report_prefs", Context.MODE_PRIVATE)
    private val _includeClassHighestInReport = MutableStateFlow(
        reportPrefs.getBoolean("include_class_highest", false)
    )
    val includeClassHighestInReport: StateFlow<Boolean> = _includeClassHighestInReport.asStateFlow()

    private val _includeSummaryTableInReport = MutableStateFlow(
        reportPrefs.getBoolean("include_summary_table", false)
    )
    val includeSummaryTableInReport: StateFlow<Boolean> = _includeSummaryTableInReport.asStateFlow()

    private val _summaryTableColumns = MutableStateFlow(
        ReportSummaryColumn.deserializeList(reportPrefs.getString("summary_table_columns", null))
    )
    val summaryTableColumns: StateFlow<List<ReportSummaryColumn>> = _summaryTableColumns.asStateFlow()

    private val _showCoverAddressInReport = MutableStateFlow(
        reportPrefs.getBoolean("show_cover_address", true)
    )
    val showCoverAddressInReport: StateFlow<Boolean> = _showCoverAddressInReport.asStateFlow()

    private val _reportDesign = MutableStateFlow(
        ReportCardDesign.fromId(reportPrefs.getString("report_design", null))
    )
    val reportDesign: StateFlow<ReportCardDesign> = _reportDesign.asStateFlow()

    private val _singleTermReportTerm = MutableStateFlow(
        reportPrefs.getInt("single_term_report_term", 1).coerceIn(1, 3)
    )
    val singleTermReportTerm: StateFlow<Int> = _singleTermReportTerm.asStateFlow()

    private val _singleTermEstablishedYear = MutableStateFlow(
        reportPrefs.getString("single_term_established_year", "").orEmpty()
    )
    val singleTermEstablishedYear: StateFlow<String> = _singleTermEstablishedYear.asStateFlow()

    private val _singleTermShowHeadmasterSignature = MutableStateFlow(
        reportPrefs.getBoolean("single_term_show_hm_sig", true)
    )
    val singleTermShowHeadmasterSignature: StateFlow<Boolean> = _singleTermShowHeadmasterSignature.asStateFlow()

    private val _singleTermShowClassTeacherSignature = MutableStateFlow(
        reportPrefs.getBoolean("single_term_show_ct_sig", true)
    )
    val singleTermShowClassTeacherSignature: StateFlow<Boolean> = _singleTermShowClassTeacherSignature.asStateFlow()

    private val _singleTermWatermarkConfig = MutableStateFlow(
        SingleTermWatermarkConfig.fromJsonString(reportPrefs.getString("single_term_watermark_json", null))
    )
    val singleTermWatermarkConfig: StateFlow<SingleTermWatermarkConfig> = _singleTermWatermarkConfig.asStateFlow()

    private val _singleTermFontConfig = MutableStateFlow(
        SingleTermFontConfig.fromJsonString(reportPrefs.getString("single_term_font_json", null))
    )
    val singleTermFontConfig: StateFlow<SingleTermFontConfig> = _singleTermFontConfig.asStateFlow()

    private val _bookletShowHeadmasterSignature = MutableStateFlow(
        reportPrefs.getBoolean("booklet_show_hm_sig", false)
    )
    val bookletShowHeadmasterSignature: StateFlow<Boolean> = _bookletShowHeadmasterSignature.asStateFlow()

    private val _bookletShowClassTeacherSignature = MutableStateFlow(
        reportPrefs.getBoolean("booklet_show_ct_sig", false)
    )
    val bookletShowClassTeacherSignature: StateFlow<Boolean> = _bookletShowClassTeacherSignature.asStateFlow()

    private val _bulkSheetState = MutableStateFlow(
        BulkSheetUiState(
            mode = reportPrefs.getString("bulk_sheet_mode", "subject").orEmpty().ifBlank { "subject" },
            term = reportPrefs.getInt("bulk_sheet_term", 1).coerceIn(1, 3),
            subKey = reportPrefs.getString("bulk_sheet_sub_key", "").orEmpty(),
            navDir = if (reportPrefs.getString("bulk_sheet_nav_dir", "down") == "right") "right" else "down",
            useBnDigits = reportPrefs.getBoolean("bulk_sheet_bn_digits", true)
        )
    )
    val bulkSheetState: StateFlow<BulkSheetUiState> = _bulkSheetState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _snackbarCanUndo = MutableStateFlow(false)
    val snackbarCanUndo: StateFlow<Boolean> = _snackbarCanUndo.asStateFlow()

    private var pendingUndoSnapshot: BatchCommitUndoSnapshot? = null

    private val aiScannerPrefs = appContext.getSharedPreferences("ai_scanner_prefs", Context.MODE_PRIVATE)

    private val _aiState = MutableStateFlow(
        AiAssistantState(
            activeTab = 1,
            numeralStyle = if (aiScannerPrefs.getString("scanner_numeral_style", null) == BlankNumeralStyle.ENGLISH.name) {
                BlankNumeralStyle.ENGLISH
            } else {
                BlankNumeralStyle.BENGALI
            }
        )
    )
    val aiState: StateFlow<AiAssistantState> = _aiState.asStateFlow()

    private val _savedCustomForms = MutableStateFlow(CustomFormLocalStore.loadRecords(appContext))
    val savedCustomForms: StateFlow<List<SavedCustomFormRecord>> = _savedCustomForms.asStateFlow()

    private val _draftingRemarkTerm = MutableStateFlow<Int?>(null)
    val draftingRemarkTerm: StateFlow<Int?> = _draftingRemarkTerm.asStateFlow()

    private val _geminiApiKey = MutableStateFlow(GeminiApiConfig.getApiKey(appContext))
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    private val _geminiOrderedModels = MutableStateFlow(GeminiApiConfig.getOrderedModels(appContext))
    val geminiOrderedModels: StateFlow<List<String>> = _geminiOrderedModels.asStateFlow()

    val geminiUsageByModel: StateFlow<Map<String, ModelRateUsageSnapshot>> = combine(
        _geminiOrderedModels,
        GeminiQuotaTracker.usageVersion
    ) { models, _ ->
        GeminiQuotaTracker.snapshotForAllModels(appContext, models)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        GeminiQuotaTracker.snapshotForAllModels(appContext, _geminiOrderedModels.value)
    )

    val geminiScanDelaySec: StateFlow<Int> = GeminiQuotaTracker.usageVersion
        .map { GeminiQuotaTracker.getScanDelaySeconds(appContext) }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            GeminiQuotaTracker.getScanDelaySeconds(appContext)
        )

    val geminiModel: StateFlow<String> = _geminiOrderedModels
        .map { it.firstOrNull().orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _geminiOrderedModels.value.firstOrNull().orEmpty())

    val geminiFallbackModels: StateFlow<List<String>> = _geminiOrderedModels
        .map { it.drop(1) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, _geminiOrderedModels.value.drop(1))

    private val _geminiAvailableModels = MutableStateFlow(GeminiApiConfig.getCachedModels(appContext))
    val geminiAvailableModels: StateFlow<List<DiscoveredGeminiModel>> = _geminiAvailableModels.asStateFlow()

    private val _geminiCustomModels = MutableStateFlow(GeminiApiConfig.getCustomModels(appContext))
    val geminiCustomModels: StateFlow<List<String>> = _geminiCustomModels.asStateFlow()

    private val _geminiNewModelIds = MutableStateFlow<Set<String>>(emptySet())
    val geminiNewModelIds: StateFlow<Set<String>> = _geminiNewModelIds.asStateFlow()

    private val _geminiRefreshingModels = MutableStateFlow(false)
    val geminiRefreshingModels: StateFlow<Boolean> = _geminiRefreshingModels.asStateFlow()

    private val _geminiModelsError = MutableStateFlow<String?>(null)
    val geminiModelsError: StateFlow<String?> = _geminiModelsError.asStateFlow()

    private val _geminiTesting = MutableStateFlow(false)
    val geminiTesting: StateFlow<Boolean> = _geminiTesting.asStateFlow()

    private val _geminiTestStatus = MutableStateFlow<String?>(null)
    val geminiTestStatus: StateFlow<String?> = _geminiTestStatus.asStateFlow()

    private val _geminiTestSuccess = MutableStateFlow<Boolean?>(null)
    val geminiTestSuccess: StateFlow<Boolean?> = _geminiTestSuccess.asStateFlow()

    val isGeminiConfigured: StateFlow<Boolean> = _geminiApiKey
        .map { it.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, GeminiApiConfig.isConfigured(appContext))

    val activePermissions: StateFlow<TeacherPermissions> = activeSchool
        .map { school ->
            school?.permissionsFor(currentUserId) ?: TeacherPermissions.fullAccess()
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, TeacherPermissions.fullAccess())

    init {
        viewModelScope.launch {
            _currentSection.collect { savedStateHandle["nav_current_section"] = it.name }
        }
        viewModelScope.launch {
            _toolReturnSection.collect { savedStateHandle["nav_tool_return_section"] = it.name }
        }
        viewModelScope.launch {
            _settingsReturnSection.collect { savedStateHandle["nav_settings_return_section"] = it?.name }
        }
        viewModelScope.launch {
            _editReturnSection.collect { savedStateHandle["nav_edit_return_section"] = it.name }
        }
        viewModelScope.launch {
            _studioStudentId.collect { savedStateHandle["nav_studio_student_id"] = it }
        }
        viewModelScope.launch {
            _selectedClass.collect { savedStateHandle["nav_selected_class"] = it }
        }
        viewModelScope.launch {
            cloudRepo.ensureUserProfile().onFailure { e ->
                if (!_isSigningOut.value) {
                    _snackbarMessage.value = friendlyFirestoreErrorMessage(e)
                }
            }
        }

        // Sync activeSchoolId into user profile whenever approved or joined (supports 1-school-per-user enforcement)
        viewModelScope.launch {
            combine(activeSchool, userProfile) { school, profile -> school to profile }
                .collectLatest { (school, profile) ->
                    if (school != null && profile != null && profile.activeSchoolId != school.id) {
                        _pendingJoinSchoolName.value = null
                        _pendingJoinSchoolId.value = null
                        cloudRepo.setActiveSchoolId(school.id)
                    }
                    if (school != null) {
                        autoBackupManager.refreshLocalSnapshots(school.id)
                        autoBackupManager.refreshCsvSnapshots(school.id)
                    }
                }
        }

        // Load per-school Change History & Raw Import Text Backup whenever active school switches
        viewModelScope.launch {
            activeSchool.distinctUntilChanged { a, b -> a?.id == b?.id }.collectLatest { school ->
                val cleanId = school?.id?.trim().orEmpty()
                val retention = RawImportBackupStore.loadRetentionDays(appContext)
                if (cleanId.isEmpty() || school == null) {
                    _changeLogs.value = emptyList()
                    _rawImportRecords.value = emptyList()
                    _rawImportDriveStatus.value = RawImportDriveStatus(retentionDays = retention)
                } else {
                    val logs = withContext(Dispatchers.IO) { ActivityChangeLogStore.load(appContext, cleanId) }
                    val rawRecs = withContext(Dispatchers.IO) { RawImportBackupStore.loadPruned(appContext, cleanId, retention) }
                    val (lastMs, lastFile) = RawImportBackupStore.loadLastSyncMeta(appContext, cleanId, school.joinCode)
                    _changeLogs.value = logs
                    _rawImportRecords.value = rawRecs
                    _rawImportDriveStatus.value = RawImportDriveStatus(
                        retentionDays = retention,
                        syncing = false,
                        lastSyncedMs = lastMs,
                        lastFileName = lastFile,
                        lastError = null,
                        recordCount = rawRecs.size
                    )
                }
            }
        }

        // Pre-sync all school blank sheet templates from Firestore into local offline cache
        viewModelScope.launch {
            combine(
                activeSchool.map { it?.id }.distinctUntilChanged(),
                _cloudRetryTrigger
            ) { schoolId, retry -> schoolId to retry }
                .collectLatest { (schoolId, retry) ->
                    val cleanId = schoolId?.trim().orEmpty()
                    if (cleanId.isEmpty()) return@collectLatest
                    val sessionKey = "$cleanId|$retry"
                    val alreadyPreloaded = synchronized(preloadedTemplateSchoolKeys) {
                        preloadedTemplateSchoolKeys.contains(sessionKey)
                    }
                    if (alreadyPreloaded) return@collectLatest
                    withContext(Dispatchers.IO) {
                        val res = cloudRepo.fetchAllSheetTemplates(cleanId)
                        if (res.isSuccess) {
                            res.getOrNull()?.takeIf { it.isNotEmpty() }?.let { templates ->
                                sheetTemplateCache.putAll(templates)
                            }
                            synchronized(preloadedTemplateSchoolKeys) {
                                preloadedTemplateSchoolKeys.add(sessionKey)
                            }
                        }
                    }
                }
        }

        // Ensure _selectedClass always lands on an allowed class for restricted teachers
        viewModelScope.launch {
            activePermissions.collectLatest { perm ->
                val allowed = perm.effectiveClasses()
                if (allowed.isNotEmpty() && _selectedClass.value !in allowed) {
                    _selectedClass.value = allowed.first()
                }
            }
        }

        // Sync WorkManager schedules whenever active school or backup configuration changes
        viewModelScope.launch {
            combine(activeSchool, backupStatus) { school, status -> school to status }
                .collectLatest { (school, status) ->
                    if (school != null) {
                        BackupWorkScheduler.syncAllSchedules(
                            context = appContext,
                            userId = currentUserId,
                            schoolId = school.id,
                            schoolCode = school.joinCode,
                            status = status
                        )
                    }
                }
        }

        // Three-way Auto Backup (Local JSON, Google Drive, CSV) when data updates
        viewModelScope.launch {
            combine(activeSchool, studentsAndMetaFlow, settings) { school, streamState, st ->
                Triple(school, streamState, st)
            }
                .onEach { (school, streamState, _) ->
                    if (school != null &&
                        !streamState.hadError &&
                        streamState.loadedSchoolId == school.id &&
                        modularSyncBaselineSchoolId == school.id &&
                        modularDriveSyncJob?.isActive == true
                    ) {
                        modularDriveSyncJob?.cancel()
                    }
                }
                .debounce(2_500L)
                .collectLatest { (school, streamState, st) ->
                    if (school == null) return@collectLatest
                    if (streamState.hadError || streamState.loadedSchoolId != school.id) return@collectLatest
                    val studentList = streamState.students
                    if (studentList.isEmpty() && st == DEFAULT_SETTINGS) return@collectLatest

                    val (reportBackupPrefs, cachedTemplates) = withContext(Dispatchers.IO) {
                        cloudRepo.flushPendingSaves()
                        Repo.save(appContext, studentList, st)
                        BackupWorkScheduler.saveActiveMeta(appContext, currentUserId, school.id, school.joinCode)
                        Repo.loadReportBackupPrefs(appContext) to sheetTemplateCache.getAll()
                    }

                    autoBackupManager.runLocalBackupIfNeeded(
                        schoolId = school.id,
                        schoolCode = school.joinCode,
                        students = studentList,
                        settings = st,
                        force = false,
                        reportPrefs = reportBackupPrefs,
                        sheetTemplates = cachedTemplates,
                        currentAcademicYear = multiYearState.value.currentAcademicYear.ifBlank { st.year },
                        academicSessions = multiYearState.value.sessions
                    )

                    autoBackupManager.runCsvBackupIfNeeded(
                        schoolId = school.id,
                        schoolCode = school.joinCode,
                        students = studentList,
                        settings = st,
                        force = false
                    )

                    val isBaselineEmission = modularSyncBaselineSchoolId != school.id
                    modularSyncBaselineSchoolId = school.id
                    scheduleModularDriveSyncAfterIdle(
                        alreadySettledMs = 2_500L,
                        showPendingBadge = !isBaselineEmission
                    )

                    if (!isLocalPreviewMode && autoBackupManager.status.value.driveEnabled &&
                        !autoBackupManager.status.value.restoreGuardPending &&
                        driveAutoBackupJob?.isActive != true
                    ) {
                        val targetSchoolCode = school.joinCode
                        driveAutoBackupJob = viewModelScope.launch {
                            delay(4_000L)
                            val latestSchool = activeSchool.value ?: return@launch
                            val latestStream = studentsAndMetaFlow.value
                            if (latestStream.hadError || latestStream.loadedSchoolId != latestSchool.id) return@launch
                            val latestSt = settings.value
                            val latestMulti = multiYearState.value
                            autoBackupManager.runDriveBackupIfNeeded(
                                schoolCode = latestSchool.joinCode.ifBlank { targetSchoolCode },
                                students = latestStream.students,
                                settings = latestSt,
                                force = false,
                                enableAutoOnSuccess = false,
                                reportPrefs = Repo.loadReportBackupPrefs(appContext),
                                sheetTemplates = sheetTemplateCache.getAll(),
                                currentAcademicYear = latestMulti.currentAcademicYear.ifBlank { latestSt.year },
                                academicSessions = latestMulti.sessions
                            )
                        }
                    }

                    val secStatus = autoBackupManager.status.value
                    if (!isLocalPreviewMode && secStatus.secondaryDriveEnabled &&
                        secStatus.secondaryDriveEmail.isNotBlank() &&
                        !secStatus.restoreGuardPending &&
                        secondaryDriveAutoBackupJob?.isActive != true
                    ) {
                        val targetSchoolCode = school.joinCode
                        secondaryDriveAutoBackupJob = viewModelScope.launch {
                            delay(5_000L)
                            val latestSchool = activeSchool.value ?: return@launch
                            val latestStream = studentsAndMetaFlow.value
                            if (latestStream.hadError || latestStream.loadedSchoolId != latestSchool.id) return@launch
                            val latestSt = settings.value
                            val latestMulti = multiYearState.value
                            autoBackupManager.runSecondaryDriveBackupIfNeeded(
                                schoolCode = latestSchool.joinCode.ifBlank { targetSchoolCode },
                                students = latestStream.students,
                                settings = latestSt,
                                force = false,
                                enableAutoOnSuccess = false,
                                reportPrefs = Repo.loadReportBackupPrefs(appContext),
                                sheetTemplates = sheetTemplateCache.getAll(),
                                currentAcademicYear = latestMulti.currentAcademicYear.ifBlank { latestSt.year },
                                academicSessions = latestMulti.sessions
                            )
                        }
                    }

                    // Silent Drive Photo import on new device or promotion/archive index link reconcile
                    val photoStatus = autoBackupManager.status.value
                    if (!isLocalPreviewMode && photoStatus.photoSyncEnabled && !photoStatus.restoreGuardPending) {
                        val localSummary = withContext(Dispatchers.IO) {
                            StudentPhotoStore.localPhotoSummary(appContext)
                        }
                        if (studentList.isNotEmpty() && localSummary.count == 0 && photoAutoImportAttemptedSchoolIds.add(school.id)) {
                            viewModelScope.launch {
                                autoBackupManager.importPhotosFromDriveIfNeeded(
                                    students = studentList,
                                    settings = st,
                                    silent = true
                                )
                            }
                        } else if (autoBackupManager.hasPendingPhotoRosterOrPromoChanges(studentList, st)) {
                            photoRosterSyncJob?.cancel()
                            val targetSchoolCode = school.joinCode
                            photoRosterSyncJob = viewModelScope.launch {
                                delay(3_000L)
                                val latestSchool = activeSchool.value ?: return@launch
                                val latestStream = studentsAndMetaFlow.value
                                if (latestStream.hadError || latestStream.loadedSchoolId != latestSchool.id) return@launch
                                autoBackupManager.runPhotoSyncIfNeeded(
                                    schoolCode = latestSchool.joinCode.ifBlank { targetSchoolCode },
                                    students = latestStream.students,
                                    settings = settings.value,
                                    force = false
                                )
                            }
                        }
                    }
                }
        }

        // Dedicated incremental single-photo Drive sync listener (1 photo changed -> sync ONLY that 1 photo)
        viewModelScope.launch {
            val dirtyPhotos = java.util.Collections.synchronizedMap(linkedMapOf<String, Boolean>())
            LocalDataChangeBus.events
                .mapNotNull { it as? LocalDataEvent.StudentPhotoChanged }
                .onEach { evt ->
                    dirtyPhotos[evt.studentId] = evt.deleted
                }
                .debounce(1_200L)
                .collectLatest {
                    val snapshot = synchronized(dirtyPhotos) {
                        val copy = dirtyPhotos.toList()
                        dirtyPhotos.clear()
                        copy
                    }
                    if (snapshot.isEmpty()) return@collectLatest
                    val school = activeSchool.value ?: return@collectLatest
                    val streamState = studentsAndMetaFlow.value
                    if (streamState.hadError || streamState.loadedSchoolId != school.id) return@collectLatest
                    snapshot.forEach { (sid, wasDeleted) ->
                        if (wasDeleted) {
                            StudentPhotoDriveSyncManager.markPendingCleared(appContext, currentUserId, sid)
                        }
                    }
                    val curStatus = autoBackupManager.status.value
                    if (isLocalPreviewMode || !curStatus.photoSyncEnabled || curStatus.restoreGuardPending) {
                        return@collectLatest
                    }
                    val st = settings.value
                    snapshot.forEach { (sid, wasDeleted) ->
                        autoBackupManager.runPhotoSyncIfNeeded(
                            schoolCode = school.joinCode,
                            students = streamState.students,
                            settings = st,
                            targetStudentId = sid,
                            explicitlyClearedStudentId = if (wasDeleted) sid else null,
                            force = false
                        )
                    }
                }
        }

        // Watch important local data/document mutations (Returns, Signatures, Testimonial overrides, Admit routine)
        // Minor UI/print/tool-usage tweaks update locally without triggering unnecessary Drive syncs
        viewModelScope.launch {
            LocalDataChangeBus.events
                .onEach { evt ->
                    if (evt is LocalDataEvent.AreaChanged && evt.area == LocalDataArea.APP_UI_PREFS) {
                        onUiFontsChanged()
                    }
                    if (evt is LocalDataEvent.AreaChanged &&
                        (evt.area == LocalDataArea.SIGNATURES || evt.area == LocalDataArea.ADMIT_CARD)
                    ) {
                        _signatureVersion.value = _signatureVersion.value + 1
                    }
                    if (evt is LocalDataEvent.AreaChanged && evt.area == LocalDataArea.CUSTOM_FORMS) {
                        _savedCustomForms.value = CustomFormLocalStore.loadRecords(appContext)
                    }
                    val triggersSync = evt !is LocalDataEvent.AreaChanged || evt.area.triggersAutoSync
                    if (triggersSync && modularDriveSyncJob?.isActive == true) {
                        modularDriveSyncJob?.cancel()
                    }
                }
                .filter { evt ->
                    evt !is LocalDataEvent.AreaChanged || evt.area.triggersAutoSync
                }
                .debounce(1_800L)
                .collectLatest {
                    val school = activeSchool.value ?: return@collectLatest
                    val streamState = studentsAndMetaFlow.value
                    if (streamState.hadError || streamState.loadedSchoolId != school.id) return@collectLatest
                    val studentList = streamState.students
                    val st = settings.value
                    if (studentList.isEmpty() && st == DEFAULT_SETTINGS) return@collectLatest

                    (cloudRepo as? LocalUserSchoolGateway)?.markUserInitialized()
                    val reportBackupPrefs = Repo.loadReportBackupPrefs(appContext)
                    val cachedTemplates = sheetTemplateCache.getAll()

                    autoBackupManager.runLocalBackupIfNeeded(
                        schoolId = school.id,
                        schoolCode = school.joinCode,
                        students = studentList,
                        settings = st,
                        force = false,
                        reportPrefs = reportBackupPrefs,
                        sheetTemplates = cachedTemplates,
                        currentAcademicYear = multiYearState.value.currentAcademicYear.ifBlank { st.year },
                        academicSessions = multiYearState.value.sessions
                    )
                    val csvCur = autoBackupManager.status.value
                    if (csvCur.csvEnabled && csvCur.csvSchedule.mode == BackupScheduleMode.ON_CHANGE) {
                        autoBackupManager.runCsvBackupIfNeeded(
                            schoolId = school.id,
                            schoolCode = school.joinCode,
                            students = studentList,
                            settings = st,
                            force = false
                        )
                    }
                    scheduleModularDriveSyncAfterIdle(
                        alreadySettledMs = 1_800L,
                        showPendingBadge = true
                    )
                }
        }

        // Foreground periodic ticker (15 min) for scheduled full/CSV backups while the app stays open
        viewModelScope.launch {
            while (isActive) {
                delay(15 * 60_000L)
                val school = activeSchool.value ?: continue
                val streamState = studentsAndMetaFlow.value
                if (streamState.hadError || streamState.loadedSchoolId != school.id) continue
                val studentList = streamState.students
                val st = settings.value
                if (studentList.isEmpty() && st == DEFAULT_SETTINGS) continue

                val reportBackupPrefs = Repo.loadReportBackupPrefs(appContext)
                val cachedTemplates = sheetTemplateCache.getAll()
                val multiSnap = multiYearState.value
                val activeYearStr = multiSnap.currentAcademicYear.ifBlank { st.year }

                autoBackupManager.runLocalBackupIfNeeded(
                    schoolId = school.id,
                    schoolCode = school.joinCode,
                    students = studentList,
                    settings = st,
                    force = false,
                    reportPrefs = reportBackupPrefs,
                    sheetTemplates = cachedTemplates,
                    currentAcademicYear = activeYearStr,
                    academicSessions = multiSnap.sessions
                )
                autoBackupManager.runCsvBackupIfNeeded(
                    schoolId = school.id,
                    schoolCode = school.joinCode,
                    students = studentList,
                    settings = st,
                    force = false
                )
                val curStatus = autoBackupManager.status.value
                if (!isLocalPreviewMode && !curStatus.restoreGuardPending) {
                    if (curStatus.driveEnabled) {
                        autoBackupManager.runDriveBackupIfNeeded(
                            schoolCode = school.joinCode,
                            students = studentList,
                            settings = st,
                            force = false,
                            enableAutoOnSuccess = false,
                            reportPrefs = reportBackupPrefs,
                            sheetTemplates = cachedTemplates,
                            currentAcademicYear = activeYearStr,
                            academicSessions = multiSnap.sessions
                        )
                    }
                    if (curStatus.secondaryDriveEnabled && curStatus.secondaryDriveEmail.isNotBlank()) {
                        autoBackupManager.runSecondaryDriveBackupIfNeeded(
                            schoolCode = school.joinCode,
                            students = studentList,
                            settings = st,
                            force = false,
                            enableAutoOnSuccess = false,
                            reportPrefs = reportBackupPrefs,
                            sheetTemplates = cachedTemplates,
                            currentAcademicYear = activeYearStr,
                            academicSessions = multiSnap.sessions
                        )
                    }
                }
            }
        }

        if (!isLocalPreviewMode) {
            viewModelScope.launch {
                checkStartupDriveRestoreIfNeeded()
            }
        }

        if (GeminiApiConfig.isConfigured(appContext)) {
            refreshGeminiModels(silent = true)
        }
    }

    fun prepareForSignOut() {
        relockArchivedYears()
        _isSigningOut.value = true
        _suppressedSchoolId.value = activeSchool.value?.id
        kotlinx.coroutines.CoroutineScope(Dispatchers.IO + kotlinx.coroutines.NonCancellable).launch {
            runCatching { cloudRepo.flushPendingSaves() }
        }
    }

    fun retryCloudConnection() {
        _cloudInitError.value = null
        _schoolsLoaded.value = false
        _cloudRetryTrigger.update { it + 1 }
        viewModelScope.launch {
            cloudRepo.ensureUserProfile().onFailure { e ->
                if (!_isSigningOut.value) {
                    _snackbarMessage.value = friendlyFirestoreErrorMessage(e)
                }
            }
        }
    }

    // ---------- School Hub & Collaborative Admin ----------

    fun openSchoolHub() {
        _editingStudent.value = null
        _lookupError.value = null
        _codePreview.value = null
        _inSchoolHub.value = true
    }

    fun closeSchoolHub() {
        if (activeSchool.value != null) {
            _inSchoolHub.value = false
        }
    }

    fun selectSchool(schoolId: String) {
        relockArchivedYears()
        _selectedSchoolOverrideId.value = schoolId
        _editingStudent.value = null
        _studioStudentId.value = null
        _currentSection.value = NavSection.DASHBOARD
        _inSchoolHub.value = false
        viewModelScope.launch {
            cloudRepo.setActiveSchoolId(schoolId).onFailure { e ->
                showMessage(friendlyFirestoreErrorMessage(e))
            }
        }
    }

    fun createSchool(
        name: String,
        address: String,
        year: String,
        importLocalData: Boolean
    ) {
        if (_hubBusy.value) return
        if (mySchools.value.isNotEmpty()) {
            showMessage("একজন ব্যবহারকারী শুধুমাত্র একটি বিদ্যালয়ে যুক্ত থাকতে পারবেন।")
            return
        }
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            showMessage("বিদ্যালয়ের নাম লিখুন")
            return
        }
        val seedStudents = if (importLocalData) initialLocalSnapshot?.first.orEmpty() else emptyList()
        val seedSettings = if (importLocalData) (initialLocalSnapshot?.second ?: DEFAULT_SETTINGS) else DEFAULT_SETTINGS

        _hubBusy.value = true
        viewModelScope.launch {
            cloudRepo.createSchool(
                schoolName = cleanName,
                schoolAddress = address,
                year = year,
                baseSettings = seedSettings,
                initialStudents = seedStudents
            ).onSuccess { created ->
                _pendingJoinSchoolName.value = null
                _pendingJoinSchoolId.value = null
                _selectedSchoolOverrideId.value = created.id
                _inSchoolHub.value = false
                _currentSection.value = NavSection.DASHBOARD
                showMessage("বিদ্যালয় তৈরি হয়েছে! স্কুল কোড: ${created.joinCode}")
            }.onFailure { e ->
                showMessage(friendlyFirestoreErrorMessage(e))
            }
            _hubBusy.value = false
        }
    }

    fun lookupSchoolCode(rawCode: String) {
        if (_lookupBusy.value) return
        _lookupError.value = null
        _codePreview.value = null
        _lookupBusy.value = true
        viewModelScope.launch {
            cloudRepo.lookupSchoolCode(rawCode)
                .onSuccess { preview ->
                    if (preview == null) {
                        _lookupError.value = "এই কোডে কোনো সক্রিয় বিদ্যালয় পাওয়া যায়নি"
                    } else {
                        _codePreview.value = preview
                    }
                }
                .onFailure { e ->
                    _lookupError.value = friendlyFirestoreErrorMessage(e)
                }
            _lookupBusy.value = false
        }
    }

    fun clearCodePreview() {
        _codePreview.value = null
        _lookupError.value = null
    }

    fun joinWithCodePreview(preview: SchoolCodePreview) {
        if (_hubBusy.value) return
        if (mySchools.value.isNotEmpty()) {
            showMessage("একজন ব্যবহারকারী শুধুমাত্র একটি বিদ্যালয়ে যুক্ত থাকতে পারবেন।")
            return
        }
        _hubBusy.value = true
        viewModelScope.launch {
            cloudRepo.joinSchoolWithCode(preview)
                .onSuccess {
                    _codePreview.value = null
                    _lookupError.value = null
                    _pendingJoinSchoolId.value = preview.schoolId
                    _pendingJoinSchoolName.value = preview.schoolName
                    showMessage("যোগদানের অনুরোধ পাঠানো হয়েছে — অ্যাডমিন অনুমোদনের অপেক্ষায়")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
            _hubBusy.value = false
        }
    }

    fun cancelPendingJoinRequest() {
        val targetSchoolId = pendingJoinSchoolId.value.orEmpty()
        viewModelScope.launch {
            cloudRepo.cancelPendingJoinRequest(targetSchoolId)
                .onSuccess {
                    _pendingJoinSchoolId.value = null
                    _pendingJoinSchoolName.value = null
                    showMessage("যোগদানের অনুরোধ বাতিল করা হয়েছে")
                }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun approveJoinRequest(
        req: JoinRequestItem,
        permissions: TeacherPermissions = TeacherPermissions.fullAccess()
    ) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("শুধুমাত্র অ্যাডমিন অনুমোদন করতে পারবেন")
            return
        }
        viewModelScope.launch {
            cloudRepo.approveJoinRequest(school.id, req, permissions)
                .onSuccess { showMessage("${req.displayName.ifBlank { "শিক্ষক" }}-কে বিদ্যালয়ে যুক্ত করা হয়েছে") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun rejectJoinRequest(requestUid: String) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) return
        viewModelScope.launch {
            cloudRepo.rejectJoinRequest(school.id, requestUid)
                .onSuccess { showMessage("অনুরোধ বাতিল করা হয়েছে") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun regenerateJoinCode() {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("শুধুমাত্র অ্যাডমিন কোড পরিবর্তন করতে পারবেন")
            return
        }
        viewModelScope.launch {
            cloudRepo.regenerateJoinCode(school)
                .onSuccess { newCode -> showMessage("নতুন স্কুল কোড তৈরি হয়েছে: $newCode") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun setApprovalRequired(required: Boolean) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) return
        viewModelScope.launch {
            cloudRepo.setApprovalRequired(school, true)
                .onSuccess {
                    showMessage("যোগদানের আগে অ্যাডমিন অনুমোদন সর্বদা চালু থাকে")
                }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun updateMemberPermissions(targetUid: String, permissions: TeacherPermissions) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("শুধুমাত্র অ্যাডমিন শিক্ষকের অ্যাক্সেস পরিবর্তন করতে পারবেন")
            return
        }
        viewModelScope.launch {
            cloudRepo.updateMemberPermissions(school, targetUid, permissions)
                .onSuccess { showMessage("শিক্ষকের ডেটা অ্যাক্সেস অনুমতি হালনাগাদ হয়েছে") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun updateMemberRole(targetUid: String, role: MemberRole) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) return
        viewModelScope.launch {
            cloudRepo.updateMemberRole(school, targetUid, role)
                .onSuccess { showMessage("সদস্যের ভূমিকা হালনাগাদ হয়েছে") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun removeMember(targetUid: String) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) return
        viewModelScope.launch {
            cloudRepo.removeMember(school, targetUid)
                .onSuccess { showMessage("সদস্যকে বিদ্যালয় থেকে অপসারণ করা হয়েছে") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun leaveActiveSchool() {
        val school = activeSchool.value ?: return
        if (school.ownerUid == currentUserId) {
            showMessage("বিদ্যালয়ের প্রতিষ্ঠাতা নিজে বিদ্যালয় ত্যাগ করতে পারবেন না")
            return
        }
        viewModelScope.launch {
            _suppressedSchoolId.value = school.id
            cloudRepo.leaveSchool(school)
                .onSuccess {
                    if (_selectedSchoolOverrideId.value == school.id) {
                        _selectedSchoolOverrideId.value = null
                    }
                    _suppressedSchoolId.value = null
                    _editingStudent.value = null
                    _studioStudentId.value = null
                    _inSchoolHub.value = true
                    showMessage("\"${school.settings.school}\" ত্যাগ করা হয়েছে")
                }
                .onFailure { e ->
                    _suppressedSchoolId.value = null
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    // ---------- Navigation & Student CRUD ----------

    fun selectClass(cls: Int) {
        if (cls in 1..20) _selectedClass.value = cls
    }

    fun openSheetForClass(cls: Int) {
        if (cls in 1..20) _selectedClass.value = cls
        _editingStudent.value = null
        _currentSection.value = NavSection.SHEET
    }

    private fun captureToolReturnSection() {
        val cur = _currentSection.value
        _toolReturnSection.value = when (cur) {
            NavSection.DASHBOARD,
            NavSection.ROSTER,
            NavSection.SHEET,
            NavSection.OFFICE_HUB,
            NavSection.ASSISTANT -> cur
            else -> NavSection.OFFICE_HUB
        }
    }

    fun navigate(section: NavSection) {
        if (section == NavSection.SETTINGS && _currentSection.value != NavSection.SETTINGS) {
            _settingsReturnSection.value = null
            captureToolReturnSection()
        } else if (section != NavSection.SETTINGS) {
            _settingsReturnSection.value = null
        }
        _editingStudent.value = null
        _currentSection.value = section
    }

    fun openSignatureHubSettings(focusClassId: Int? = null) {
        val cur = _currentSection.value
        if (cur != NavSection.SETTINGS) {
            _settingsReturnSection.value = cur
            captureToolReturnSection()
        }
        _settingsFocusRequest.value = SettingsFocusRequest(
            groupKey = "signatures",
            tabIndex = 0,
            focusClassId = focusClassId
        )
        _editingStudent.value = null
        _currentSection.value = NavSection.SETTINGS
    }

    fun openAiApiKeySettings() {
        val cur = _currentSection.value
        if (cur != NavSection.SETTINGS) {
            _settingsReturnSection.value = cur
            captureToolReturnSection()
        }
        _settingsFocusRequest.value = SettingsFocusRequest(
            groupKey = "aiproxy",
            tabIndex = 0,
            focusClassId = null
        )
        _editingStudent.value = null
        _currentSection.value = NavSection.SETTINGS
    }

    fun consumeSettingsFocusRequest() {
        _settingsFocusRequest.value = null
    }

    fun notifySignaturesChanged() {
        _signatureVersion.value = _signatureVersion.value + 1
    }

    fun navigateBackFromTool() {
        val cur = _currentSection.value
        val directReturn = if (cur == NavSection.SETTINGS) _settingsReturnSection.value else null
        _settingsReturnSection.value = null
        _tabulationLaunchOverride.value = null
        val target = directReturn ?: _toolReturnSection.value
        _editingStudent.value = null
        _currentSection.value = target
    }

    fun openEditor(student: Student, returnTo: NavSection = _currentSection.value) {
        _editReturnSection.value = returnTo
        _editingStudent.value = student
    }

    // ---------- Academic Year Sessions, Two-Tier Security Lock, Promotion & Leavers ----------

    fun requestUnlockArchivedYear() {
        if (!isViewingArchivedYear.value) return
        _pendingUnlockYearPrompt.value = selectedAcademicYear.value
    }

    fun dismissUnlockArchivedYear() {
        _pendingUnlockYearPrompt.value = null
    }

    fun confirmUnlockArchivedYear(year: String) {
        val key = AcademicYearEngine.canonicalYearKey(year).lowercase()
        if (key.isEmpty()) return
        _unlockedArchivedYears.update { it + key }
        _pendingUnlockYearPrompt.value = null
        showMessage("${bn(year)} শিক্ষাবর্ষ সাময়িকভাবে আনলক হয়েছে (অ্যাপ ছাড়লে বা লক করলে আবার সুরক্ষিত হবে)")
    }

    fun relockArchivedYears() {
        if (_unlockedArchivedYears.value.isNotEmpty() || _pendingUnlockYearPrompt.value != null) {
            _unlockedArchivedYears.value = emptySet()
            _pendingUnlockYearPrompt.value = null
        }
    }

    private fun ensureYearUnlockedForEdit(): Boolean {
        if (!isYearEditLocked.value) return true
        val yr = selectedAcademicYear.value
        _pendingUnlockYearPrompt.value = yr
        showMessage("${bn(yr)} শিক্ষাবর্ষ লক করা — এডিট করতে ২-স্তরের নিরাপত্তা আনলক করুন")
        return false
    }

    fun selectAcademicYearForView(year: String) {
        val school = activeSchool.value ?: return
        val clean = year.trim()
        if (clean.isEmpty()) return
        relockArchivedYears()
        _editingStudent.value = null
        viewModelScope.launch {
            cloudRepo.selectAcademicYear(school.id, clean)
                .onSuccess {
                    if (AcademicYearEngine.isSameYear(clean, currentAcademicYear.value)) {
                        showMessage("${bn(clean)} সক্রিয় শিক্ষাবর্ষে ফিরে গেছেন")
                    } else {
                        showMessage("${bn(clean)} শিক্ষাবর্ষ দেখছেন (পঠনযোগ্য ও লক মোড)")
                    }
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun switchOrCreateActiveYearFromSettings(nextYear: String, carryStudents: Boolean) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("শিক্ষাবর্ষ পরিবর্তনের অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        val clean = nextYear.trim()
        if (AcademicYearEngine.canonicalYearKey(clean).isEmpty()) {
            showMessage("সঠিক শিক্ষাবর্ষ লিখুন (যেমন: ২০২৭)")
            return
        }
        relockArchivedYears()
        _editingStudent.value = null
        viewModelScope.launch {
            cloudRepo.switchOrCreateActiveYear(
                schoolId = school.id,
                nextYear = clean,
                carryStudents = carryStudents,
                settings = settings.value
            ).onSuccess {
                showMessage("সক্রিয় শিক্ষাবর্ষ ${bn(clean)}-এ পরিবর্তিত হয়েছে")
            }.onFailure { e ->
                showMessage(friendlyFirestoreErrorMessage(e))
            }
        }
    }

    fun openPromotionWizard() {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("১-ক্লিক প্রমোশন পরিচালনার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        if (isViewingArchivedYear.value) {
            showMessage("প্রমোশন শুধুমাত্র বর্তমান সক্রিয় শিক্ষাবর্ষ (${bn(currentAcademicYear.value)}) থেকে করা যায়")
            return
        }
        _promotionWizardOpen.value = true
    }

    fun closePromotionWizard() {
        _promotionWizardOpen.value = false
    }

    fun buildPromotionDraft(
        mode: PromotionPresetMode,
        rollSequence: RollOrderSequence
    ): List<PromotionDraftRow> {
        return AcademicYearEngine.buildPromotionDraft(
            students = students.value,
            settings = settings.value,
            mode = mode,
            rollOrderSequence = rollSequence
        )
    }

    fun commitPromotionToNewYear(
        targetYear: String,
        draftRows: List<PromotionDraftRow>,
        rollSequence: RollOrderSequence
    ) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("প্রমোশন সম্পন্ন করার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        val cleanTarget = targetYear.trim()
        if (AcademicYearEngine.canonicalYearKey(cleanTarget).isEmpty()) {
            showMessage("নতুন শিক্ষাবর্ষ লিখুন")
            return
        }
        val sourceYear = currentAcademicYear.value.ifBlank { settings.value.year }
        if (AcademicYearEngine.isSameYear(cleanTarget, sourceYear)) {
            showMessage("নতুন শিক্ষাবর্ষ বর্তমান শিক্ষাবর্ষ (${bn(sourceYear)}) থেকে ভিন্ন হতে হবে")
            return
        }
        val curSettings = settings.value
        val updatedSettings = if (curSettings.resultRules.rollOrderSequence != rollSequence) {
            curSettings.copy(resultRules = curSettings.resultRules.copy(rollOrderSequence = rollSequence))
        } else {
            curSettings
        }
        val existingSourceSession = multiYearState.value.sessions
            .firstOrNull { AcademicYearEngine.isSameYear(it.year, sourceYear) }
        val sourceSession = AcademicYearSession(
            year = sourceYear,
            students = students.value,
            settings = updatedSettings.copy(year = sourceYear),
            archivedLeavers = existingSourceSession?.archivedLeavers.orEmpty(),
            promotedFromYear = existingSourceSession?.promotedFromYear.orEmpty(),
            updatedAtMs = existingSourceSession?.updatedAtMs ?: 0L
        )
        val result = AcademicYearEngine.executePromotionPlan(
            sourceSession = sourceSession,
            targetYearRaw = cleanTarget,
            draftRows = draftRows,
            rollOrderSequence = rollSequence
        )
        relockArchivedYears()
        _promotionWizardOpen.value = false
        _editingStudent.value = null
        viewModelScope.launch {
            cloudRepo.commitPromotionToNewYear(
                schoolId = school.id,
                archivedSourceSession = result.archivedSourceSession,
                newActiveSession = result.newActiveSession
            ).onSuccess {
                val summaryMsg = buildString {
                    append("${bn(cleanTarget)} প্রমোশন সম্পন্ন: ")
                    append("উত্তীর্ণ ${bn(result.promotedCount.toString())}")
                    if (result.repeaterCount > 0) append(", রিপিটার ${bn(result.repeaterCount.toString())}")
                    if (result.alumniCount > 0) append(", প্রাক্তন ${bn(result.alumniCount.toString())}")
                    if (result.transferredCount > 0) append(", অন্যত্র ${bn(result.transferredCount.toString())}")
                }
                showMessage(summaryMsg)
            }.onFailure { e ->
                showMessage(friendlyFirestoreErrorMessage(e))
            }
        }
    }

    fun markStudentAsLeaver(student: Student, note: String = "") {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents || !perm.canAccessClass(student.cls)) {
            showMessage("শিক্ষার্থীকে বিদায়/স্থানান্তর তালিকাভুক্ত করার অনুমতি আপনার নেই")
            return
        }
        val yearLabel = selectedAcademicYear.value
        val category = AcademicYearEngine.resolveLeaverCategoryForExit(student.cls)
        val record = ArchivedStudentRecord(
            student = student,
            category = category,
            sourceCls = student.cls,
            finalRoll = student.roll,
            exitYear = yearLabel,
            note = note.trim(),
            recordedAtMs = System.currentTimeMillis()
        )
        if (_studioStudentId.value == student.id) _studioStudentId.value = null
        viewModelScope.launch {
            cloudRepo.recordStudentLeaver(
                schoolId = school.id,
                year = yearLabel,
                leaver = record,
                removeFromActive = true
            ).onSuccess {
                showMessage("${student.name.ifBlank { "শিক্ষার্থী" }}-কে '${category.labelBn}' তালিকায় স্থানান্তর করা হয়েছে")
            }.onFailure { e ->
                showMessage(friendlyFirestoreErrorMessage(e))
            }
        }
    }

    fun restoreLeaverToActiveClass(record: ArchivedStudentRecord, targetCls: Int) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents || !perm.canAccessClass(targetCls)) {
            showMessage("শিক্ষার্থীকে শ্রেণিতে ফিরিয়ে আনার অনুমতি আপনার নেই")
            return
        }
        val nextRoll = AcademicYearEngine.nextNewAdmissionRoll(
            students.value.filter { it.cls == targetCls }
        )
        viewModelScope.launch {
            cloudRepo.restoreLeaverToActiveClass(
                schoolId = school.id,
                exitYear = record.exitYear,
                studentId = record.student.id,
                targetCls = targetCls,
                targetRoll = nextRoll
            ).onSuccess {
                showMessage("${record.student.name.ifBlank { "শিক্ষার্থী" }}-কে ${classNameBn(targetCls, settings.value)} (রোল ${bn(nextRoll.toString())})-এ ফিরিয়ে নেওয়া হয়েছে")
            }.onFailure { e ->
                showMessage(friendlyFirestoreErrorMessage(e))
            }
        }
    }

    fun openNewStudentEditor(returnTo: NavSection = _currentSection.value) {
        if (!ensureYearUnlockedForEdit()) return
        val perm = activePermissions.value
        if (!perm.canManageStudents) {
            showMessage("নতুন শিক্ষার্থী যোগ করার অনুমতি আপনার নেই")
            return
        }
        val cls = _selectedClass.value
        if (!perm.canAccessClass(cls)) {
            showMessage("এই শ্রেণিতে শিক্ষার্থী যোগ করার অনুমতি নেই")
            return
        }
        val nextRoll = if (cls <= 0) {
            0
        } else {
            AcademicYearEngine.nextNewAdmissionRoll(students.value.filter { it.cls == cls })
        }
        val fresh = createEmptyStudent(cls, nextRoll).let { st ->
            st.copy(x = st.x + (X_KEY_PROMO_STATUS to PROMO_STATUS_NEW))
        }
        _editReturnSection.value = returnTo
        _editingStudent.value = fresh
    }

    fun closeEditor() {
        val target = _editReturnSection.value
        _editingStudent.value = null
        _currentSection.value = target
    }

    fun openStudio(studentId: String?) {
        if (!activePermissions.value.canExportPdf) {
            showMessage("রিপোর্ট কার্ড প্রিভিউ/PDF দেখার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _studioStudentId.value = studentId
        _currentSection.value = NavSection.STUDIO
    }

    fun openBlankSheetPdf() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.BLANK_SHEET
    }

    fun openSeatPlanPdf() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.SEAT_PLAN
    }

    fun openTabulationPdf() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _tabulationLaunchOverride.value = null
        _currentSection.value = NavSection.TABULATION
    }

    fun openResultSummaryPdf() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.RESULT_SUMMARY
    }

    fun openTemplateMaker() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.TEMPLATE_MAKER
    }

    fun openAgeCalculator() {
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.AGE_CALC
    }

    fun openPersonalLedger() {
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.PERSONAL_LEDGER
    }

    fun openTabulationPdfFromSheet(selectedClass: Int, mode: String, term: Int) {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _tabulationLaunchOverride.value = TabulationLaunchOverride(
            selectedClass = selectedClass,
            termScope = resolveSheetTabulationTermScope(mode, term)
        )
        _currentSection.value = NavSection.TABULATION
    }

    fun openAdmitCardPdf() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.ADMIT_CARD
    }

    fun openTestimonialPdf() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.TESTIMONIAL
    }

    fun openMonthlyReturnPdf() {
        if (!activePermissions.value.canExportPdf) {
            showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
            return
        }
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.MONTHLY_RETURN
    }

    fun openChildSurvey() {
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.CHILD_SURVEY
    }

    fun openAttendance() {
        captureToolReturnSection()
        _editingStudent.value = null
        _currentSection.value = NavSection.ATTENDANCE
    }

    fun saveTestimonialStudentProfiles(
        updatedStudents: List<Student>,
        nextSettings: Settings
    ) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents) {
            showMessage("শিক্ষার্থীর তথ্য পরিবর্তনের অনুমতি আপনার নেই")
            return
        }
        val prevList = students.value
        val existingById = prevList.associateBy { it.id }
        val safeUpdates = updatedStudents.mapNotNull { candidate ->
            sanitizeStudentForPermissions(candidate, existingById[candidate.id], perm)
        }
        val updateMap = safeUpdates.associateBy { it.id }
        val nextList = prevList.map { st -> updateMap[st.id] ?: st }
        val settingsChanged = nextSettings != school.settings

        viewModelScope.launch {
            if (settingsChanged && school.isAdmin(currentUserId)) {
                cloudRepo.updateSchoolSettings(school, nextSettings).onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                    return@launch
                }
            }
            if (safeUpdates.isNotEmpty()) {
                cloudRepo.syncBatchStudents(school.id, prevList, nextList, deleteRemoved = false)
                    .onSuccess {
                        recordStudentListDiff(school.id, prevList, nextList, ChangeLogSource.BATCH_EDIT)
                        showMessage("${bn(safeUpdates.size.toString())} জন শিক্ষার্থীর প্রোফাইলে তথ্য সংরক্ষিত হয়েছে")
                    }
                    .onFailure { e ->
                        showMessage(friendlyFirestoreErrorMessage(e))
                    }
            } else if (settingsChanged) {
                showMessage("ফিল্ড সেটিংস সংরক্ষিত হয়েছে")
            }
        }
    }

    fun cacheBlankSheetTemplatesLocally(pages: List<BlankSheetPageSpec>) {
        if (pages.isEmpty()) return
        val distinctMetas = pages
            .map { SheetQrCodec.fromPageConfig(it, it.term) }
            .distinctBy { it.templateId }
        if (distinctMetas.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            sheetTemplateCache.putAll(distinctMetas)
        }
    }

    fun syncBlankSheetTemplates(pages: List<BlankSheetPageSpec>) {
        if (pages.isEmpty()) return
        val distinctMetas = pages
            .map { SheetQrCodec.fromPageConfig(it, it.term) }
            .distinctBy { it.templateId }
        if (distinctMetas.isEmpty()) return
        val schoolId = activeSchool.value?.id?.trim().orEmpty()
        viewModelScope.launch(Dispatchers.IO) {
            sheetTemplateCache.putAll(distinctMetas)
            if (schoolId.isNotEmpty()) {
                distinctMetas.forEach { meta ->
                    val sessionKey = "$schoolId|${meta.templateId}"
                    val alreadySynced = synchronized(syncedTemplateIdsInSession) {
                        syncedTemplateIdsInSession.contains(sessionKey)
                    }
                    if (!alreadySynced) {
                        val res = cloudRepo.saveSheetTemplate(schoolId, meta)
                        if (res.isSuccess) {
                            synchronized(syncedTemplateIdsInSession) {
                                syncedTemplateIdsInSession.add(sessionKey)
                            }
                        }
                    }
                }
            }
        }
    }

    fun selectStudioStudent(studentId: String) {
        _studioStudentId.value = studentId
    }

    fun setIncludeClassHighestInReport(enabled: Boolean) {
        _includeClassHighestInReport.value = enabled
        reportPrefs.edit().putBoolean("include_class_highest", enabled).apply()
    }

    fun setIncludeSummaryTableInReport(enabled: Boolean) {
        _includeSummaryTableInReport.value = enabled
        reportPrefs.edit().putBoolean("include_summary_table", enabled).apply()
    }

    fun setSummaryTableColumns(columns: List<ReportSummaryColumn>) {
        val cleaned = columns.distinct().ifEmpty { ReportSummaryColumn.DEFAULT_SELECTED }
        _summaryTableColumns.value = cleaned
        reportPrefs.edit()
            .putString("summary_table_columns", ReportSummaryColumn.serializeList(cleaned))
            .apply()
    }

    fun setShowCoverAddressInReport(enabled: Boolean) {
        _showCoverAddressInReport.value = enabled
        reportPrefs.edit().putBoolean("show_cover_address", enabled).apply()
    }

    fun setReportDesign(design: ReportCardDesign) {
        _reportDesign.value = design
        reportPrefs.edit().putString("report_design", design.id).apply()
    }

    fun setSingleTermReportTerm(term: Int) {
        val safe = term.coerceIn(1, 3)
        _singleTermReportTerm.value = safe
        reportPrefs.edit().putInt("single_term_report_term", safe).apply()
    }

    fun setSingleTermEstablishedYear(year: String) {
        val clean = year.trim()
        _singleTermEstablishedYear.value = clean
        reportPrefs.edit().putString("single_term_established_year", clean).apply()
    }

    fun setSingleTermShowHeadmasterSignature(enabled: Boolean) {
        _singleTermShowHeadmasterSignature.value = enabled
        reportPrefs.edit().putBoolean("single_term_show_hm_sig", enabled).apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.REPORT_PREFS)
    }

    fun setSingleTermShowClassTeacherSignature(enabled: Boolean) {
        _singleTermShowClassTeacherSignature.value = enabled
        reportPrefs.edit().putBoolean("single_term_show_ct_sig", enabled).apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.REPORT_PREFS)
    }

    fun setSingleTermWatermarkConfig(cfg: SingleTermWatermarkConfig) {
        _singleTermWatermarkConfig.value = cfg
        reportPrefs.edit().putString("single_term_watermark_json", cfg.toJsonObject().toString()).apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.REPORT_PREFS)
    }

    fun setSingleTermFontConfig(cfg: SingleTermFontConfig) {
        _singleTermFontConfig.value = cfg
        reportPrefs.edit().putString("single_term_font_json", cfg.toJsonObject().toString()).apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.REPORT_PREFS)
    }

    fun setBookletShowHeadmasterSignature(enabled: Boolean) {
        _bookletShowHeadmasterSignature.value = enabled
        reportPrefs.edit().putBoolean("booklet_show_hm_sig", enabled).apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.REPORT_PREFS)
    }

    fun setBookletShowClassTeacherSignature(enabled: Boolean) {
        _bookletShowClassTeacherSignature.value = enabled
        reportPrefs.edit().putBoolean("booklet_show_ct_sig", enabled).apply()
        LocalDataChangeBus.emitAreaChanged(LocalDataArea.REPORT_PREFS)
    }

    fun setBulkSheetMode(mode: String) {
        val clean = mode.trim().ifBlank { "subject" }
        _bulkSheetState.value = _bulkSheetState.value.copy(mode = clean)
        reportPrefs.edit().putString("bulk_sheet_mode", clean).apply()
    }

    fun setBulkSheetTerm(term: Int) {
        val safe = term.coerceIn(1, 3)
        _bulkSheetState.value = _bulkSheetState.value.copy(term = safe)
        reportPrefs.edit().putInt("bulk_sheet_term", safe).apply()
    }

    fun setBulkSheetSubKey(subKey: String) {
        val clean = subKey.trim()
        _bulkSheetState.value = _bulkSheetState.value.copy(subKey = clean)
        reportPrefs.edit().putString("bulk_sheet_sub_key", clean).apply()
    }

    fun setBulkSheetNavDir(navDir: String) {
        val clean = if (navDir == "right") "right" else "down"
        _bulkSheetState.value = _bulkSheetState.value.copy(navDir = clean)
        reportPrefs.edit().putString("bulk_sheet_nav_dir", clean).apply()
    }

    fun setBulkSheetUseBnDigits(useBn: Boolean) {
        _bulkSheetState.value = _bulkSheetState.value.copy(useBnDigits = useBn)
        reportPrefs.edit().putBoolean("bulk_sheet_bn_digits", useBn).apply()
    }

    fun openCsvImport(initialText: String = "") {
        if (!ensureYearUnlockedForEdit()) return
        if (!activePermissions.value.canManageStudents) {
            showMessage("CSV ইমপোর্টের অনুমতি শুধুমাত্র অনুমোদিত শিক্ষক বা অ্যাডমিনের")
            return
        }
        _csvImportState.value = CsvImportModalState(isOpen = true, initialText = initialText)
    }

    fun closeCsvImport() {
        _csvImportState.value = CsvImportModalState(isOpen = false, initialText = "")
    }

    fun openBasicStudentImport(initialText: String = "") {
        if (!ensureYearUnlockedForEdit()) return
        if (!activePermissions.value.canManageStudents) {
            showMessage("শিক্ষার্থীর বেসিক ডেটা ইমপোর্টের অনুমতি শুধুমাত্র অনুমোদিত শিক্ষক বা অ্যাডমিনের")
            return
        }
        _basicStudentImportState.value = CsvImportModalState(isOpen = true, initialText = initialText)
    }

    fun closeBasicStudentImport() {
        _basicStudentImportState.value = CsvImportModalState(isOpen = false, initialText = "")
    }

    fun openBatchEdit(initialCls: Int? = null) {
        if (!ensureYearUnlockedForEdit()) return
        if (!activePermissions.value.canManageStudents) {
            showMessage("শিক্ষার্থীদের তথ্য ব্যাচ পরিবর্তনের অনুমতি আপনার নেই")
            return
        }
        _batchEditInitialClass.value = initialCls
        _batchEditOpen.value = true
    }

    fun closeBatchEdit() {
        _batchEditOpen.value = false
    }

    fun batchUpdateStudents(studentIds: Set<String>, patch: BatchStudentUpdatePatch) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents) {
            showMessage("শিক্ষার্থীদের তথ্য পরিবর্তনের অনুমতি আপনার নেই")
            return
        }
        if (studentIds.isEmpty() || !patch.hasAnyField) {
            showMessage("অন্তত ১ জন শিক্ষার্থী ও ১টি পরিবর্তনের তথ্য নির্বাচন করুন")
            return
        }
        val prevList = students.value
        var touchedCount = 0
        val nextList = prevList.map { st ->
            if (st.id !in studentIds || !perm.canAccessClass(st.cls)) {
                st
            } else {
                touchedCount++
                val nextX = if (patch.customFieldUpdates.isEmpty()) {
                    st.x
                } else {
                    st.x.toMutableMap().apply {
                        patch.customFieldUpdates.forEach { (cfKey, cfVal) ->
                            val clean = cfVal.trim()
                            if (clean.isEmpty()) remove(cfKey) else put(cfKey, clean)
                        }
                    }
                }
                st.copy(
                    village = if (patch.updateVillage) patch.village.trim() else st.village,
                    union = if (patch.updateUnion) patch.union.trim() else st.union,
                    upazila = if (patch.updateUpazila) patch.upazila.trim().ifBlank { DEFAULT_UPAZILA } else st.upazila,
                    district = if (patch.updateDistrict) patch.district.trim().ifBlank { DEFAULT_DISTRICT } else st.district,
                    religion = if (patch.updateReligion) patch.religion.trim().ifBlank { st.religion } else st.religion,
                    x = nextX
                )
            }
        }
        if (touchedCount == 0) {
            showMessage("অনুমোদিত কোনো শিক্ষার্থী নির্বাচিত হয়নি")
            return
        }
        closeBatchEdit()
        viewModelScope.launch {
            cloudRepo.syncBatchStudents(school.id, prevList, nextList, deleteRemoved = false)
                .onSuccess {
                    recordStudentListDiff(school.id, prevList, nextList, ChangeLogSource.BATCH_EDIT)
                    showMessage("${bn(touchedCount.toString())} জন শিক্ষার্থীর তথ্য ব্যাচ আপডেট সম্পন্ন হয়েছে")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun showMessage(msg: String) {
        pendingUndoSnapshot = null
        _snackbarCanUndo.value = false
        _snackbarMessage.value = msg
    }

    private fun showUndoableMessage(msg: String, snapshot: BatchCommitUndoSnapshot) {
        pendingUndoSnapshot = snapshot
        _snackbarCanUndo.value = true
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        pendingUndoSnapshot = null
        _snackbarCanUndo.value = false
        _snackbarMessage.value = null
    }

    fun undoLastBatchCommit() {
        if (!ensureYearUnlockedForEdit()) return
        val snapshot = pendingUndoSnapshot ?: return
        pendingUndoSnapshot = null
        _snackbarCanUndo.value = false
        _snackbarMessage.value = null
        val school = activeSchool.value?.takeIf { it.id == snapshot.schoolId } ?: return

        viewModelScope.launch {
            var failedMsg: String? = null
            snapshot.addedCustomFormRecordId?.let { recId ->
                _savedCustomForms.value = CustomFormLocalStore.deleteRecord(appContext, recId)
            }
            val prevSettings = snapshot.prevSettings
            if (prevSettings != null) {
                SchoolClassRegistry.update(prevSettings.customClasses)
                MarkPrecisionRegistry.update(prevSettings.resultRules.markDecimalPrecision)
                val settingsRes = cloudRepo.updateSchoolSettings(school, prevSettings)
                if (settingsRes.isFailure) {
                    failedMsg = friendlyFirestoreErrorMessage(settingsRes.exceptionOrNull()!!)
                }
            }
            val prevStudents = snapshot.prevStudents
            if (failedMsg == null && prevStudents != null) {
                val beforeUndo = students.value
                val res = cloudRepo.syncBatchStudents(school.id, beforeUndo, prevStudents, deleteRemoved = true)
                if (res.isSuccess) {
                    recordStudentListDiff(school.id, beforeUndo, prevStudents, ChangeLogSource.UNDO)
                } else {
                    failedMsg = friendlyFirestoreErrorMessage(res.exceptionOrNull()!!)
                }
            }
            showMessage(failedMsg ?: "সর্বশেষ সেভ করা পরিবর্তন ফিরিয়ে নেওয়া হয়েছে")
        }
    }

    private fun sanitizeStudentForPermissions(
        student: Student,
        existing: Student?,
        perm: TeacherPermissions
    ): Student? {
        if (existing == null) {
            if (!perm.canManageStudents || !perm.canAccessClass(student.cls)) return null
            val filteredM = if (perm.allSubjects) student.m else student.m.filterKeys { k ->
                val sub = k.substringBefore('_')
                perm.canEditSubject(sub)
            }
            val attendancePrefixes = listOf("DAYS_", "PRES_", "ACT_", "DISC_", "COND_", "REM_")
            val filteredX = student.x.filterKeys { k ->
                when {
                    attendancePrefixes.any { k.startsWith(it) } -> perm.canEditAttendance
                    isAbsentXKey(k) -> absentSubjectFromXKey(k)?.let { perm.canEditSubject(it) } == true
                    else -> true
                }
            }
            val sanitizedNew = student.copy(m = filteredM, x = filteredX)
            return StudentAuditHelper.stampForSave(
                candidate = sanitizedNew,
                existing = null,
                canManageStudents = perm.canManageStudents
            )
        }

        if (!perm.canAccessClass(existing.cls)) return null

        val nextM = if (perm.allSubjects) {
            student.m
        } else {
            existing.m.toMutableMap().apply {
                // Keep untouched keys from existing; only add/update/remove allowed subject keys
                keys.toList().forEach { k ->
                    val sub = k.substringBefore('_')
                    if (perm.canEditSubject(sub) && !student.m.containsKey(k)) remove(k)
                }
                student.m.forEach { (k, v) ->
                    val sub = k.substringBefore('_')
                    if (perm.canEditSubject(sub)) put(k, v)
                }
            }
        }

        val attendancePrefixKeys = setOf("DAYS_", "PRES_", "ACT_", "DISC_", "COND_", "REM_")
        fun isAttendanceKey(k: String): Boolean = attendancePrefixKeys.any { k.startsWith(it) }
        fun isPermittedAbsentKey(k: String): Boolean =
            isAbsentXKey(k) && absentSubjectFromXKey(k)?.let { perm.canEditSubject(it) } == true

        val nextX = existing.x.toMutableMap().apply {
            if (perm.canEditAttendance) {
                keys.toList().forEach { k -> if (isAttendanceKey(k) && !student.x.containsKey(k)) remove(k) }
                student.x.forEach { (k, v) -> if (isAttendanceKey(k)) put(k, v) }
            }
            keys.toList().forEach { k ->
                if (isPermittedAbsentKey(k) && !student.x.containsKey(k)) remove(k)
            }
            student.x.forEach { (k, v) ->
                if (isPermittedAbsentKey(k)) put(k, v)
            }
            if (perm.canManageStudents) {
                keys.toList().forEach { k ->
                    if (!isAttendanceKey(k) && !isAbsentXKey(k) && !student.x.containsKey(k)) remove(k)
                }
                student.x.forEach { (k, v) ->
                    if (!isAttendanceKey(k) && !isAbsentXKey(k)) put(k, v)
                }
            }
        }

        val sanitized = if (perm.canManageStudents && perm.canAccessClass(student.cls)) {
            student.copy(m = nextM, x = nextX)
        } else {
            existing.copy(m = nextM, x = nextX)
        }
        return StudentAuditHelper.stampForSave(
            candidate = sanitized,
            existing = existing,
            canManageStudents = perm.canManageStudents
        )
    }

    fun upsertStudent(student: Student) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val existing = students.value.find { it.id == student.id }
        val candidate = if (existing == null && !student.x.containsKey(X_KEY_PROMO_STATUS)) {
            student.copy(x = student.x + (X_KEY_PROMO_STATUS to PROMO_STATUS_NEW))
        } else {
            student
        }
        val perm = school.permissionsFor(currentUserId)
        val safeStudent = sanitizeStudentForPermissions(candidate, existing, perm)
        if (safeStudent == null) {
            showMessage("এই শিক্ষার্থীর তথ্য পরিবর্তন করার অনুমতি আপনার নেই")
            return
        }
        viewModelScope.launch {
            cloudRepo.upsertStudent(school.id, safeStudent, existing)
                .onSuccess {
                    recordStudentListDiff(
                        schoolId = school.id,
                        prevList = listOfNotNull(existing),
                        nextList = listOf(safeStudent),
                        source = ChangeLogSource.MANUAL_EDIT
                    )
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun patchStudentField(studentId: String, fieldPath: String, value: Any?) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        val target = students.value.find { it.id == studentId } ?: return
        if (!perm.canAccessClass(target.cls)) {
            showMessage("এই শ্রেণির তথ্য পরিবর্তনের অনুমতি নেই")
            return
        }
        val allowed = when {
            fieldPath.startsWith("m.") -> {
                val subKey = fieldPath.removePrefix("m.").substringBefore('_')
                perm.canEditSubject(subKey)
            }
            fieldPath.startsWith("x.") -> {
                val xKey = fieldPath.removePrefix("x.")
                val isAtt = listOf("DAYS_", "PRES_", "ACT_", "DISC_", "COND_", "REM_").any { xKey.startsWith(it) }
                when {
                    isAtt -> perm.canEditAttendance
                    isAbsentXKey(xKey) -> absentSubjectFromXKey(xKey)?.let { perm.canEditSubject(it) } == true
                    else -> perm.canManageStudents
                }
            }
            else -> perm.canManageStudents
        }
        if (!allowed) {
            showMessage("এই ক্ষেত্রটি পরিবর্তনের অনুমতি আপনার নেই")
            return
        }
        val (logFieldType, logFieldKey, oldLogVal, newLogVal) = when {
            fieldPath.startsWith("m.") -> {
                val k = fieldPath.removePrefix("m.")
                val oldV = ActivityChangeLogStore.formatMarkForLog(target.m[k])
                val newNum = (value as? Number)?.toDouble() ?: (value as? String)?.let { parseMarkNumberOrNull(it) }
                val newV = ActivityChangeLogStore.formatMarkForLog(newNum)
                listOf("mark", k, oldV, newV)
            }
            fieldPath.startsWith("x.") -> {
                val k = fieldPath.removePrefix("x.")
                if (isAbsentXKey(k)) {
                    listOf("absent", k, ActivityChangeLogStore.formatAbsentForLog(target.x[k]), ActivityChangeLogStore.formatAbsentForLog(value?.toString()))
                } else {
                    listOf("text", k, target.x[k]?.trim().orEmpty(), value?.toString()?.trim().orEmpty())
                }
            }
            else -> {
                val oldV = when (fieldPath) {
                    "name" -> target.name
                    "roll" -> if (target.roll > 0) bn(target.roll.toString()) else ""
                    "guardian" -> target.guardian
                    "mobile" -> target.mobile
                    "village" -> target.village
                    "religion" -> target.religion
                    else -> ""
                }
                listOf("standard", fieldPath, oldV, value?.toString()?.trim().orEmpty())
            }
        }
        viewModelScope.launch {
            cloudRepo.patchStudentField(school.id, studentId, fieldPath, value)
                .onSuccess {
                    if (!isSystemAuditXKey(logFieldKey) && oldLogVal != newLogVal) {
                        recordChangeEntries(
                            school.id,
                            listOf(
                                ActivityChangeLogEntry(
                                    schoolId = school.id,
                                    timestampMs = System.currentTimeMillis(),
                                    source = ChangeLogSource.MANUAL_EDIT,
                                    studentId = target.id,
                                    cls = target.cls,
                                    roll = target.roll,
                                    studentName = target.name,
                                    fieldType = logFieldType,
                                    fieldKey = logFieldKey,
                                    fieldLabelBn = ActivityChangeLogStore.friendlyFieldLabelBn(logFieldType, logFieldKey, settings.value),
                                    oldValue = oldLogVal,
                                    newValue = newLogVal
                                )
                            )
                        )
                    }
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun batchUpdateTraits(
        studentIds: Set<String>,
        xKeys: Set<String>,
        value: String?
    ) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canEditAttendance) {
            showMessage("গুণাবলি সম্পাদনার অনুমতি আপনার নেই")
            return
        }
        val validTraitKeys = xKeys.filter { k ->
            k.startsWith("ACT_") || k.startsWith("DISC_") || k.startsWith("COND_")
        }
        if (studentIds.isEmpty() || validTraitKeys.isEmpty()) {
            showMessage("অন্তত ১ জন শিক্ষার্থী ও ১টি গুণাবলি নির্বাচন করুন")
            return
        }
        val cleanVal = value?.trim()?.takeIf { it in setOf("ক", "খ", "গ") }
        val allowedIds = students.value
            .filter { it.id in studentIds && perm.canAccessClass(it.cls) }
            .map { it.id }
        if (allowedIds.isEmpty()) {
            showMessage("অনুমোদিত কোনো শিক্ষার্থী নির্বাচিত হয়নি")
            return
        }
        val xUpdates = validTraitKeys.associateWith { cleanVal }
        val snapshotTargets = students.value.filter { it.id in allowedIds }
        viewModelScope.launch {
            cloudRepo.patchBatchXFields(school.id, allowedIds, xUpdates)
                .onSuccess {
                    val nowMs = System.currentTimeMillis()
                    val st = settings.value
                    val logItems = snapshotTargets.flatMap { stu ->
                        xUpdates.mapNotNull { (xk, nv) ->
                            val oldV = stu.x[xk]?.trim().orEmpty()
                            val newV = nv?.trim().orEmpty()
                            if (oldV == newV) null else ActivityChangeLogEntry(
                                schoolId = school.id,
                                timestampMs = nowMs,
                                source = ChangeLogSource.BATCH_EDIT,
                                studentId = stu.id,
                                cls = stu.cls,
                                roll = stu.roll,
                                studentName = stu.name,
                                fieldType = "text",
                                fieldKey = xk,
                                fieldLabelBn = ActivityChangeLogStore.friendlyFieldLabelBn("text", xk, st),
                                oldValue = oldV,
                                newValue = newV
                            )
                        }
                    }
                    recordChangeEntries(school.id, logItems)
                    val valLabel = if (cleanVal == null) "ফাঁকা (মুছে ফেলা)" else "'$cleanVal'"
                    showMessage("${bn(allowedIds.size.toString())} জন শিক্ষার্থীর গুণাবলি $valLabel হিসেবে আপডেট হয়েছে")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun batchUpdateAttendance(
        studentIds: Set<String>,
        term: Int,
        workingDays: Int?,
        presentDays: Int?
    ) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canEditAttendance) {
            showMessage("উপস্থিতি ও কার্যদিবস সম্পাদনার অনুমতি আপনার নেই")
            return
        }
        val safeTerm = term.coerceIn(1, 3)
        if (studentIds.isEmpty()) {
            showMessage("অন্তত ১ জন শিক্ষার্থী নির্বাচন করুন")
            return
        }
        if (workingDays == null && presentDays == null) {
            showMessage("কার্যদিবস বা উপস্থিতির সংখ্যা লিখুন")
            return
        }
        if ((workingDays != null && workingDays !in 0..365) || (presentDays != null && presentDays !in 0..365)) {
            showMessage("সংখ্যা ০ থেকে ৩৬৫ এর মধ্যে হতে হবে")
            return
        }
        if (workingDays != null && presentDays != null && presentDays > workingDays) {
            showMessage("উপস্থিতি কার্যদিবসের চেয়ে বেশি হতে পারবে না")
            return
        }
        val allowedIds = students.value
            .filter { it.id in studentIds && perm.canAccessClass(it.cls) }
            .map { it.id }
        if (allowedIds.isEmpty()) {
            showMessage("অনুমোদিত কোনো শিক্ষার্থী নির্বাচিত হয়নি")
            return
        }
        val xUpdates = buildMap<String, String?> {
            workingDays?.let { put("DAYS_$safeTerm", it.toString()) }
            presentDays?.let { put("PRES_$safeTerm", it.toString()) }
        }
        val snapshotTargets = students.value.filter { it.id in allowedIds }
        viewModelScope.launch {
            cloudRepo.patchBatchXFields(school.id, allowedIds, xUpdates)
                .onSuccess {
                    val nowMs = System.currentTimeMillis()
                    val st = settings.value
                    val logItems = snapshotTargets.flatMap { stu ->
                        xUpdates.mapNotNull { (xk, nv) ->
                            val oldV = stu.x[xk]?.trim().orEmpty()
                            val newV = nv?.trim().orEmpty()
                            if (oldV == newV) null else ActivityChangeLogEntry(
                                schoolId = school.id,
                                timestampMs = nowMs,
                                source = ChangeLogSource.BATCH_EDIT,
                                studentId = stu.id,
                                cls = stu.cls,
                                roll = stu.roll,
                                studentName = stu.name,
                                fieldType = "text",
                                fieldKey = xk,
                                fieldLabelBn = ActivityChangeLogStore.friendlyFieldLabelBn("text", xk, st),
                                oldValue = oldV,
                                newValue = newV
                            )
                        }
                    }
                    recordChangeEntries(school.id, logItems)
                    val what = when {
                        workingDays != null && presentDays != null -> "কার্যদিবস ও উপস্থিতি"
                        workingDays != null -> "কার্যদিবস"
                        else -> "উপস্থিতি"
                    }
                    showMessage("${bn(allowedIds.size.toString())} জন শিক্ষার্থীর $what আপডেট হয়েছে")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun batchUpdateRemarks(
        term: Int,
        remarksByStudentId: Map<String, String?>
    ) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canEditAttendance) {
            showMessage("মন্তব্য সম্পাদনার অনুমতি আপনার নেই")
            return
        }
        val safeTerm = term.coerceIn(1, 3)
        val allowedIds = students.value
            .filter { it.id in remarksByStudentId.keys && perm.canAccessClass(it.cls) }
            .map { it.id }
            .toSet()
        val filteredUpdates = remarksByStudentId.filterKeys { it in allowedIds }
        if (filteredUpdates.isEmpty()) {
            showMessage("আপডেট করার মতো কোনো শিক্ষার্থী পাওয়া যায়নি")
            return
        }
        val snapshotTargets = students.value.filter { it.id in filteredUpdates.keys }
        val remKey = "REM_$safeTerm"
        viewModelScope.launch {
            cloudRepo.patchBatchPerStudentXField(school.id, remKey, filteredUpdates)
                .onSuccess {
                    val nowMs = System.currentTimeMillis()
                    val labelBn = ActivityChangeLogStore.friendlyFieldLabelBn("text", remKey, settings.value)
                    val logItems = snapshotTargets.mapNotNull { stu ->
                        val oldV = stu.x[remKey]?.trim().orEmpty()
                        val newV = filteredUpdates[stu.id]?.trim().orEmpty()
                        if (oldV == newV) null else ActivityChangeLogEntry(
                            schoolId = school.id,
                            timestampMs = nowMs,
                            source = ChangeLogSource.BATCH_EDIT,
                            studentId = stu.id,
                            cls = stu.cls,
                            roll = stu.roll,
                            studentName = stu.name,
                            fieldType = "text",
                            fieldKey = remKey,
                            fieldLabelBn = labelBn,
                            oldValue = oldV,
                            newValue = newV
                        )
                    }
                    recordChangeEntries(school.id, logItems)
                    showMessage("${bn(filteredUpdates.size.toString())} জন শিক্ষার্থীর অটো মন্তব্য সংরক্ষিত হয়েছে")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun deleteStudent(id: String) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val target = students.value.find { it.id == id } ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents || !perm.canAccessClass(target.cls)) {
            showMessage("শিক্ষার্থী মুছে ফেলার অনুমতি আপনার নেই")
            return
        }
        if (_studioStudentId.value == id) _studioStudentId.value = null
        viewModelScope.launch {
            cloudRepo.deleteStudent(school.id, id)
                .onSuccess {
                    recordStudentListDiff(
                        schoolId = school.id,
                        prevList = listOf(target),
                        nextList = emptyList(),
                        source = ChangeLogSource.MANUAL_EDIT
                    )
                    // Delete only local cache without marking active-card clear; Drive keeps photo archived!
                    StudentPhotoStore.deletePhoto(appContext, id, notifyCloudSync = false)
                    val label = target.name.ifBlank {
                        if (target.roll <= 0) "রোল বিহীন শিক্ষার্থী" else "রোল ${bn(target.roll.toString())}"
                    }
                    showMessage("$label মুছে ফেলা হয়েছে")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun selectPdfFont(fontId: String) {
        val valid = if (BENGALI_PDF_FONT_LIST.any { it.id == fontId }) fontId else "noto_serif"
        _localPdfFontOverride.value = valid
        Repo.savePdfFontOverride(appContext, valid)

        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) return

        val next = school.settings.copy(pdfFont = valid)
        viewModelScope.launch {
            cloudRepo.updateSchoolSettings(school, next).onFailure { e ->
                val fsEx = generateSequence(e) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsEx?.code != com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
            }
        }
    }

    fun selectPdfEnglishFont(fontId: String) {
        val valid = if (ENGLISH_PDF_FONT_LIST.any { it.id == fontId }) fontId else "times_new_roman"
        _localPdfEnglishFontOverride.value = valid
        Repo.savePdfEnglishFontOverride(appContext, valid)

        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) return

        val next = school.settings.copy(pdfEnglishFont = valid)
        viewModelScope.launch {
            cloudRepo.updateSchoolSettings(school, next).onFailure { e ->
                val fsEx = generateSequence(e) { it.cause }
                    .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsEx?.code != com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
            }
        }
    }

    fun updateSettings(newSettings: Settings) {
        val currentSettings = settings.value
        val bnChanged = newSettings.pdfFont != currentSettings.pdfFont
        val enChanged = newSettings.pdfEnglishFont != currentSettings.pdfEnglishFont
        val onlyFontsChanged = (bnChanged || enChanged) &&
            newSettings == currentSettings.copy(
                pdfFont = newSettings.pdfFont,
                pdfEnglishFont = newSettings.pdfEnglishFont
            )
        if (onlyFontsChanged) {
            if (bnChanged) selectPdfFont(newSettings.pdfFont)
            if (enChanged) selectPdfEnglishFont(newSettings.pdfEnglishFont)
            return
        }

        if (!ensureYearUnlockedForEdit()) return

        val school = activeSchool.value
        if (school == null) {
            showMessage("আগে একটি বিদ্যালয় তৈরি বা নির্বাচন করুন")
            return
        }
        if (!school.isAdmin(currentUserId)) {
            showMessage("বিদ্যালয়ের সেটিংস পরিবর্তনের অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        if (bnChanged) {
            val validBn = if (BENGALI_PDF_FONT_LIST.any { it.id == newSettings.pdfFont }) newSettings.pdfFont else "noto_serif"
            _localPdfFontOverride.value = validBn
            Repo.savePdfFontOverride(appContext, validBn)
        }
        if (enChanged) {
            val validEn = if (ENGLISH_PDF_FONT_LIST.any { it.id == newSettings.pdfEnglishFont }) newSettings.pdfEnglishFont else "times_new_roman"
            _localPdfEnglishFontOverride.value = validEn
            Repo.savePdfEnglishFontOverride(appContext, validEn)
        }
        if (newSettings.schoolAddress != currentSettings.schoolAddress) {
            _localSchoolAddressOverride.value = null
            Repo.saveSchoolAddressOverride(appContext, null)
        }
        // Educative safety: academic year cannot be mutated directly via general settings save;
        // it must go through Settings Archive/Switch confirmation or 1-click Promotion.
        val safeNewSettings = newSettings.copy(year = currentSettings.year)
        viewModelScope.launch {
            cloudRepo.updateSchoolSettings(school, safeNewSettings).onFailure { e ->
                showMessage(friendlyFirestoreErrorMessage(e))
            }
        }
    }

    fun updateResultRules(nextRules: ResultEvaluationRules) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value
        if (school == null) {
            showMessage("আগে একটি বিদ্যালয় তৈরি বা নির্বাচন করুন")
            return
        }
        if (!school.isAdmin(currentUserId)) {
            showMessage("শর্তাবলী পরিবর্তনের অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        _optimisticResultRules.value = nextRules
        viewModelScope.launch {
            cloudRepo.updateSchoolResultRules(school, nextRules)
                .onSuccess {
                    if (_optimisticResultRules.value == nextRules) {
                        _optimisticResultRules.value = null
                    }
                }
                .onFailure { e ->
                    if (_optimisticResultRules.value == nextRules) {
                        _optimisticResultRules.value = null
                    }
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun updateCoverAddress(address: String) {
        val clean = address.trim().take(240)
        val school = activeSchool.value
        if (clean.isNotEmpty() && !_showCoverAddressInReport.value) {
            setShowCoverAddressInReport(true)
        }
        if (school != null && school.isAdmin(currentUserId)) {
            if (!ensureYearUnlockedForEdit()) return
            _localSchoolAddressOverride.value = null
            Repo.saveSchoolAddressOverride(appContext, null)
            val base = school.settings
            viewModelScope.launch {
                cloudRepo.updateSchoolSettings(school, base.copy(schoolAddress = clean))
                    .onSuccess {
                        showMessage("প্রচ্ছদের ঠিকানা সংরক্ষিত হয়েছে")
                    }
                    .onFailure { e ->
                        showMessage(friendlyFirestoreErrorMessage(e))
                    }
            }
        } else {
            _localSchoolAddressOverride.value = clean
            Repo.saveSchoolAddressOverride(appContext, clean)
            showMessage("এই ডিভাইসের প্রতিবেদনে ঠিকানা সংরক্ষিত হয়েছে")
        }
    }

    fun addCustomField(label: String): Boolean {
        if (!ensureYearUnlockedForEdit()) return false
        val school = activeSchool.value ?: return false
        if (!school.isAdmin(currentUserId)) {
            showMessage("নতুন কাস্টম ফিল্ড যোগ করার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return false
        }
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return false
        val existing = settings.value.customFields
        if (existing.any { it.label.equals(trimmed, ignoreCase = true) }) {
            showMessage("এই নামে একটি ফিল্ড ইতিমধ্যে আছে")
            return false
        }
        val key = Repo.makeCustomFieldKey(trimmed, existing.map { it.key }.toSet())
        val next = settings.value.copy(customFields = existing + CustomFieldDef(key, trimmed))
        updateSettings(next)
        return true
    }

    fun removeCustomField(key: String) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("কাস্টম ফিল্ড মুছার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        val removed = settings.value.customFields.find { it.key == key }
        val next = settings.value.copy(
            customFields = settings.value.customFields.filter { it.key != key }
        )
        updateSettings(next)
        if (removed != null) {
            showMessage("\"${removed.label}\" ফিল্ড মুছে ফেলা হয়েছে")
        }
    }

    fun recoverOrphanKeyToMotherName(sourceKey: String) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("তথ্য পুনরুদ্ধারের অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        val cleanKey = sourceKey.trim()
        if (cleanKey.isEmpty()) return
        val prevList = students.value
        var recoveredCount = 0
        val nextList = prevList.map { st ->
            val orphanVal = st.x[cleanKey]?.trim().orEmpty()
            if (orphanVal.isEmpty()) {
                st
            } else {
                recoveredCount++
                val nextX = st.x.toMutableMap()
                if (nextX[X_KEY_MOTHER].isNullOrBlank()) {
                    nextX[X_KEY_MOTHER] = orphanVal
                }
                nextX.remove(cleanKey)
                st.copy(x = nextX)
            }
        }
        if (recoveredCount == 0) {
            showMessage("এই ফিল্ডে পুনরুদ্ধারের মতো কোনো তথ্য পাওয়া যায়নি")
            return
        }
        viewModelScope.launch {
            cloudRepo.syncBatchStudents(school.id, prevList, nextList, deleteRemoved = false)
                .onSuccess {
                    showMessage("মোট ${bn(recoveredCount.toString())} জন শিক্ষার্থীর মাতার নাম স্থায়ীভাবে পুনরুদ্ধার হয়েছে")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun restoreOrphanKeyAsCustomField(sourceKey: String, label: String) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("কাস্টম ফিল্ড ফিরিয়ে আনার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        val cleanKey = sourceKey.trim()
        val cleanLabel = label.trim().ifBlank { cleanKey }
        if (cleanKey.isEmpty()) return
        val existing = settings.value.customFields
        if (existing.any { it.key == cleanKey }) {
            showMessage("এই ফিল্ড ইতিমধ্যে তালিকায় আছে")
            return
        }
        val next = settings.value.copy(customFields = existing + CustomFieldDef(cleanKey, cleanLabel))
        updateSettings(next)
        showMessage("\"$cleanLabel\" ফিল্ড ও এর সংরক্ষিত তথ্য ফিরিয়ে আনা হয়েছে")
    }

    fun addCustomClass(
        nameBn: String,
        shortBn: String = "",
        syllabusTier: Int = 3
    ): Boolean {
        if (!ensureYearUnlockedForEdit()) return false
        val school = activeSchool.value ?: return false
        if (!school.isAdmin(currentUserId)) {
            showMessage("নতুন শ্রেণি যোগ করার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return false
        }
        val trimmed = nameBn.trim()
        if (trimmed.isEmpty()) {
            showMessage("শ্রেণির নাম লিখুন")
            return false
        }
        val current = settings.value
        if (isPrePrimaryName(trimmed, shortBn)) {
            showMessage("প্রাক-প্রাথমিক ইতিমধ্যেই মূল শ্রেণি হিসেবে চালু আছে")
            return false
        }
        if (activeSchoolClasses(current).any { it.nameBn.equals(trimmed, ignoreCase = true) }) {
            showMessage("এই নামে একটি শ্রেণি ইতিমধ্যে আছে")
            return false
        }
        val nextId = nextAvailableCustomClassId(current.customClasses)
        if (nextId == null) {
            showMessage("সর্বোচ্চ সংখ্যক নতুন শ্রেণি যোগ করা হয়েছে")
            return false
        }
        val cleanShort = shortBn.trim().ifBlank { defaultShortClassLabel(trimmed, nextId) }.take(8)
        val tier = if (syllabusTier <= 2) 1 else 3
        val newDef = CustomClassDef(
            id = nextId,
            nameBn = trimmed,
            shortBn = cleanShort,
            syllabusTier = tier
        )
        val updatedCustom = (current.customClasses + newDef).sortedBy { it.id }
        SchoolClassRegistry.update(updatedCustom)
        val next = current.copy(customClasses = updatedCustom)
        updateSettings(next)
        _selectedClass.value = nextId
        showMessage("\"$trimmed\" শ্রেণি যোগ করা হয়েছে")
        return true
    }

    fun removeCustomClass(classId: Int) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("শ্রেণি মুছে ফেলার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        val current = settings.value
        val targetDef = current.customClasses.find { it.id == classId }
        if (isCoreClassId(classId, current) || (targetDef != null && isPrePrimaryCustomDef(targetDef))) {
            showMessage("প্রাক-প্রাথমিক ও মূল ১ম–৫ম শ্রেণি মুছে ফেলা যায় না")
            return
        }
        val removed = targetDef ?: return
        val updatedCustom = current.customClasses.filter { it.id != classId }
        SchoolClassRegistry.update(updatedCustom)
        val next = current.copy(
            customClasses = updatedCustom,
            teachers = current.teachers - classId,
            teacherMobiles = current.teacherMobiles - classId
        )
        updateSettings(next)
        if (_selectedClass.value == classId) {
            _selectedClass.value = 1
        }
        showMessage("\"${removed.nameBn}\" শ্রেণি তালিকা থেকে সরানো হয়েছে")
    }

    fun applyCsvImport(summary: Repo.CsvImportSummary) {
        applyCsvImportInternal(summary, closeDialogs = true)
    }

    fun applyCsvImportGroup(summary: Repo.CsvImportSummary) {
        applyCsvImportInternal(summary, closeDialogs = false)
    }

    private fun applyCsvImportInternal(summary: Repo.CsvImportSummary, closeDialogs: Boolean) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents) {
            showMessage("CSV ইমপোর্টের অনুমতি আপনার নেই")
            closeCsvImport()
            closeBasicStudentImport()
            return
        }
        val isUserAdmin = school.isAdmin(currentUserId)
        val hasSchemaAdditions = summary.createdFields.isNotEmpty() || summary.createdClasses.isNotEmpty()
        if (hasSchemaAdditions && !isUserAdmin) {
            showMessage("নতুন শ্রেণি বা কাস্টম ফিল্ড যোগ করতে বিদ্যালয়ের অ্যাডমিন অনুমতি প্রয়োজন")
            closeCsvImport()
            closeBasicStudentImport()
            return
        }
        val prevList = students.value
        val prevSettingsSnapshot = if (hasSchemaAdditions && isUserAdmin) school.settings else null
        val existingById = prevList.associateBy { it.id }
        val safeStudents = if (isUserAdmin) {
            val nowMs = System.currentTimeMillis()
            summary.students.map { candidate ->
                StudentAuditHelper.stampForSave(
                    candidate = candidate,
                    existing = existingById[candidate.id],
                    canManageStudents = true,
                    nowMillis = nowMs
                )
            }
        } else {
            summary.students.mapNotNull { candidate ->
                sanitizeStudentForPermissions(candidate, existingById[candidate.id], perm)
            }
        }
        if (closeDialogs) {
            closeCsvImport()
            closeBasicStudentImport()
        }
        viewModelScope.launch {
            if (hasSchemaAdditions && isUserAdmin) {
                if (summary.createdClasses.isNotEmpty()) {
                    SchoolClassRegistry.update(summary.settings.customClasses)
                }
                val settingsRes = cloudRepo.updateSchoolSettings(school, summary.settings)
                if (settingsRes.isFailure) {
                    showMessage(friendlyFirestoreErrorMessage(settingsRes.exceptionOrNull()!!))
                    return@launch
                }
            }
            cloudRepo.syncBatchStudents(school.id, prevList, safeStudents, deleteRemoved = false)
                .onSuccess {
                    recordStudentListDiff(school.id, prevList, safeStudents, ChangeLogSource.CSV_IMPORT)
                    val msg = buildString {
                        append("ইমপোর্ট সম্পন্ন: নতুন ${bn(summary.addedCount.toString())} জন, হালনাগাদ ${bn(summary.updatedCount.toString())} জন")
                        if (summary.skippedDuplicateCount > 0) {
                            append(", ডুপ্লিকেট বাদ ${bn(summary.skippedDuplicateCount.toString())} জন")
                        }
                        if (summary.createdClasses.isNotEmpty() && isUserAdmin) {
                            append(", নতুন শ্রেণি ${bn(summary.createdClasses.size.toString())}টি")
                        }
                        if (summary.createdFields.isNotEmpty() && isUserAdmin) {
                            append(", নতুন ফিল্ড ${bn(summary.createdFields.size.toString())}টি")
                        }
                    }
                    showUndoableMessage(
                        msg = msg,
                        snapshot = BatchCommitUndoSnapshot(
                            schoolId = school.id,
                            prevStudents = prevList,
                            prevSettings = prevSettingsSnapshot
                        )
                    )
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun buildFullBackupJson(): String = Repo.toFullJson(
        ctx = appContext,
        list = students.value,
        st = settings.value,
        reportPrefs = Repo.loadReportBackupPrefs(appContext),
        sheetTemplates = sheetTemplateCache.getAll(),
        includeBinaryAssets = true,
        currentAcademicYear = multiYearState.value.currentAcademicYear.ifBlank { settings.value.year },
        academicSessions = multiYearState.value.sessions
    )

    private fun restoreCheckPrefs() = appContext.getSharedPreferences(
        "rm_drive_restore_check_${currentUserId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "user" }}",
        Context.MODE_PRIVATE
    )

    private fun markStartupRestoreChecked() {
        restoreCheckPrefs().edit().putBoolean("startup_checked", true).apply()
        (cloudRepo as? LocalUserSchoolGateway)?.markUserInitialized()
        autoBackupManager.setRestoreGuardPending(false)
    }

    private suspend fun checkStartupDriveRestoreIfNeeded() {
        if (restoreCheckPrefs().getBoolean("startup_checked", false)) return
        if (isBlankSeedInstall) {
            autoBackupManager.setRestoreGuardPending(true)
        }
        when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
            is DriveAuthOutcome.Authorized -> {
                ModularDriveSyncManager.discoverRemoteBackups(auth.accessToken)
                    .onSuccess { discovery ->
                        if (discovery.hasAnyBackup) {
                            autoBackupManager.setRestoreGuardPending(true)
                            _startupDriveRestorePrompt.value = StartupDriveRestorePromptState(
                                discovery = discovery,
                                needsDriveConsentFirst = false,
                                busy = false,
                                error = null
                            )
                        } else {
                            markStartupRestoreChecked()
                        }
                    }
                    .onFailure {
                        autoBackupManager.setRestoreGuardPending(false)
                    }
            }
            is DriveAuthOutcome.NeedsConsent -> {
                if (isBlankSeedInstall) {
                    autoBackupManager.setRestoreGuardPending(true)
                    _startupDriveRestorePrompt.value = StartupDriveRestorePromptState(
                        discovery = null,
                        needsDriveConsentFirst = true,
                        busy = false,
                        error = null
                    )
                } else {
                    markStartupRestoreChecked()
                }
            }
            is DriveAuthOutcome.Failed -> {
                autoBackupManager.setRestoreGuardPending(false)
            }
        }
    }

    fun confirmStartupDriveConsentCheck() {
        _startupDriveRestorePrompt.update { it?.copy(busy = true, error = null) }
        viewModelScope.launch {
            when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                is DriveAuthOutcome.Authorized -> {
                    discoverDriveForStartupPromptWithToken(auth.accessToken)
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.CheckStartupRestore
                    _pendingDriveConsent.value = auth.intentSender
                }
                is DriveAuthOutcome.Failed -> {
                    _startupDriveRestorePrompt.update {
                        it?.copy(busy = false, error = auth.message)
                    }
                }
            }
        }
    }

    private suspend fun discoverDriveForStartupPromptWithToken(accessToken: String) {
        ModularDriveSyncManager.discoverRemoteBackups(accessToken)
            .onSuccess { discovery ->
                if (discovery.hasAnyBackup) {
                    _startupDriveRestorePrompt.value = StartupDriveRestorePromptState(
                        discovery = discovery,
                        needsDriveConsentFirst = false,
                        busy = false,
                        error = null
                    )
                } else {
                    _startupDriveRestorePrompt.value = null
                    markStartupRestoreChecked()
                    showMessage("Google Drive-এ কোনো পূর্বের ব্যাকআপ পাওয়া যায়নি — নতুন করে শুরু করা হয়েছে")
                }
            }
            .onFailure { err ->
                _startupDriveRestorePrompt.update {
                    it?.copy(busy = false, error = err.localizedMessage ?: "Google Drive পরীক্ষা করা যায়নি")
                }
            }
    }

    fun dismissStartupRestoreAndKeepCurrent() {
        _startupDriveRestorePrompt.value = null
        markStartupRestoreChecked()
    }

    private suspend fun applyRestoredSnapshot(snapshot: RestoredSchoolSnapshot): Result<Unit> {
        val school = activeSchool.value ?: return Result.failure(IllegalStateException("সক্রিয় বিদ্যালয় পাওয়া যায়নি"))
        val prevList = students.value
        relockArchivedYears()
        if (snapshot.academicSessions.isNotEmpty()) {
            val targetCurrentYear = snapshot.currentAcademicYear.ifBlank { snapshot.settings.year }
            cloudRepo.restoreMultiYearSessions(
                schoolId = school.id,
                currentAcademicYear = targetCurrentYear,
                sessions = snapshot.academicSessions
            ).onFailure { return Result.failure(it) }
        }
        val settingsRes = cloudRepo.updateSchoolSettings(school, snapshot.settings)
        if (settingsRes.isFailure) return settingsRes

        Repo.saveSchoolAddressOverride(appContext, null)
        _localSchoolAddressOverride.value = null
        val decodedFonts = decodePdfFontPair(snapshot.settings.pdfFont, snapshot.settings.pdfEnglishFont)
        Repo.savePdfFontOverride(appContext, decodedFonts.bengaliFontId)
        _localPdfFontOverride.value = decodedFonts.bengaliFontId
        Repo.savePdfEnglishFontOverride(appContext, decodedFonts.englishFontId)
        _localPdfEnglishFontOverride.value = decodedFonts.englishFontId
        _optimisticResultRules.value = null

        snapshot.reportPrefs?.let { rp ->
            setIncludeClassHighestInReport(rp.includeClassHighest)
            setIncludeSummaryTableInReport(rp.includeSummaryTable)
            setSummaryTableColumns(rp.summaryTableColumns)
            setShowCoverAddressInReport(rp.showCoverAddress)
            setReportDesign(rp.reportDesign)
            setSingleTermReportTerm(rp.singleTermReportTerm)
            setSingleTermEstablishedYear(rp.singleTermEstablishedYear)
            setSingleTermShowHeadmasterSignature(rp.singleTermShowHeadmasterSignature)
            setSingleTermShowClassTeacherSignature(rp.singleTermShowClassTeacherSignature)
            setSingleTermWatermarkConfig(rp.singleTermWatermarkConfig)
            setSingleTermFontConfig(rp.singleTermFontConfig)
            setBookletShowHeadmasterSignature(rp.bookletShowHeadmasterSignature)
            setBookletShowClassTeacherSignature(rp.bookletShowClassTeacherSignature)
        }
        notifySignaturesChanged()
        _savedCustomForms.value = CustomFormLocalStore.loadRecords(appContext)

        val batchRes = cloudRepo.syncBatchStudents(school.id, prevList, snapshot.students, deleteRemoved = true)
        if (batchRes.isFailure) return batchRes

        if (snapshot.sheetTemplates.isNotEmpty()) {
            sheetTemplateCache.putAll(snapshot.sheetTemplates)
            withContext(Dispatchers.IO) {
                snapshot.sheetTemplates.forEach { meta ->
                    cloudRepo.saveSheetTemplate(school.id, meta)
                }
            }
        }
        onUiFontsChanged()
        markStartupRestoreChecked()
        _startupDriveRestorePrompt.value = null
        return Result.success(Unit)
    }

    fun restoreBackupJson(rawText: String) {
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("JSON রিস্টোর শুধুমাত্র বিদ্যালয়ের অ্যাডমিন করতে পারবেন")
            return
        }
        try {
            val bundle = Repo.fromBackupJson(rawText)
            viewModelScope.launch {
                withContext(Dispatchers.IO) {
                    Repo.restoreExtraBackupSections(appContext, bundle, replaceToolUsage = true)
                }
                _savedCustomForms.value = CustomFormLocalStore.loadRecords(appContext)
                val snap = RestoredSchoolSnapshot(
                    students = bundle.students,
                    settings = bundle.settings,
                    reportPrefs = bundle.reportPrefs,
                    sheetTemplates = bundle.sheetTemplates,
                    currentAcademicYear = bundle.currentAcademicYear,
                    academicSessions = bundle.academicSessions,
                    sourceLabel = "JSON ব্যাকআপ"
                )
                applyRestoredSnapshot(snap)
                    .onSuccess {
                        if (!isLocalPreviewMode && autoBackupManager.status.value.photoSyncEnabled) {
                            autoBackupManager.importPhotosFromDriveIfNeeded(
                                students = bundle.students,
                                settings = bundle.settings,
                                silent = true
                            )
                        }
                        val templateNote = if (bundle.sheetTemplates.isNotEmpty()) {
                            " ও ${bn(bundle.sheetTemplates.size.toString())}টি টেমপ্লেট"
                        } else ""
                        val sessionNote = if (bundle.academicSessions.size > 1) {
                            " · ${bn(bundle.academicSessions.size.toString())}টি শিক্ষাবর্ষ"
                        } else ""
                        showMessage("ব্যাকআপ রিস্টোর হয়েছে (${bn(bundle.students.size.toString())} জন শিক্ষার্থী$templateNote$sessionNote)")
                    }
                    .onFailure { e ->
                        showMessage(friendlyFirestoreErrorMessage(e))
                    }
            }
        } catch (e: Exception) {
            showMessage("রিস্টোর ব্যর্থ হয়েছে: ${e.message ?: "অবৈধ ফাইল"}")
        }
    }

    fun resetSampleData() {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("নমুনা ডাটা রিসেট শুধুমাত্র অ্যাডমিন করতে পারবেন")
            return
        }
        val prevList = students.value
        viewModelScope.launch {
            val keepSchoolSettings = DEFAULT_SETTINGS.copy(
                school = school.settings.school.ifBlank { DEFAULT_SETTINGS.school },
                schoolAddress = school.settings.schoolAddress,
                year = school.settings.year
            )
            cloudRepo.updateSchoolSettings(school, keepSchoolSettings)
            cloudRepo.syncBatchStudents(school.id, prevList, SAMPLE_STUDENTS, deleteRemoved = true)
                .onSuccess { showMessage("নমুনা ডাটা রিসেট করা হয়েছে") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun clearAllStudents() {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("সকল শিক্ষার্থী মুছে ফেলার অনুমতি শুধুমাত্র অ্যাডমিনের")
            return
        }
        val ids = students.value.map { it.id }
        _studioStudentId.value = null
        viewModelScope.launch {
            cloudRepo.deleteAllSchoolStudents(school.id, ids)
                .onSuccess { showMessage("সকল শিক্ষার্থীর তথ্য মুছে ফেলা হয়েছে") }
                .onFailure { e -> showMessage(friendlyFirestoreErrorMessage(e)) }
        }
    }

    fun executeDataReset(request: DataResetRequest) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        if (!school.isAdmin(currentUserId)) {
            showMessage("ডাটা রিসেটের অনুমতি শুধুমাত্র বিদ্যালয়ের অ্যাডমিনের")
            return
        }
        if (!DataResetEngine.isRequestValid(request)) {
            showMessage("রিসেটের জন্য বৈধ শ্রেণি বা অংশ নির্বাচন করুন")
            return
        }

        when (request.category) {
            DataResetCategory.SAMPLE_DATA -> {
                resetSampleData()
                return
            }
            DataResetCategory.ALL_STUDENTS -> {
                clearAllStudents()
                return
            }
            else -> Unit
        }

        val prevList = students.value
        val customKeys = settings.value.customFields.map { it.key }.toSet()
        val (nextList, affectedCount) = DataResetEngine.applyReset(
            students = prevList,
            request = request,
            customFieldKeys = customKeys
        )

        if (affectedCount == 0 && prevList == nextList) {
            showMessage("নির্বাচিত অংশে রিসেট করার মতো কোনো ডাটা পাওয়া যায়নি")
            return
        }

        if (request.category == DataResetCategory.CLASS_STUDENTS) {
            val currentStudioId = _studioStudentId.value
            if (currentStudioId != null && nextList.none { it.id == currentStudioId }) {
                _studioStudentId.value = null
            }
        }

        val deleteRemoved = request.category == DataResetCategory.CLASS_STUDENTS
        viewModelScope.launch {
            cloudRepo.syncBatchStudents(
                schoolId = school.id,
                previousList = prevList,
                nextList = nextList,
                deleteRemoved = deleteRemoved
            )
                .onSuccess {
                    val label = when (request.category) {
                        DataResetCategory.RESULTS -> "নির্বাচিত শ্রেণি ও বিষয়ের ফলাফল রিসেট হয়েছে"
                        DataResetCategory.ATTENDANCE_TRAITS -> "উপস্থিতি, গুণাবলী ও মন্তব্য রিসেট হয়েছে"
                        DataResetCategory.BASIC_INFO -> "শিক্ষার্থীদের বেসিক তথ্য রিসেট হয়েছে"
                        DataResetCategory.CLASS_STUDENTS -> "নির্বাচিত শ্রেণির শিক্ষার্থী মুছে ফেলা হয়েছে"
                        else -> "ডাটা রিসেট সম্পন্ন হয়েছে"
                    }
                    showMessage("$label (${bn(affectedCount.toString())} জন)")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    // ---------- 3-System Auto Backup (Local JSON + Google Drive + CSV) ----------

    fun toggleLocalAutoBackup(enabled: Boolean) {
        autoBackupManager.setLocalAutoBackupEnabled(enabled)
        if (enabled) {
            val school = activeSchool.value ?: return
            val st = settings.value
            val multiSnap = multiYearState.value
            viewModelScope.launch {
                autoBackupManager.runLocalBackupIfNeeded(
                    schoolId = school.id,
                    schoolCode = school.joinCode,
                    students = students.value,
                    settings = st,
                    force = true,
                    currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                    academicSessions = multiSnap.sessions
                )
            }
            showMessage("লোকাল অটো ব্যাকআপ চালু হয়েছে")
        } else {
            showMessage("লোকাল অটো ব্যাকআপ বন্ধ করা হয়েছে")
        }
    }

    fun setLocalBackupFolder(uri: Uri?) {
        autoBackupManager.setLocalFolderUri(uri)
        val school = activeSchool.value ?: return
        val st = settings.value
        val multiSnap = multiYearState.value
        viewModelScope.launch {
            autoBackupManager.runLocalBackupIfNeeded(
                schoolId = school.id,
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                academicSessions = multiSnap.sessions
            ).onSuccess {
                showMessage("নির্বাচিত ফোল্ডারে লোকাল ব্যাকআপ সংরক্ষিত হয়েছে")
            }.onFailure { e ->
                showMessage(e.localizedMessage ?: "ফোল্ডারে ব্যাকআপ লেখা যায়নি")
            }
        }
    }

    private fun scheduleModularDriveSyncAfterIdle(
        alreadySettledMs: Long = 0L,
        showPendingBadge: Boolean = true
    ) {
        modularDriveSyncJob?.cancel()
        val status = autoBackupManager.status.value
        if (isLocalPreviewMode || !status.driveSyncEnabled || status.restoreGuardPending) {
            autoBackupManager.setDriveSyncPending(false)
            return
        }
        if (showPendingBadge) {
            autoBackupManager.setDriveSyncPending(true)
        }
        val targetWaitMs = (status.driveSyncIdleDelaySec.coerceIn(10, 120) * 1000L - alreadySettledMs)
            .coerceAtLeast(1_500L)
        modularDriveSyncJob = viewModelScope.launch {
            try {
                delay(targetWaitMs)
                val cur = autoBackupManager.status.value
                if (isLocalPreviewMode || !cur.driveSyncEnabled || cur.restoreGuardPending) {
                    return@launch
                }
                val latestSchool = activeSchool.value ?: return@launch
                val latestStream = studentsAndMetaFlow.value
                if (latestStream.hadError || latestStream.loadedSchoolId != latestSchool.id) return@launch
                val latestSt = settings.value
                val latestMulti = multiYearState.value
                autoBackupManager.runModularDriveSyncIfNeeded(
                    schoolCode = latestSchool.joinCode,
                    students = latestStream.students,
                    settings = latestSt,
                    force = false,
                    enableOnSuccess = false,
                    reportPrefs = Repo.loadReportBackupPrefs(appContext),
                    sheetTemplates = sheetTemplateCache.getAll(),
                    currentAcademicYear = latestMulti.currentAcademicYear.ifBlank { latestSt.year },
                    academicSessions = latestMulti.sessions
                )
            } finally {
                autoBackupManager.setDriveSyncPending(false)
            }
        }
    }

    fun setDriveSyncIdleDelaySec(seconds: Int) {
        val wasPending = modularDriveSyncJob?.isActive == true
        autoBackupManager.setDriveSyncIdleDelaySec(seconds)
        if (wasPending) {
            scheduleModularDriveSyncAfterIdle(alreadySettledMs = 0L, showPendingBadge = true)
        }
        val label = com.kgps.result.backup.formatDriveSyncIdleOptionLabelBn(
            com.kgps.result.backup.normalizeDriveSyncIdleDelaySec(seconds)
        )
        showMessage("এডিট থামার $label পর অটো সিঙ্ক নির্ধারিত হয়েছে")
    }

    fun toggleDriveSync(enabled: Boolean) {
        autoBackupManager.setDriveSyncEnabled(enabled)
        if (!enabled) {
            modularDriveSyncJob?.cancel()
            autoBackupManager.setDriveSyncPending(false)
            showMessage("Google Drive মডুলার সিঙ্ক বন্ধ হয়েছে")
            return
        }
        syncDriveNow()
    }

    fun syncDriveNow() {
        val school = activeSchool.value ?: return
        modularDriveSyncJob?.cancel()
        autoBackupManager.setDriveSyncPending(false)
        val st = settings.value
        val multiSnap = multiYearState.value
        viewModelScope.launch {
            when (val outcome = autoBackupManager.runModularDriveSyncIfNeeded(
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                enableOnSuccess = true,
                reportPrefs = Repo.loadReportBackupPrefs(appContext),
                sheetTemplates = sheetTemplateCache.getAll(),
                currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                academicSessions = multiSnap.sessions
            )) {
                is DriveAuthOutcome.Authorized -> showMessage("ড্রাইভ সিঙ্ক সম্পন্ন · পূর্ণ ব্যাকআপের জন্য চেপে ধরুন")
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.ModularSyncNow
                    _pendingDriveConsent.value = outcome.intentSender
                }
                is DriveAuthOutcome.Failed -> showMessage(outcome.message)
            }
        }
    }

    fun restoreAllFromDriveNow() {
        _startupDriveRestorePrompt.update { it?.copy(busy = true, error = null) }
        viewModelScope.launch {
            _driveFilesLoading.value = true
            try {
                when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                    is DriveAuthOutcome.Authorized -> {
                        executeRestoreAllFromDriveWithToken(auth.accessToken)
                    }
                    is DriveAuthOutcome.NeedsConsent -> {
                        _pendingDriveAction.value = PendingDriveAction.RestoreAllFromDrive
                        _pendingDriveConsent.value = auth.intentSender
                    }
                    is DriveAuthOutcome.Failed -> {
                        _startupDriveRestorePrompt.update { it?.copy(busy = false, error = auth.message) }
                        showMessage(auth.message)
                    }
                }
            } finally {
                _driveFilesLoading.value = false
            }
        }
    }

    private suspend fun executeRestoreAllFromDriveWithToken(accessToken: String) {
        val res = withContext(Dispatchers.IO) {
            ModularDriveSyncManager.restoreAllFromDrive(appContext, currentUserId, accessToken)
        }
        res.onSuccess { snapshot ->
            applyRestoredSnapshot(snapshot)
                .onSuccess {
                    val photoOutcome = autoBackupManager.importPhotosWithToken(
                        accessToken = accessToken,
                        students = snapshot.students,
                        settings = snapshot.settings,
                        silent = true
                    ).getOrNull()
                    val downloadedPhotos = photoOutcome?.downloadedCount ?: 0
                    val photoNote = if (downloadedPhotos > 0) " · ${bn(downloadedPhotos.toString())}টি ছবি" else ""
                    showMessage("রিস্টোর সম্পন্ন (${snapshot.sourceLabel} · ${bn(snapshot.students.size.toString())} জন শিক্ষার্থী$photoNote)")
                }
                .onFailure { err ->
                    val msg = friendlyFirestoreErrorMessage(err)
                    _startupDriveRestorePrompt.update { it?.copy(busy = false, error = msg) }
                    showMessage(msg)
                }
        }.onFailure { err ->
            val msg = err.localizedMessage ?: "Google Drive থেকে রিস্টোর করা যায়নি"
            _startupDriveRestorePrompt.update { it?.copy(busy = false, error = msg) }
            showMessage(msg)
        }
    }

    fun toggleSecondaryDriveBackup(enabled: Boolean) {
        if (!enabled) {
            autoBackupManager.setSecondaryDriveEnabled(false)
            showMessage("সেকেন্ডারি ইমেইল পূর্ণ ব্যাকআপ বন্ধ হয়েছে")
            return
        }
        val email = autoBackupManager.status.value.secondaryDriveEmail.trim()
        if (email.isBlank()) {
            showMessage("আগে একটি সেকেন্ডারি Gmail ঠিকানা নির্বাচন করুন")
            return
        }
        autoBackupManager.setSecondaryDriveEnabled(true)
        backupSecondaryDriveNow(enableOnSuccess = true)
    }

    fun setSecondaryDriveAccount(email: String) {
        val clean = email.trim()
        autoBackupManager.setSecondaryDriveAccount(clean)
        if (clean.isBlank()) {
            showMessage("সেকেন্ডারি Gmail অ্যাকাউন্ট সরানো হয়েছে")
        } else {
            autoBackupManager.setSecondaryDriveEnabled(true)
            showMessage("সেকেন্ডারি Gmail সেট হয়েছে: $clean")
            backupSecondaryDriveNow(enableOnSuccess = true)
        }
    }

    fun backupSecondaryDriveNow(enableOnSuccess: Boolean = false) {
        val school = activeSchool.value ?: return
        val email = autoBackupManager.status.value.secondaryDriveEmail.trim()
        if (email.isBlank()) {
            showMessage("আগে একটি সেকেন্ডারি Gmail ঠিকানা নির্বাচন করুন")
            return
        }
        val st = settings.value
        val multiSnap = multiYearState.value
        viewModelScope.launch {
            when (val outcome = autoBackupManager.runSecondaryDriveBackupIfNeeded(
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                enableAutoOnSuccess = enableOnSuccess,
                reportPrefs = Repo.loadReportBackupPrefs(appContext),
                sheetTemplates = sheetTemplateCache.getAll(),
                currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                academicSessions = multiSnap.sessions
            )) {
                is DriveAuthOutcome.Authorized -> showMessage("সেকেন্ডারি Gmail-এ পূর্ণ ব্যাকআপ সম্পন্ন হয়েছে")
                is DriveAuthOutcome.NeedsConsent -> {
                    pendingSecondaryEnableOnConsent = enableOnSuccess
                    _pendingSecondaryDriveConsent.value = outcome.intentSender
                }
                is DriveAuthOutcome.Failed -> showMessage(outcome.message)
            }
        }
    }

    fun clearPendingSecondaryDriveConsent() {
        _pendingSecondaryDriveConsent.value = null
        pendingSecondaryEnableOnConsent = false
    }

    fun handleSecondaryDriveConsentIntentResult(resultCode: Int, data: Intent?) {
        _pendingSecondaryDriveConsent.value = null
        val enableAuto = pendingSecondaryEnableOnConsent
        pendingSecondaryEnableOnConsent = false

        if (resultCode != android.app.Activity.RESULT_OK) {
            showMessage("সেকেন্ডারি Gmail Drive অনুমতি বাতিল করা হয়েছে")
            return
        }
        val school = activeSchool.value ?: return
        viewModelScope.launch {
            when (val outcome = GoogleDriveBackupClient.handleConsentResult(appContext, data)) {
                is DriveAuthOutcome.Authorized -> {
                    val json = buildFullBackupJson()
                    autoBackupManager.uploadSecondaryWithToken(
                        accessToken = outcome.accessToken,
                        schoolCode = school.joinCode,
                        jsonContent = json,
                        enableAutoOnSuccess = enableAuto
                    )
                        .onSuccess { uploaded ->
                            showMessage("সেকেন্ডারি Gmail-এ পূর্ণ ব্যাকআপ সম্পন্ন: ${uploaded.name}")
                        }
                        .onFailure { err ->
                            showMessage(err.localizedMessage ?: "সেকেন্ডারি ইমেইল ব্যাকআপ ব্যর্থ")
                        }
                }
                is DriveAuthOutcome.Failed -> showMessage(outcome.message)
                is DriveAuthOutcome.NeedsConsent -> showMessage("সেকেন্ডারি Gmail Drive অনুমতি সম্পন্ন হয়নি")
            }
        }
    }

    fun toggleDriveAutoBackup(enabled: Boolean) {
        if (!enabled) {
            autoBackupManager.setDriveAutoBackupEnabled(false)
            showMessage("Google Drive অটো ব্যাকআপ বন্ধ হয়েছে")
            return
        }
        val school = activeSchool.value ?: return
        val st = settings.value
        val multiSnap = multiYearState.value
        viewModelScope.launch {
            when (val outcome = autoBackupManager.runDriveBackupIfNeeded(
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                enableAutoOnSuccess = true,
                reportPrefs = Repo.loadReportBackupPrefs(appContext),
                sheetTemplates = sheetTemplateCache.getAll(),
                currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                academicSessions = multiSnap.sessions
            )) {
                is DriveAuthOutcome.Authorized -> {
                    autoBackupManager.setDriveAutoBackupEnabled(true)
                    showMessage("Google Drive অটো ব্যাকআপ চালু ও সম্পন্ন হয়েছে")
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.EnableAutoAndUpload
                    _pendingDriveConsent.value = outcome.intentSender
                }
                is DriveAuthOutcome.Failed -> {
                    showMessage(outcome.message)
                }
            }
        }
    }

    fun toggleCsvAutoBackup(enabled: Boolean) {
        autoBackupManager.setCsvAutoBackupEnabled(enabled)
        if (enabled) {
            val school = activeSchool.value ?: return
            viewModelScope.launch {
                autoBackupManager.runCsvBackupIfNeeded(
                    schoolId = school.id,
                    schoolCode = school.joinCode,
                    students = students.value,
                    settings = settings.value,
                    force = true
                )
            }
            showMessage("CSV অটো ব্যাকআপ চালু হয়েছে")
        } else {
            showMessage("CSV অটো ব্যাকআপ বন্ধ করা হয়েছে")
        }
    }

    fun setCsvBackupFolder(uri: Uri?) {
        autoBackupManager.setCsvFolderUri(uri)
        val school = activeSchool.value ?: return
        viewModelScope.launch {
            autoBackupManager.runCsvBackupIfNeeded(
                schoolId = school.id,
                schoolCode = school.joinCode,
                students = students.value,
                settings = settings.value,
                force = true
            ).onSuccess {
                showMessage("নির্বাচিত ফোল্ডারে CSV ব্যাকআপ সংরক্ষিত হয়েছে")
            }.onFailure { e ->
                showMessage(e.localizedMessage ?: "ফোল্ডারে CSV ব্যাকআপ লেখা যায়নি")
            }
        }
    }

    fun setCsvHeaderStyle(style: CsvHeaderStyle) {
        autoBackupManager.setCsvHeaderStyle(style)
        showMessage("CSV হেডার ফরম্যাট: ${style.labelBn}")
        val school = activeSchool.value ?: return
        if (autoBackupManager.status.value.csvEnabled) {
            viewModelScope.launch {
                autoBackupManager.runCsvBackupIfNeeded(
                    schoolId = school.id,
                    schoolCode = school.joinCode,
                    students = students.value,
                    settings = settings.value,
                    force = true
                )
            }
        }
    }

    fun setCsvBackupFormat(format: CsvBackupFormat) {
        autoBackupManager.setCsvBackupFormat(format)
        showMessage("অটো ব্যাকআপ ফরম্যাট: ${format.labelBn}")
    }

    fun updateBackupSchedule(kind: BackupSystemKind, config: BackupScheduleConfig) {
        when (kind) {
            BackupSystemKind.LOCAL -> autoBackupManager.setLocalSchedule(config)
            BackupSystemKind.DRIVE -> autoBackupManager.setDriveSchedule(config)
            BackupSystemKind.SECONDARY_DRIVE -> autoBackupManager.setSecondaryDriveSchedule(config)
            BackupSystemKind.CSV -> autoBackupManager.setCsvSchedule(config)
        }
        val school = activeSchool.value
        if (school != null) {
            BackupWorkScheduler.syncAllSchedules(
                context = appContext,
                userId = currentUserId,
                schoolId = school.id,
                schoolCode = school.joinCode,
                status = autoBackupManager.status.value
            )
        }
        val kindLabel = when (kind) {
            BackupSystemKind.LOCAL -> "লোকাল JSON"
            BackupSystemKind.DRIVE -> "প্রাইমারি Drive"
            BackupSystemKind.SECONDARY_DRIVE -> "সেকেন্ডারি ইমেইল"
            BackupSystemKind.CSV -> "CSV"
        }
        val scheduleDesc = if (config.mode == BackupScheduleMode.ON_CHANGE) {
            config.mode.labelBn
        } else {
            "${config.mode.shortBn} · ${com.kgps.result.backup.BackupScheduleCalculator.formatTime12hBn(config.hour, config.minute)}"
        }
        showMessage("$kindLabel সময়সূচি: $scheduleDesc")
    }

    fun setBackupRetentionMode(kind: BackupSystemKind, mode: BackupFileRetentionMode) {
        when (kind) {
            BackupSystemKind.LOCAL -> autoBackupManager.setLocalRetentionMode(mode)
            BackupSystemKind.DRIVE -> autoBackupManager.setDriveRetentionMode(mode)
            BackupSystemKind.SECONDARY_DRIVE -> autoBackupManager.setSecondaryDriveRetentionMode(mode)
            BackupSystemKind.CSV -> autoBackupManager.setCsvRetentionMode(mode)
        }
        val kindLabel = when (kind) {
            BackupSystemKind.LOCAL -> "লোকাল JSON"
            BackupSystemKind.DRIVE -> "প্রাইমারি Drive"
            BackupSystemKind.SECONDARY_DRIVE -> "সেকেন্ডারি ইমেইল"
            BackupSystemKind.CSV -> if (autoBackupManager.status.value.csvBackupFormat == CsvBackupFormat.EXCEL) "Excel" else "CSV"
        }
        showMessage("$kindLabel ফাইল মোড: ${mode.shortBn}")
    }

    fun backupLocalNow() {
        val school = activeSchool.value ?: return
        val st = settings.value
        val multiSnap = multiYearState.value
        viewModelScope.launch {
            autoBackupManager.runLocalBackupIfNeeded(
                schoolId = school.id,
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                academicSessions = multiSnap.sessions
            ).onSuccess {
                showMessage("লোকাল JSON ব্যাকআপ সম্পন্ন হয়েছে")
            }.onFailure { e ->
                showMessage(e.localizedMessage ?: "লোকাল ব্যাকআপ ব্যর্থ")
            }
        }
    }

    fun backupDriveNow() {
        val school = activeSchool.value ?: return
        val st = settings.value
        val multiSnap = multiYearState.value
        viewModelScope.launch {
            when (val driveRes = autoBackupManager.runDriveBackupIfNeeded(
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                enableAutoOnSuccess = false,
                reportPrefs = Repo.loadReportBackupPrefs(appContext),
                sheetTemplates = sheetTemplateCache.getAll(),
                currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                academicSessions = multiSnap.sessions
            )) {
                is DriveAuthOutcome.Authorized -> showMessage("Google Drive পূর্ণ ব্যাকআপ সম্পন্ন হয়েছে")
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.UploadOnly
                    _pendingDriveConsent.value = driveRes.intentSender
                }
                is DriveAuthOutcome.Failed -> showMessage(driveRes.message)
            }
        }
    }

    fun backupCsvNow(formatOverride: CsvBackupFormat? = null) {
        val school = activeSchool.value ?: return
        val usedFormat = formatOverride ?: autoBackupManager.status.value.csvBackupFormat
        viewModelScope.launch {
            autoBackupManager.runCsvBackupIfNeeded(
                schoolId = school.id,
                schoolCode = school.joinCode,
                students = students.value,
                settings = settings.value,
                force = true,
                formatOverride = usedFormat
            ).onSuccess {
                val msg = when (usedFormat) {
                    CsvBackupFormat.CSV -> "১টি CSV ফাইলে সকল শ্রেণির এক্সপোর্ট সম্পন্ন হয়েছে (Downloads/ResultMaker)"
                    CsvBackupFormat.EXCEL -> "১টি Excel (.xlsx) ফাইলে আলাদা আলাদা শিটে এক্সপোর্ট সম্পন্ন হয়েছে"
                }
                showMessage(msg)
            }.onFailure { e ->
                showMessage(e.localizedMessage ?: "এক্সপোর্ট ব্যর্থ হয়েছে")
            }
        }
    }

    fun backupNowAll() {
        val school = activeSchool.value ?: return
        val st = settings.value
        val multiSnap = multiYearState.value
        val activeYearStr = multiSnap.currentAcademicYear.ifBlank { st.year }
        showMessage("পূর্ণ ব্যাকআপ শুরু হচ্ছে…")
        viewModelScope.launch {
            val (reportBackupPrefs, cachedTemplates) = withContext(Dispatchers.IO) {
                cloudRepo.flushPendingSaves()
                Repo.loadReportBackupPrefs(appContext) to sheetTemplateCache.getAll()
            }
            val localRes = autoBackupManager.runLocalBackupIfNeeded(
                schoolId = school.id,
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                reportPrefs = reportBackupPrefs,
                sheetTemplates = cachedTemplates,
                currentAcademicYear = activeYearStr,
                academicSessions = multiSnap.sessions
            )
            val csvRes = autoBackupManager.runCsvBackupIfNeeded(
                schoolId = school.id,
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true
            )
            if (autoBackupManager.status.value.driveSyncEnabled) {
                autoBackupManager.runModularDriveSyncIfNeeded(
                    schoolCode = school.joinCode,
                    students = students.value,
                    settings = st,
                    force = true,
                    enableOnSuccess = false,
                    reportPrefs = reportBackupPrefs,
                    sheetTemplates = cachedTemplates,
                    currentAcademicYear = activeYearStr,
                    academicSessions = multiSnap.sessions
                )
            }
            if (autoBackupManager.status.value.secondaryDriveEnabled &&
                autoBackupManager.status.value.secondaryDriveEmail.isNotBlank()
            ) {
                autoBackupManager.runSecondaryDriveBackupIfNeeded(
                    schoolCode = school.joinCode,
                    students = students.value,
                    settings = st,
                    force = true,
                    enableAutoOnSuccess = false,
                    reportPrefs = reportBackupPrefs,
                    sheetTemplates = cachedTemplates,
                    currentAcademicYear = activeYearStr,
                    academicSessions = multiSnap.sessions
                )
            }
            if (autoBackupManager.status.value.photoSyncEnabled) {
                autoBackupManager.runPhotoSyncIfNeeded(
                    schoolCode = school.joinCode,
                    students = students.value,
                    settings = st,
                    force = true
                )
            }
            when (val driveRes = autoBackupManager.runDriveBackupIfNeeded(
                schoolCode = school.joinCode,
                students = students.value,
                settings = st,
                force = true,
                enableAutoOnSuccess = false,
                reportPrefs = reportBackupPrefs,
                sheetTemplates = cachedTemplates,
                currentAcademicYear = activeYearStr,
                academicSessions = multiSnap.sessions
            )) {
                is DriveAuthOutcome.Authorized -> {
                    val localOk = localRes.isSuccess
                    val csvOk = csvRes.isSuccess
                    val msg = when {
                        localOk && csvOk -> "লোকাল, Google Drive (সিঙ্ক + ছবি + পূর্ণ) ও CSV — সব ব্যাকআপ সম্পন্ন হয়েছে"
                        else -> "Drive সম্পন্ন (লোকাল: ${if (localOk) "সফল" else "ত্রুটি"}, CSV: ${if (csvOk) "সফল" else "ত্রুটি"})"
                    }
                    showMessage(msg)
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.UploadOnly
                    _pendingDriveConsent.value = driveRes.intentSender
                }
                is DriveAuthOutcome.Failed -> {
                    val done = buildList {
                        if (localRes.isSuccess) add("লোকাল")
                        if (csvRes.isSuccess) add("CSV")
                    }
                    if (done.isNotEmpty()) {
                        showMessage("${done.joinToString(" ও ")} ব্যাকআপ হয়েছে। Drive ত্রুটি: ${driveRes.message}")
                    } else {
                        showMessage(driveRes.message)
                    }
                }
            }
        }
    }

    fun togglePhotoSync(enabled: Boolean) {
        autoBackupManager.setPhotoSyncEnabled(enabled)
        if (!enabled) {
            photoRosterSyncJob?.cancel()
            showMessage("Google Drive ছবি সাব-ব্যাকআপ বন্ধ করা হয়েছে")
            return
        }
        syncPhotosNow(enableOnSuccess = true)
    }

    fun syncPhotosNow(enableOnSuccess: Boolean = true) {
        val school = activeSchool.value ?: return
        viewModelScope.launch {
            when (val outcome = autoBackupManager.runPhotoSyncIfNeeded(
                schoolCode = school.joinCode,
                students = students.value,
                settings = settings.value,
                force = true,
                enableOnSuccess = enableOnSuccess
            )) {
                is DriveAuthOutcome.Authorized -> {
                    val summary = autoBackupManager.status.value.lastPhotoSyncSummary
                    showMessage(summary.ifBlank { "শিক্ষার্থীর ছবি Drive-এ সিঙ্ক হয়েছে" })
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.PhotoSyncNow
                    _pendingDriveConsent.value = outcome.intentSender
                }
                is DriveAuthOutcome.Failed -> showMessage(outcome.message)
            }
        }
    }

    fun importPhotosFromDriveNow() {
        viewModelScope.launch {
            when (val outcome = autoBackupManager.importPhotosFromDriveIfNeeded(
                students = students.value,
                settings = settings.value,
                forceOverwrite = false,
                silent = false
            )) {
                is DriveAuthOutcome.Authorized -> {
                    val summary = autoBackupManager.status.value.lastPhotoSyncSummary
                    showMessage(summary.ifBlank { "Google Drive থেকে ছবি ইমপোর্ট সম্পন্ন হয়েছে" })
                }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.PhotoImportFromDrive
                    _pendingDriveConsent.value = outcome.intentSender
                }
                is DriveAuthOutcome.Failed -> showMessage(outcome.message)
            }
        }
    }

    fun openPhotoArchive() {
        _photoArchiveOpen.value = true
        refreshPhotoArchive()
    }

    fun closePhotoArchive() {
        _photoArchiveOpen.value = false
    }

    fun refreshPhotoArchive() {
        viewModelScope.launch {
            _photoArchiveLoading.value = true
            _photoArchiveError.value = null
            try {
                when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                    is DriveAuthOutcome.Authorized -> {
                        photoArchiveAccessToken = auth.accessToken
                        fetchPhotoArchiveWithToken(auth.accessToken)
                    }
                    is DriveAuthOutcome.NeedsConsent -> {
                        _pendingDriveAction.value = PendingDriveAction.OpenPhotoArchive
                        _pendingDriveConsent.value = auth.intentSender
                    }
                    is DriveAuthOutcome.Failed -> {
                        _photoArchiveError.value = auth.message
                    }
                }
            } finally {
                _photoArchiveLoading.value = false
            }
        }
    }

    private suspend fun fetchPhotoArchiveWithToken(accessToken: String) {
        photoArchiveAccessToken = accessToken
        val res = withContext(Dispatchers.IO) {
            StudentPhotoDriveSyncManager.fetchDrivePhotoArchiveIndex(accessToken)
        }
        res.onSuccess { index ->
            _photoArchiveIndex.value = index
            if (index == null) {
                _photoArchiveError.value = null
            }
        }.onFailure { err ->
            _photoArchiveError.value = err.localizedMessage ?: "Drive ছবির আর্কাইভ লোড করা যায়নি"
        }
    }

    suspend fun loadPhotoArchiveThumbnail(item: PhotoArchiveItem): Bitmap? = withContext(Dispatchers.IO) {
        val localMatch = StudentPhotoStore.computeLocalPhotoHash(appContext, item.studentId)
        val cachedBytes = when {
            localMatch == item.sha256 -> StudentPhotoStore.readPhotoBytes(appContext, item.studentId)
            else -> StudentPhotoStore.readArchiveCachedBytes(appContext, item.sha256)
        }
        if (cachedBytes != null) {
            return@withContext runCatching {
                BitmapFactory.decodeByteArray(cachedBytes, 0, cachedBytes.size)
            }.getOrNull()
        }
        val token = photoArchiveAccessToken ?: when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
            is DriveAuthOutcome.Authorized -> auth.accessToken.also { photoArchiveAccessToken = it }
            else -> null
        } ?: return@withContext null

        val bytes = StudentPhotoDriveSyncManager.loadArchiveThumbnailBytes(
            ctx = appContext,
            accessToken = token,
            item = item
        ).getOrNull() ?: return@withContext null

        runCatching {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    suspend fun loadPhotoArchiveBytes(item: PhotoArchiveItem): ByteArray? = withContext(Dispatchers.IO) {
        val localMatch = StudentPhotoStore.computeLocalPhotoHash(appContext, item.studentId)
        val cachedBytes = when {
            localMatch == item.sha256 -> StudentPhotoStore.readPhotoBytes(appContext, item.studentId)
            else -> StudentPhotoStore.readArchiveCachedBytes(appContext, item.sha256)
        }
        if (cachedBytes != null) return@withContext cachedBytes
        val token = photoArchiveAccessToken ?: when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
            is DriveAuthOutcome.Authorized -> auth.accessToken.also { photoArchiveAccessToken = it }
            else -> null
        } ?: return@withContext null

        StudentPhotoDriveSyncManager.loadArchiveThumbnailBytes(
            ctx = appContext,
            accessToken = token,
            item = item
        ).getOrNull()
    }

    fun deletePhotoFromDrive(item: PhotoArchiveItem) {
        viewModelScope.launch {
            _photoArchiveLoading.value = true
            _photoArchiveError.value = null
            try {
                val token = photoArchiveAccessToken ?: when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                    is DriveAuthOutcome.Authorized -> auth.accessToken.also { photoArchiveAccessToken = it }
                    is DriveAuthOutcome.NeedsConsent -> {
                        _pendingDriveAction.value = PendingDriveAction.OpenPhotoArchive
                        _pendingDriveConsent.value = auth.intentSender
                        return@launch
                    }
                    is DriveAuthOutcome.Failed -> {
                        showMessage(auth.message)
                        return@launch
                    }
                }
                val res = withContext(Dispatchers.IO) {
                    StudentPhotoDriveSyncManager.deletePhotoFromDrive(
                        ctx = appContext,
                        userId = currentUserId,
                        accessToken = token,
                        item = item
                    )
                }
                res.onSuccess { updatedIndex ->
                    if (updatedIndex != null) {
                        _photoArchiveIndex.value = updatedIndex
                    }
                    showMessage("${item.displayName}-এর ছবি Drive থেকে স্থায়ীভাবে মুছে ফেলা হয়েছে")
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Drive থেকে ছবি মোছা যায়নি"
                    _photoArchiveError.value = msg
                    showMessage(msg)
                }
            } finally {
                _photoArchiveLoading.value = false
            }
        }
    }

    fun saveArchivedPhotoToDevice(item: PhotoArchiveItem, applyToActiveStudent: Boolean) {
        viewModelScope.launch {
            val token = photoArchiveAccessToken ?: when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                is DriveAuthOutcome.Authorized -> auth.accessToken.also { photoArchiveAccessToken = it }
                is DriveAuthOutcome.NeedsConsent -> {
                    _pendingDriveAction.value = PendingDriveAction.OpenPhotoArchive
                    _pendingDriveConsent.value = auth.intentSender
                    return@launch
                }
                is DriveAuthOutcome.Failed -> {
                    showMessage(auth.message)
                    return@launch
                }
            }
            val bytes = withContext(Dispatchers.IO) {
                StudentPhotoDriveSyncManager.loadArchiveThumbnailBytes(appContext, token, item).getOrNull()
            }
            if (bytes == null) {
                showMessage("Drive থেকে ছবিটি ডাউনলোড করা যায়নি")
                return@launch
            }

            if (applyToActiveStudent) {
                val ok = withContext(Dispatchers.IO) {
                    StudentPhotoStore.writePhotoBytes(appContext, item.studentId, bytes)
                }
                if (ok) {
                    showMessage("${item.displayName}-এর ছবি লোকাল প্রোফাইলে প্রয়োগ করা হয়েছে")
                } else {
                    showMessage("ছবি প্রয়োগ করা যায়নি")
                }
                return@launch
            }

            val savedName = withContext(Dispatchers.IO) {
                val safeName = item.asset.fileName.ifBlank {
                    StudentPhotoDriveSyncManager.buildPhotoFileName(item.roll, item.displayName, item.studentId)
                }
                runCatching {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val resolver = appContext.contentResolver
                        val relPath = "${Environment.DIRECTORY_DOWNLOADS}/ResultMaker/Photos"
                        val values = ContentValues().apply {
                            put(MediaStore.MediaColumns.DISPLAY_NAME, safeName)
                            put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                            put(MediaStore.MediaColumns.RELATIVE_PATH, relPath)
                            put(MediaStore.MediaColumns.IS_PENDING, 1)
                        }
                        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                        if (uri != null) {
                            resolver.openOutputStream(uri)?.use { it.write(bytes) }
                            values.clear()
                            values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                            resolver.update(uri, values, null, null)
                        }
                    } else {
                        val dir = java.io.File(appContext.filesDir, "downloaded_photos").apply {
                            if (!exists()) mkdirs()
                        }
                        java.io.File(dir, safeName).writeBytes(bytes)
                    }
                    safeName
                }.getOrNull()
            }
            if (savedName != null) {
                showMessage("ডাউনলোড হয়েছে: Download/ResultMaker/Photos/$savedName")
            } else {
                showMessage("ছবিটি ডিভাইসে সেভ করা যায়নি")
            }
        }
    }

    fun clearPendingDriveConsent() {
        _pendingDriveConsent.value = null
        _pendingDriveAction.value = null
        _driveFilesLoading.value = false
        _startupDriveRestorePrompt.update { it?.copy(busy = false) }
    }

    fun handleDriveConsentIntentResult(resultCode: Int, data: Intent?) {
        _pendingDriveConsent.value = null
        val pendingAction = _pendingDriveAction.value ?: PendingDriveAction.UploadOnly
        _pendingDriveAction.value = null

        if (resultCode != android.app.Activity.RESULT_OK) {
            _driveFilesLoading.value = false
            _startupDriveRestorePrompt.update { it?.copy(busy = false) }
            showMessage("Google Drive অনুমতি বাতিল করা হয়েছে")
            return
        }

        viewModelScope.launch {
            if (pendingAction is PendingDriveAction.ListFiles ||
                pendingAction is PendingDriveAction.RestoreFile ||
                pendingAction is PendingDriveAction.RestoreAllFromDrive
            ) {
                _driveFilesLoading.value = true
            }
            try {
                when (val outcome = GoogleDriveBackupClient.handleConsentResult(appContext, data)) {
                    is DriveAuthOutcome.Authorized -> {
                        when (pendingAction) {
                            is PendingDriveAction.CheckStartupRestore -> {
                                discoverDriveForStartupPromptWithToken(outcome.accessToken)
                            }
                            is PendingDriveAction.RestoreAllFromDrive -> {
                                executeRestoreAllFromDriveWithToken(outcome.accessToken)
                            }
                            is PendingDriveAction.ModularSyncNow -> {
                                val school = activeSchool.value ?: return@launch
                                val st = settings.value
                                val multiSnap = multiYearState.value
                                autoBackupManager.syncModularWithToken(
                                    accessToken = outcome.accessToken,
                                    schoolCode = school.joinCode,
                                    students = students.value,
                                    settings = st,
                                    reportPrefs = Repo.loadReportBackupPrefs(appContext),
                                    sheetTemplates = sheetTemplateCache.getAll(),
                                    enableOnSuccess = true,
                                    forceAll = true,
                                    currentAcademicYear = multiSnap.currentAcademicYear.ifBlank { st.year },
                                    academicSessions = multiSnap.sessions
                                )
                                    .onSuccess { res ->
                                        showMessage("Google Drive মডুলার সিঙ্ক সম্পন্ন (${bn(res.uploadedFiles.size.toString())}টি আপলোড)")
                                    }
                                    .onFailure { err ->
                                        showMessage(err.localizedMessage ?: "মডুলার সিঙ্ক ব্যর্থ")
                                    }
                            }
                            is PendingDriveAction.PhotoSyncNow -> {
                                val school = activeSchool.value ?: return@launch
                                autoBackupManager.syncPhotosWithToken(
                                    accessToken = outcome.accessToken,
                                    schoolCode = school.joinCode,
                                    students = students.value,
                                    settings = settings.value,
                                    forceFullScan = true,
                                    enableOnSuccess = true
                                )
                                    .onSuccess { res -> showMessage(res.summaryBn) }
                                    .onFailure { err -> showMessage(err.localizedMessage ?: "ছবি Drive সিঙ্ক ব্যর্থ") }
                            }
                            is PendingDriveAction.PhotoImportFromDrive -> {
                                autoBackupManager.importPhotosWithToken(
                                    accessToken = outcome.accessToken,
                                    students = students.value,
                                    settings = settings.value,
                                    forceOverwrite = false,
                                    silent = false
                                )
                                    .onSuccess { res ->
                                        val msg = autoBackupManager.status.value.lastPhotoSyncSummary
                                        showMessage(msg.ifBlank { "${bn(res.downloadedCount.toString())}টি ছবি ইমপোর্ট হয়েছে" })
                                    }
                                    .onFailure { err -> showMessage(err.localizedMessage ?: "Drive থেকে ছবি আনা যায়নি") }
                            }
                            is PendingDriveAction.OpenPhotoArchive -> {
                                _photoArchiveLoading.value = true
                                try {
                                    fetchPhotoArchiveWithToken(outcome.accessToken)
                                } finally {
                                    _photoArchiveLoading.value = false
                                }
                            }
                            is PendingDriveAction.ListFiles -> {
                                GoogleDriveBackupClient.listBackupFiles(outcome.accessToken)
                                    .onSuccess { files -> _driveFiles.value = files }
                                    .onFailure { err -> showMessage(err.localizedMessage ?: "Drive তালিকা লোড হয়নি") }
                            }
                            is PendingDriveAction.RestoreFile -> {
                                GoogleDriveBackupClient.downloadBackupJson(outcome.accessToken, pendingAction.fileId)
                                    .onSuccess { json -> restoreBackupJson(json) }
                                    .onFailure { err -> showMessage(err.localizedMessage ?: "Drive ফাইল ডাউনলোড হয়নি") }
                            }
                            is PendingDriveAction.SyncRawImportBackup -> {
                                val school = activeSchool.value ?: return@launch
                                performRawImportDriveSyncWithToken(school, outcome.accessToken, interactive = true)
                            }
                            is PendingDriveAction.EnableAutoAndUpload,
                            is PendingDriveAction.UploadOnly -> {
                                val school = activeSchool.value ?: return@launch
                                val enableAuto = pendingAction is PendingDriveAction.EnableAutoAndUpload
                                val json = buildFullBackupJson()
                                autoBackupManager.uploadWithToken(
                                    accessToken = outcome.accessToken,
                                    schoolCode = school.joinCode,
                                    jsonContent = json,
                                    enableAutoOnSuccess = enableAuto
                                )
                                    .onSuccess { uploaded ->
                                        val msg = if (enableAuto) {
                                            "Google Drive অটো ব্যাকআপ চালু ও সম্পন্ন হয়েছে: ${uploaded.name}"
                                        } else {
                                            "Google Drive-এ ব্যাকআপ হয়েছে: ${uploaded.name}"
                                        }
                                        showMessage(msg)
                                    }
                                    .onFailure { err ->
                                        showMessage(err.localizedMessage ?: "Google Drive আপলোড ব্যর্থ")
                                    }
                            }
                        }
                    }
                    is DriveAuthOutcome.Failed -> {
                        _startupDriveRestorePrompt.update { it?.copy(busy = false, error = outcome.message) }
                        showMessage(outcome.message)
                    }
                    is DriveAuthOutcome.NeedsConsent -> {
                        _startupDriveRestorePrompt.update { it?.copy(busy = false) }
                        showMessage("Google Drive অনুমতি সম্পন্ন হয়নি")
                    }
                }
            } finally {
                _driveFilesLoading.value = false
            }
        }
    }

    fun restoreLocalSnapshot(path: String) {
        viewModelScope.launch {
            autoBackupManager.readLocalSnapshot(path)
                .onSuccess { json -> restoreBackupJson(json) }
                .onFailure { e -> showMessage("লোকাল ব্যাকআপ পড়া যায়নি: ${e.localizedMessage ?: "ত্রুটি"}") }
        }
    }

    fun loadDriveBackupList() {
        viewModelScope.launch {
            _driveFilesLoading.value = true
            try {
                when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                    is DriveAuthOutcome.Authorized -> {
                        GoogleDriveBackupClient.listBackupFiles(auth.accessToken)
                            .onSuccess { files -> _driveFiles.value = files }
                            .onFailure { err -> showMessage(err.localizedMessage ?: "Drive তালিকা লোড হয়নি") }
                    }
                    is DriveAuthOutcome.NeedsConsent -> {
                        _pendingDriveAction.value = PendingDriveAction.ListFiles
                        _pendingDriveConsent.value = auth.intentSender
                    }
                    is DriveAuthOutcome.Failed -> {
                        showMessage(auth.message)
                    }
                }
            } finally {
                _driveFilesLoading.value = false
            }
        }
    }

    fun restoreFromDriveFile(fileId: String) {
        viewModelScope.launch {
            _driveFilesLoading.value = true
            try {
                when (val auth = GoogleDriveBackupClient.authorizeDrive(appContext)) {
                    is DriveAuthOutcome.Authorized -> {
                        GoogleDriveBackupClient.downloadBackupJson(auth.accessToken, fileId)
                            .onSuccess { json -> restoreBackupJson(json) }
                            .onFailure { err -> showMessage(err.localizedMessage ?: "Drive ফাইল ডাউনলোড হয়নি") }
                    }
                    is DriveAuthOutcome.NeedsConsent -> {
                        _pendingDriveAction.value = PendingDriveAction.RestoreFile(fileId)
                        _pendingDriveConsent.value = auth.intentSender
                    }
                    is DriveAuthOutcome.Failed -> showMessage(auth.message)
                }
            } finally {
                _driveFilesLoading.value = false
            }
        }
    }

    // ---------- AI Assistant & Drafting ----------

    fun setAiAssistantTab(tab: Int) {
        _aiState.update { it.copy(activeTab = tab.coerceIn(0, 1)) }
    }

    fun setScannerNumeralStyle(style: BlankNumeralStyle) {
        aiScannerPrefs.edit().putString("scanner_numeral_style", style.name).apply()
        _aiState.update { it.copy(numeralStyle = style) }
    }

    fun setOnlyImportNewCells(enabled: Boolean) {
        _aiState.update { it.copy(onlyImportNewCells = enabled) }
    }

    fun openAiScanner() {
        _editingStudent.value = null
        _aiState.update { it.copy(activeTab = 1) }
        _currentSection.value = NavSection.ASSISTANT
    }

    fun setAiModelMode(mode: AiModelMode) {
        _aiState.update { it.copy(modelMode = mode) }
    }

    fun setAiContextStudent(studentId: String?) {
        _aiState.update { it.copy(contextStudentId = studentId) }
    }

    fun clearAiChat() {
        _aiState.update {
            it.copy(
                chatMessages = listOf(
                    AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = "নতুন কথোপকথন শুরু হয়েছে। ফলাফল, হাজিরা, শিশু জরিপ, হিসাব খাতা বা যেকোনো চার্ট/ছক নিয়ে প্রশ্ন করুন।",
                        modelLabel = "Smart Gemini AI",
                        isPlaceholder = false
                    )
                ),
                chatStageText = null,
                chatError = null
            )
        }
    }

    private fun buildStudentAiContext(s: Student): String {
        val rules = settings.value.resultRules
        val peers = students.value.filter { it.cls == s.cls }
        val activeTerms = ResultRulesEngine.activeTermsForClass(peers, rules, settings.value)
        val eval = ResultRulesEngine.evaluateStudent(s, rules, activeTerms, settings = settings.value)
        return buildString {
            append("নাম: ${s.name}, শ্রেণি: ${classNameBn(s.cls, settings.value)}, রোল: ${s.roll}, ধর্ম: ${s.religion}")
            if (s.isSpecialNeeds) append(", বিশেষ চাহিদাসম্পন্ন (৩৩%)")
            if (s.guardian.isNotBlank()) append(", অভিভাবক: ${s.guardian}")
            if (eval.hasAnyData) {
                append(", গড়: ${fmtEn(eval.pct)}% (${eval.grade} - ${gradeLabelBn(eval.grade)})")
                append(", অবস্থা: ${if (eval.isPromoted) "উত্তীর্ণ" else "অনুত্তীর্ণ"}")
            }
        }
    }

    fun sendChatMessage(promptText: String) {
        val clean = promptText.trim()
        if (clean.isEmpty() || _aiState.value.chatLoading) return
        val userMsg = AiChatMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        val focusedStudentId = _aiState.value.contextStudentId
        val prevHistory = _aiState.value.chatMessages
        val mode = _aiState.value.modelMode
        val currentSettings = settings.value
        val currentStudents = students.value
        val currentLeavers = selectedYearLeavers.value
        val allLeavers = allLeaversAcrossYears.value
        val sessions = multiYearState.value.sessions
        val perms = activePermissions.value
        val selectedYear = selectedAcademicYear.value

        _aiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg,
                chatLoading = true,
                chatStageText = "প্রশ্ন বিশ্লেষণ হচ্ছে...",
                chatError = null
            )
        }

        viewModelScope.launch {
            var packet: com.kgps.result.ai.AiContextPacket? = null
            try {
                val plan = com.kgps.result.ai.SmartAiQueryRouter.route(
                    query = clean,
                    settings = currentSettings,
                    selectedStudentId = focusedStudentId
                )
                _aiState.update {
                    it.copy(chatStageText = "তথ্য বাছাই হচ্ছে: ${plan.routerReasonBn}")
                }
                val built = withContext(Dispatchers.IO) {
                    com.kgps.result.ai.SmartAiDataBuilder.buildPacket(
                        ctx = appContext,
                        ownerId = currentUserId,
                        plan = plan,
                        students = currentStudents,
                        settings = currentSettings,
                        selectedYearLeavers = currentLeavers,
                        allLeaversAcrossYears = allLeavers,
                        academicSessions = sessions,
                        permissions = perms,
                        focusedStudentId = focusedStudentId,
                        selectedAcademicYear = selectedYear
                    )
                }
                packet = built

                val isConfigured = GeminiApiConfig.isConfigured(appContext)
                if (!isConfigured && built.offlineFallback.hasRichVisuals) {
                    val botMsg = AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = built.offlineFallback.summaryText,
                        modelLabel = "লোকাল বিশ্লেষণ · অফলাইন",
                        isPlaceholder = true,
                        structured = built.offlineFallback
                    )
                    _aiState.update {
                        it.copy(
                            chatMessages = it.chatMessages + botMsg,
                            chatLoading = false,
                            chatStageText = null
                        )
                    }
                    return@launch
                }

                _aiState.update {
                    it.copy(chatStageText = "AI উত্তর, ছক ও চার্ট তৈরি হচ্ছে...")
                }
                val reply = aiRepository.chatSmart(prevHistory, clean, mode, built)
                val botMsg = AiChatMessage(
                    id = UUID.randomUUID().toString(),
                    isUser = false,
                    text = reply.text,
                    modelLabel = reply.modelLabel,
                    isPlaceholder = reply.isPlaceholder,
                    structured = reply.structured
                )
                _aiState.update {
                    it.copy(
                        chatMessages = it.chatMessages + botMsg,
                        chatLoading = false,
                        chatStageText = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val fallback = packet?.offlineFallback
                if (fallback != null && fallback.hasRichVisuals) {
                    val botMsg = AiChatMessage(
                        id = UUID.randomUUID().toString(),
                        isUser = false,
                        text = fallback.summaryText,
                        modelLabel = "লোকাল বিশ্লেষণ · বিকল্প",
                        isPlaceholder = true,
                        structured = fallback
                    )
                    _aiState.update {
                        it.copy(
                            chatMessages = it.chatMessages + botMsg,
                            chatLoading = false,
                            chatStageText = null,
                            chatError = "Gemini API সংযোগে সমস্যা (${e.message?.take(70) ?: "ত্রুটি"}) — নিচে সঠিক লোকাল বিশ্লেষণ দেখানো হলো।"
                        )
                    }
                } else {
                    _aiState.update {
                        it.copy(
                            chatLoading = false,
                            chatStageText = null,
                            chatError = e.message ?: "AI উত্তর তৈরি করা যায়নি"
                        )
                    }
                }
            }
        }
    }

    fun loadMarksheetImage(uri: Uri) {
        loadMarksheetImages(listOf(uri))
    }

    fun loadMarksheetImages(
        uris: List<Uri>,
        fromDocumentScanner: Boolean = false
    ) {
        if (uris.isEmpty()) return
        loadImageJob?.cancel()
        val existingCount = _aiState.value.queuedPages.size
        val remainingSlots = (MultiPageScanQueue.MAX_QUEUED_PAGES - existingCount).coerceAtLeast(0)
        if (remainingSlots <= 0) {
            showMessage("সর্বোচ্চ ${bn(MultiPageScanQueue.MAX_QUEUED_PAGES.toString())}টি পাতা একসাথে কিউ করা যায়")
            return
        }
        val toAddUris = uris.take(remainingSlots)
        if (uris.size > remainingSlots) {
            showMessage("সর্বোচ্চ ${bn(MultiPageScanQueue.MAX_QUEUED_PAGES.toString())}টি সীমার কারণে প্রথম ${bn(remainingSlots.toString())}টি পাতা নেওয়া হয়েছে")
        }

        _aiState.update {
            it.copy(
                activeTab = 1,
                loadingImage = true,
                loadingStepBn = "ধাপ ১/৪: ছবি লোড ও ব্যাকআপ রাখা হচ্ছে...",
                analysisError = null
            )
        }
        loadImageJob = viewModelScope.launch {
            try {
                val filterMode = if (fromDocumentScanner) VisionFilterMode.ORIGINAL else _aiState.value.filterMode
                val schoolId = activeSchool.value?.id?.trim().orEmpty()
                val addedPages = mutableListOf<QueuedScanPage>()
                var firstMasterForFocus: Bitmap? = null
                var firstOriginalForFocus: Bitmap? = null
                val totalToAdd = toAddUris.size

                for ((idx, uri) in toAddUris.withIndex()) {
                    val pagePrefix = if (totalToAdd > 1) {
                        "পাতা ${bn((idx + 1).toString())}/${bn(totalToAdd.toString())} · "
                    } else ""
                    _aiState.update {
                        it.copy(loadingStepBn = "${pagePrefix}ধাপ ১/৪: ছবি লোড ও মূল ব্যাকআপ রাখা হচ্ছে...")
                    }
                    val rawBmp = withContext(Dispatchers.IO) {
                        VisionImageOptimizer.decodeUriBitmap(
                            appContext,
                            uri,
                            if (fromDocumentScanner) 2200 else 2600
                        )
                    } ?: continue

                    val origPath = withContext(Dispatchers.IO) {
                        MultiPageScanQueue.saveMasterBitmapToCache(appContext, rawBmp, "orig")
                    }
                    if (origPath == null) {
                        rawBmp.recycle()
                        continue
                    }

                    val masterBmp: Bitmap
                    val didAutoTransform: Boolean
                    val appliedSkewDeg: Float
                    val markAutoCleaned: Boolean
                    if (fromDocumentScanner) {
                        _aiState.update {
                            it.copy(loadingStepBn = "${pagePrefix}ধাপ ২/৪: ML Kit অটো-ক্রপ যাচাই হচ্ছে...")
                        }
                        masterBmp = rawBmp
                        didAutoTransform = false
                        appliedSkewDeg = 0f
                        markAutoCleaned = true
                    } else {
                        _aiState.update {
                            it.copy(loadingStepBn = "${pagePrefix}ধাপ ২/৪: অটো-ক্রপ ও সোজা (Deskew) করা হচ্ছে...")
                        }
                        val autoPrepared = withContext(Dispatchers.Default) {
                            VisionImageOptimizer.autoStraightenAndCrop(rawBmp)
                        }
                        masterBmp = autoPrepared.bitmap
                        didAutoTransform = autoPrepared.anyAutoTransformApplied && masterBmp !== rawBmp
                        appliedSkewDeg = autoPrepared.straightenDegreesApplied
                        markAutoCleaned = didAutoTransform
                    }

                    _aiState.update {
                        it.copy(loadingStepBn = "${pagePrefix}ধাপ ৩/৪: ছায়া ও লেখা পরিষ্কার হচ্ছে...")
                    }
                    val masterPath = if (didAutoTransform) {
                        withContext(Dispatchers.IO) {
                            MultiPageScanQueue.saveMasterBitmapToCache(appContext, masterBmp, "auto")
                        } ?: origPath
                    } else {
                        origPath
                    }

                    val thumb = withContext(Dispatchers.Default) {
                        MultiPageScanQueue.buildThumbnail(masterBmp, filterMode)
                    }

                    _aiState.update {
                        it.copy(loadingStepBn = "${pagePrefix}ধাপ ৪/৪: অফলাইন/স্মার্ট QR কোড স্ক্যান হচ্ছে...")
                    }
                    val detection = withContext(Dispatchers.Default) {
                        runCatching { SheetQrScanner.decodeAllFromBitmap(masterBmp) }
                            .getOrElse { SheetScanDetection() }
                    }

                    val offlineMeta = detection.offlineQrMeta
                    val tid = detection.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
                    val cachedMeta = if (offlineMeta == null && tid != null) {
                        withContext(Dispatchers.IO) { sheetTemplateCache.get(tid) }
                    } else null
                    val initialMeta = offlineMeta ?: cachedMeta ?: detection.bestLocalMeta
                    val initialSrc = when {
                        offlineMeta != null -> detection.sourceLabelBn.ifBlank { "ডান পাশের অফলাইন QR" }
                        cachedMeta != null -> "${detection.sourceLabelBn.ifBlank { "বাম/নিচের QR" }} · অফলাইন ক্যাশ"
                        detection.bestLocalMeta != null -> detection.sourceLabelBn
                        else -> null
                    }

                    val pageId = UUID.randomUUID().toString()
                    val imageHash = withContext(Dispatchers.IO) {
                        ConfirmedImageStore.computeUriHash(appContext, uri)
                            ?: ConfirmedImageStore.computeFileHash(origPath)
                    }
                    val confirmedRec = ConfirmedImageStore.getRecord(appContext, imageHash)
                    val page = QueuedScanPage(
                        id = pageId,
                        sourceCachePath = masterPath,
                        originalCachePath = origPath,
                        hasEditBackup = didAutoTransform,
                        autoCleaned = markAutoCleaned,
                        appliedSkewDeg = appliedSkewDeg,
                        thumbnail = thumb,
                        detection = detection,
                        resolvedQrMeta = initialMeta,
                        resolvedSource = initialSrc,
                        status = QueuedPageStatus.PENDING,
                        imageHash = imageHash,
                        isConfirmedAdded = confirmedRec != null,
                        confirmedNote = confirmedRec?.labelBn
                    )
                    addedPages.add(page)
                    if (firstMasterForFocus == null) {
                        firstMasterForFocus = masterBmp
                        firstOriginalForFocus = rawBmp
                    } else {
                        if (masterBmp !== rawBmp && !masterBmp.isRecycled) masterBmp.recycle()
                        if (!rawBmp.isRecycled) rawBmp.recycle()
                    }

                    if (offlineMeta == null && tid != null && cachedMeta == null && schoolId.isNotEmpty()) {
                        viewModelScope.launch {
                            val cloudMeta = withContext(Dispatchers.IO) {
                                cloudRepo.fetchSheetTemplate(schoolId, tid).getOrNull()?.also { fetched ->
                                    sheetTemplateCache.put(fetched)
                                }
                            }
                            if (cloudMeta != null) {
                                val resolvedPage = cloudMeta.copy(
                                    pageIndex = detection.offlineQrMeta?.pageIndex ?: cloudMeta.pageIndex,
                                    totalPages = detection.offlineQrMeta?.totalPages ?: cloudMeta.totalPages
                                )
                                _aiState.update { cur ->
                                    val updatedQueue = cur.queuedPages.map { p ->
                                        if (p.id == pageId) {
                                            p.copy(
                                                resolvedQrMeta = resolvedPage,
                                                resolvedSource = "Firestore ক্লাউড"
                                            )
                                        } else p
                                    }
                                    val isCurFocus = cur.activePageId == pageId
                                    cur.copy(
                                        queuedPages = updatedQueue,
                                        detectedSheetQr = if (isCurFocus) resolvedPage else cur.detectedSheetQr,
                                        sheetDetectionSource = if (isCurFocus) "Firestore ক্লাউড টেমপ্লেট" else cur.sheetDetectionSource,
                                        resolvedTemplateMeta = if (isCurFocus) resolvedPage else cur.resolvedTemplateMeta,
                                        resolvedTemplateSource = if (isCurFocus) "Firestore ক্লাউড" else cur.resolvedTemplateSource,
                                        resolvingSheetTemplate = if (isCurFocus) false else cur.resolvingSheetTemplate
                                    )
                                }
                            }
                        }
                    }
                }

                if (addedPages.isEmpty() || firstMasterForFocus == null) {
                    _aiState.update {
                        it.copy(
                            loadingImage = false,
                            loadingStepBn = null,
                            analysisError = "গ্যালারি/ক্যামেরা থেকে ছবিটি পড়া যায়নি — অনুগ্রহ করে অন্য ছবি দিন অথবা স্ক্রিনশট/ক্রপ করে চেষ্টা করুন।"
                        )
                    }
                    showMessage("ছবি পড়া যায়নি")
                    return@launch
                }

                val targetFocusPage = addedPages.first()
                val rawOrigin = firstOriginalForFocus ?: firstMasterForFocus
                activeMasterBitmap = firstMasterForFocus
                originalMarksheetBitmap = rawOrigin
                val (displayBmp, masterPreview, origCropPrev, stats) = withContext(Dispatchers.Default) {
                    val disp = VisionImageOptimizer.buildFilteredBitmap(firstMasterForFocus, filterMode, 2048)
                    val rawPrev = if (filterMode == VisionFilterMode.ORIGINAL) disp else VisionImageOptimizer.scaleDownIfNeeded(firstMasterForFocus, 2048)
                    val origPrev = VisionImageOptimizer.scaleDownIfNeeded(rawOrigin, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(firstMasterForFocus, filterMode)
                    Tuple4Compat(disp, rawPrev, origPrev, st)
                }

                _aiState.update { cur ->
                    val newQueue = cur.queuedPages + addedPages
                    cur.copy(
                        activeTab = 1,
                        loadingImage = false,
                        loadingStepBn = null,
                        queuedPages = newQueue,
                        activePageId = targetFocusPage.id,
                        pendingGalleryCropPageIds = emptyList(),
                        selectedImageBitmap = displayBmp,
                        cropSourceBitmap = masterPreview,
                        originalCropBitmap = origCropPrev,
                        preparedImageStats = stats,
                        hasOriginalImageBackup = targetFocusPage.hasEditBackup,
                        autoCleanedActive = targetFocusPage.autoCleaned,
                        detectedSheetQr = targetFocusPage.resolvedQrMeta,
                        sheetDetectionSource = targetFocusPage.resolvedSource,
                        sheetDetection = targetFocusPage.detection,
                        resolvedTemplateMeta = targetFocusPage.resolvedQrMeta,
                        resolvedTemplateSource = targetFocusPage.resolvedSource,
                        resolvingSheetTemplate = false,
                        analysisError = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _aiState.update {
                    it.copy(
                        loadingImage = false,
                        loadingStepBn = null,
                        analysisError = "গ্যালারি/ক্যামেরা থেকে ছবি লোড করতে সমস্যা হয়েছে — আবার চেষ্টা করুন।"
                    )
                }
                showMessage("ছবি লোড করা যায়নি")
            }
        }
    }

    fun focusQueuedPage(pageId: String) {
        val page = _aiState.value.queuedPages.find { it.id == pageId } ?: return
        if (_aiState.value.activePageId == pageId && _aiState.value.selectedImageBitmap?.isRecycled == false) return
        val filterMode = _aiState.value.filterMode
        viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    MultiPageScanQueue.decodeCachedBitmap(page.sourceCachePath)
                }?.takeIf { !it.isRecycled } ?: return@launch
                activeMasterBitmap = loaded
                val needsOrigBitmap = page.hasEditBackup || page.id in _aiState.value.pendingGalleryCropPageIds
                val origBmp = if (needsOrigBitmap && page.originalCachePath.isNotBlank()) {
                    withContext(Dispatchers.IO) {
                        MultiPageScanQueue.decodeCachedBitmap(page.originalCachePath)
                    }?.takeIf { !it.isRecycled } ?: loaded
                } else loaded
                originalMarksheetBitmap = origBmp
                val (displayBmp, masterPreview, origCropPrev, stats) = withContext(Dispatchers.Default) {
                    val disp = VisionImageOptimizer.buildFilteredBitmap(loaded, filterMode, 2048)
                    val rawPrev = if (filterMode == VisionFilterMode.ORIGINAL) disp else VisionImageOptimizer.scaleDownIfNeeded(loaded, 2048)
                    val origPrev = if (origBmp === loaded) rawPrev else VisionImageOptimizer.scaleDownIfNeeded(origBmp, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(loaded, filterMode)
                    Tuple4Compat(disp, rawPrev, origPrev, st)
                }
                _aiState.update { cur ->
                    if (cur.queuedPages.none { it.id == pageId }) cur
                    else cur.copy(
                        activePageId = pageId,
                        selectedImageBitmap = displayBmp,
                        cropSourceBitmap = masterPreview,
                        originalCropBitmap = origCropPrev,
                        preparedImageStats = stats,
                        hasOriginalImageBackup = page.hasEditBackup,
                        autoCleanedActive = page.autoCleaned,
                        detectedSheetQr = page.resolvedQrMeta,
                        sheetDetectionSource = page.resolvedSource,
                        sheetDetection = page.detection,
                        resolvedTemplateMeta = page.resolvedQrMeta,
                        resolvedTemplateSource = page.resolvedSource,
                        resolvingSheetTemplate = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                showMessage("পাতার ছবি প্রিভিউ লোড করা যায়নি")
            }
        }
    }

    fun removeQueuedPage(pageId: String) {
        if (_aiState.value.multiScanProgress.isRunning) return
        val currentQueue = _aiState.value.queuedPages
        val idx = currentQueue.indexOfFirst { it.id == pageId }
        if (idx < 0) return
        val remaining = currentQueue.filterNot { it.id == pageId }
        if (remaining.isEmpty()) {
            clearMarksheetImage()
            return
        }
        val keepPaths = remaining.flatMap { listOf(it.sourceCachePath, it.originalCachePath) }.toSet()
        viewModelScope.launch(Dispatchers.IO) {
            MultiPageScanQueue.cleanupQueueFiles(appContext, keepPaths)
        }
        val (groups, nextGroupKey, activeSheet) = rebuildScannedGroups(
            pages = remaining,
            existingGroups = _aiState.value.scannedGroups,
            preferredGroupKey = _aiState.value.activeGroupKey
        )
        val mergedSingle = if (activeSheet == null && remaining.size == 1) remaining.first().extractedSingle else null
        val wasActive = _aiState.value.activePageId == pageId
        val nextFocus = if (wasActive) remaining[idx.coerceAtMost(remaining.lastIndex)] else remaining.find { it.id == _aiState.value.activePageId }
        _aiState.update {
            it.copy(
                queuedPages = remaining,
                pendingGalleryCropPageIds = it.pendingGalleryCropPageIds.filterNot { id -> id == pageId },
                scannedGroups = groups,
                activeGroupKey = nextGroupKey,
                classSheetResult = activeSheet,
                analysisResult = mergedSingle
            )
        }
        if (wasActive && nextFocus != null) {
            focusQueuedPage(nextFocus.id)
        }
    }

    fun setDocumentEnhanceMode(enabled: Boolean) {
        setVisionFilterMode(VisionFilterMode.fromBoolean(enabled))
    }

    fun setVisionFilterMode(mode: VisionFilterMode) {
        val enhanced = mode.isEnhanced
        _aiState.update { it.copy(documentEnhance = enhanced, filterMode = mode) }
        val master = activeMasterBitmap?.takeIf { !it.isRecycled }
            ?: _aiState.value.selectedImageBitmap?.takeIf { !it.isRecycled }
            ?: return
        viewModelScope.launch {
            try {
                val (displayBmp, masterPreview, stats) = withContext(Dispatchers.Default) {
                    val disp = VisionImageOptimizer.buildFilteredBitmap(master, mode, 2048)
                    val rawPrev = if (mode == VisionFilterMode.ORIGINAL) disp else VisionImageOptimizer.scaleDownIfNeeded(master, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(master, mode)
                    Triple(disp, rawPrev, st)
                }
                _aiState.update { cur ->
                    if (cur.filterMode == mode) {
                        cur.copy(
                            selectedImageBitmap = displayBmp,
                            cropSourceBitmap = masterPreview,
                            preparedImageStats = stats
                        )
                    } else cur
                }
                val curQueue = _aiState.value.queuedPages
                if (curQueue.isNotEmpty()) {
                    val updatedThumbs = withContext(Dispatchers.IO) {
                        curQueue.associate { p ->
                            val b = MultiPageScanQueue.decodeCachedBitmap(p.sourceCachePath)
                            val t = b?.let { MultiPageScanQueue.buildThumbnail(it, mode) }
                            if (b != null && b !== t && !b.isRecycled) b.recycle()
                            p.id to t
                        }
                    }
                    _aiState.update { cur ->
                        if (cur.filterMode != mode) cur
                        else cur.copy(
                            queuedPages = cur.queuedPages.map { p ->
                                val nt = updatedThumbs[p.id]
                                if (nt != null) p.copy(thumbnail = nt) else p
                            }
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                showMessage("ফিল্টার প্রয়োগ করতে সমস্যা হয়েছে")
            }
        }
    }

    fun rotateMarksheetImage90() {
        val currentMaster = activeMasterBitmap?.takeIf { !it.isRecycled }
            ?: _aiState.value.selectedImageBitmap?.takeIf { !it.isRecycled }
            ?: return
        val filterMode = _aiState.value.filterMode
        val focusId = _aiState.value.activePageId
        viewModelScope.launch {
            try {
                val (rotatedMaster, displayBmp, stats, detection, thumb, savedPath) = withContext(Dispatchers.Default) {
                    val r = VisionImageOptimizer.rotate90Clockwise(currentMaster)
                    val disp = VisionImageOptimizer.buildFilteredBitmap(r, filterMode, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(r, filterMode)
                    val det = runCatching { SheetQrScanner.decodeAllFromBitmap(r) }
                        .getOrElse { SheetScanDetection() }
                    val th = MultiPageScanQueue.buildThumbnail(r, filterMode)
                    val path = MultiPageScanQueue.saveMasterBitmapToCache(appContext, r, "rot")
                    Tuple6(r, disp, st, det, th, path)
                }
                activeMasterBitmap = rotatedMaster
                applyEditedPageResult(
                    focusId = focusId,
                    newMasterPath = savedPath,
                    displayBmp = displayBmp,
                    stats = stats,
                    detection = detection,
                    newThumb = thumb
                )
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                showMessage("ছবি ঘোরাতে সমস্যা হয়েছে")
            }
        }
    }

    fun cropMarksheetImage(leftFrac: Float, topFrac: Float, rightFrac: Float, bottomFrac: Float) {
        applyMarksheetImageTransform(
            rotate90Steps = 0,
            straightenDegrees = 0f,
            leftFrac = leftFrac,
            topFrac = topFrac,
            rightFrac = rightFrac,
            bottomFrac = bottomFrac,
            filterMode = _aiState.value.filterMode
        )
    }

    fun applyMarksheetImageTransform(
        rotate90Steps: Int,
        straightenDegrees: Float,
        leftFrac: Float,
        topFrac: Float,
        rightFrac: Float,
        bottomFrac: Float,
        filterMode: VisionFilterMode
    ) {
        applyMarksheetImageQuadTransform(
            rotate90Steps = rotate90Steps,
            straightenDegrees = straightenDegrees,
            cropQuad = NormalizedCropQuad(
                tlX = leftFrac,
                tlY = topFrac,
                trX = rightFrac,
                trY = topFrac,
                brX = rightFrac,
                brY = bottomFrac,
                blX = leftFrac,
                blY = bottomFrac
            ),
            filterMode = filterMode
        )
    }

    fun applyMarksheetImageQuadTransform(
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) {
        val currentMaster = activeMasterBitmap?.takeIf { !it.isRecycled }
            ?: _aiState.value.selectedImageBitmap?.takeIf { !it.isRecycled }
            ?: return
        val focusId = _aiState.value.activePageId
        val filterChanged = filterMode != _aiState.value.filterMode
        if (filterChanged) {
            _aiState.update { it.copy(filterMode = filterMode, documentEnhance = filterMode.isEnhanced) }
        }
        viewModelScope.launch {
            try {
                val (transformedMaster, displayBmp, stats, detection, thumb, savedPath) = withContext(Dispatchers.Default) {
                    val transformed = VisionImageOptimizer.transformQuadBitmap(
                        src = currentMaster,
                        rotate90Steps = rotate90Steps,
                        straightenDegrees = straightenDegrees,
                        cropQuad = cropQuad
                    )
                    val disp = VisionImageOptimizer.buildFilteredBitmap(transformed, filterMode, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(transformed, filterMode)
                    val det = runCatching { SheetQrScanner.decodeAllFromBitmap(transformed) }
                        .getOrElse { SheetScanDetection() }
                    val th = MultiPageScanQueue.buildThumbnail(transformed, filterMode)
                    val path = if (transformed !== currentMaster) {
                        MultiPageScanQueue.saveMasterBitmapToCache(appContext, transformed, "edit")
                    } else {
                        focusId?.let { id -> _aiState.value.queuedPages.find { it.id == id }?.sourceCachePath }
                    }
                    Tuple6(transformed, disp, st, det, th, path)
                }
                activeMasterBitmap = transformedMaster
                applyEditedPageResult(
                    focusId = focusId,
                    newMasterPath = savedPath,
                    displayBmp = displayBmp,
                    stats = stats,
                    detection = detection,
                    newThumb = thumb
                )
                if (filterChanged) {
                    setVisionFilterMode(filterMode)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                showMessage("ছবি ক্রপ বা সোজা করতে সমস্যা হয়েছে")
            }
        }
    }

    fun dismissGalleryCropQueue() {
        _aiState.update { it.copy(pendingGalleryCropPageIds = emptyList()) }
    }

    fun applyGalleryCropQuad(
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) {
        val focusId = _aiState.value.activePageId
        val remainingAfterThis = if (focusId != null) {
            _aiState.value.pendingGalleryCropPageIds.filterNot { it == focusId }
        } else {
            emptyList()
        }
        val activePage = focusId?.let { id -> _aiState.value.queuedPages.find { it.id == id } }
        val filterChanged = filterMode != _aiState.value.filterMode
        if (filterChanged) {
            _aiState.update { it.copy(filterMode = filterMode, documentEnhance = filterMode.isEnhanced) }
        }
        viewModelScope.launch {
            try {
                val origSource = originalMarksheetBitmap?.takeIf { !it.isRecycled }
                    ?: activePage?.originalCachePath?.takeIf { it.isNotBlank() }?.let { path ->
                        withContext(Dispatchers.IO) { MultiPageScanQueue.decodeCachedBitmap(path) }
                    }?.takeIf { !it.isRecycled }
                    ?: activeMasterBitmap?.takeIf { !it.isRecycled }
                    ?: _aiState.value.selectedImageBitmap?.takeIf { !it.isRecycled }
                if (origSource == null) {
                    _aiState.update { it.copy(pendingGalleryCropPageIds = remainingAfterThis) }
                    remainingAfterThis.firstOrNull()?.let { focusQueuedPage(it) }
                    return@launch
                }
                val didGeometryChange = rotate90Steps % 4 != 0 ||
                    kotlin.math.abs(straightenDegrees) > 0.1f ||
                    !cropQuad.isFullFrame
                val (transformedMaster, displayBmp, stats, detection, thumb, savedPath) = withContext(Dispatchers.Default) {
                    val transformed = VisionImageOptimizer.transformQuadBitmap(
                        src = origSource,
                        rotate90Steps = rotate90Steps,
                        straightenDegrees = straightenDegrees,
                        cropQuad = cropQuad
                    )
                    val disp = VisionImageOptimizer.buildFilteredBitmap(transformed, filterMode, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(transformed, filterMode)
                    val det = runCatching { SheetQrScanner.decodeAllFromBitmap(transformed) }
                        .getOrElse { SheetScanDetection() }
                    val th = MultiPageScanQueue.buildThumbnail(transformed, filterMode)
                    val path = if (didGeometryChange && transformed !== origSource) {
                        MultiPageScanQueue.saveMasterBitmapToCache(appContext, transformed, "edit")
                    } else {
                        activePage?.originalCachePath?.takeIf { it.isNotBlank() }
                    }
                    Tuple6(transformed, disp, st, det, th, path)
                }
                activeMasterBitmap = transformedMaster
                originalMarksheetBitmap = origSource
                if (focusId != null) {
                    _aiState.update { cur ->
                        cur.copy(
                            pendingGalleryCropPageIds = remainingAfterThis,
                            queuedPages = cur.queuedPages.map { p ->
                                if (p.id == focusId) {
                                    p.copy(
                                        sourceCachePath = savedPath ?: p.sourceCachePath,
                                        hasEditBackup = didGeometryChange,
                                        autoCleaned = didGeometryChange,
                                        thumbnail = thumb ?: p.thumbnail,
                                        detection = if (detection.detectedCount > 0) detection else p.detection,
                                        status = QueuedPageStatus.PENDING,
                                        errorMessage = null,
                                        extractedClassSheet = null,
                                        extractedSingle = null
                                    )
                                } else p
                            },
                            autoCleanedActive = didGeometryChange
                        )
                    }
                } else {
                    _aiState.update {
                        it.copy(
                            pendingGalleryCropPageIds = remainingAfterThis,
                            autoCleanedActive = didGeometryChange
                        )
                    }
                }
                applyDetectedSheetState(
                    targetBmp = displayBmp,
                    stats = stats,
                    detection = detection,
                    hasOriginalBackup = didGeometryChange,
                    switchToScannerTab = false,
                    keepExistingOnMiss = true
                )
                if (filterChanged) {
                    setVisionFilterMode(filterMode)
                }
                remainingAfterThis.firstOrNull()?.let { focusQueuedPage(it) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _aiState.update { it.copy(pendingGalleryCropPageIds = remainingAfterThis) }
                showMessage("ছবি ক্রপ বা সোজা করতে সমস্যা হয়েছে")
            }
        }
    }

    private data class Tuple6<A, B, C, D, E, F>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
        val sixth: F
    )

    private suspend fun applyEditedPageResult(
        focusId: String?,
        newMasterPath: String?,
        displayBmp: Bitmap,
        stats: PreparedImageStats,
        detection: SheetScanDetection,
        newThumb: Bitmap?
    ) {
        if (focusId != null) {
            _aiState.update { cur ->
                cur.copy(
                    queuedPages = cur.queuedPages.map { p ->
                        if (p.id == focusId) {
                            p.copy(
                                sourceCachePath = newMasterPath ?: p.sourceCachePath,
                                hasEditBackup = true,
                                autoCleaned = false,
                                thumbnail = newThumb ?: p.thumbnail,
                                detection = if (detection.detectedCount > 0) detection else p.detection,
                                status = QueuedPageStatus.PENDING,
                                errorMessage = null,
                                extractedClassSheet = null,
                                extractedSingle = null
                            )
                        } else p
                    },
                    autoCleanedActive = false
                )
            }
        }
        applyDetectedSheetState(
            targetBmp = displayBmp,
            stats = stats,
            detection = detection,
            hasOriginalBackup = true,
            switchToScannerTab = false,
            keepExistingOnMiss = true
        )
    }

    fun restoreOriginalMarksheetImage() {
        val focusId = _aiState.value.activePageId
        val activePage = focusId?.let { id -> _aiState.value.queuedPages.find { it.id == id } }
        val resetFilter = VisionFilterMode.DOCUMENT_CLEAN
        _aiState.update { it.copy(filterMode = resetFilter, documentEnhance = true, autoCleanedActive = false) }
        viewModelScope.launch {
            try {
                val orig = if (activePage != null) {
                    withContext(Dispatchers.IO) { MultiPageScanQueue.decodeCachedBitmap(activePage.originalCachePath) }
                } else originalMarksheetBitmap
                if (orig == null || orig.isRecycled) return@launch
                activeMasterBitmap = orig
                originalMarksheetBitmap = orig
                val (displayBmp, stats, detection, thumb) = withContext(Dispatchers.Default) {
                    val disp = VisionImageOptimizer.buildFilteredBitmap(orig, resetFilter, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(orig, resetFilter)
                    val det = runCatching { SheetQrScanner.decodeAllFromBitmap(orig) }
                        .getOrElse { SheetScanDetection() }
                    val th = MultiPageScanQueue.buildThumbnail(orig, resetFilter)
                    Tuple4Compat(disp, st, det, th)
                }
                if (activePage != null) {
                    _aiState.update { cur ->
                        cur.copy(
                            queuedPages = cur.queuedPages.map { p ->
                                if (p.id == activePage.id) {
                                    p.copy(
                                        sourceCachePath = p.originalCachePath,
                                        hasEditBackup = false,
                                        autoCleaned = false,
                                        appliedSkewDeg = 0f,
                                        thumbnail = thumb ?: p.thumbnail,
                                        detection = detection,
                                        status = QueuedPageStatus.PENDING,
                                        errorMessage = null,
                                        extractedClassSheet = null,
                                        extractedSingle = null
                                    )
                                } else p
                            }
                        )
                    }
                }
                applyDetectedSheetState(
                    targetBmp = displayBmp,
                    stats = stats,
                    detection = detection,
                    hasOriginalBackup = false,
                    switchToScannerTab = false,
                    keepExistingOnMiss = false
                )
                showMessage("আসল অসংস্কারকৃত ছবি পুনরুদ্ধার হয়েছে")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                showMessage("আসল ছবি পুনরুদ্ধার করা যায়নি")
            }
        }
    }

    private data class Tuple4Compat<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D
    )

    fun clearMarksheetImage() {
        loadImageJob?.cancel()
        scanQueueJob?.cancel()
        originalMarksheetBitmap = null
        activeMasterBitmap = null
        viewModelScope.launch(Dispatchers.IO) {
            MultiPageScanQueue.cleanupQueueFiles(appContext, emptySet())
        }
        _aiState.update {
            it.copy(
                loadingImage = false,
                loadingStepBn = null,
                analyzingImage = false,
                selectedImageBitmap = null,
                cropSourceBitmap = null,
                originalCropBitmap = null,
                preparedImageStats = null,
                hasOriginalImageBackup = false,
                autoCleanedActive = false,
                detectedSheetQr = null,
                sheetDetectionSource = null,
                sheetDetection = null,
                resolvedTemplateMeta = null,
                resolvedTemplateSource = null,
                resolvingSheetTemplate = false,
                analysisResult = null,
                classSheetResult = null,
                scannedGroups = emptyList(),
                activeGroupKey = null,
                analysisError = null,
                queuedPages = emptyList(),
                activePageId = null,
                pendingGalleryCropPageIds = emptyList(),
                multiScanProgress = MultiScanProgressState()
            )
        }
    }

    fun cancelMultiScanQueue() {
        scanQueueJob?.cancel()
        scanQueueJob = null
        _aiState.update { cur ->
            val resetQueue = cur.queuedPages.map { p ->
                if (p.status == QueuedPageStatus.SCANNING) p.copy(status = QueuedPageStatus.PENDING) else p
            }
            val (groups, nextKey, activeSheet) = rebuildScannedGroups(
                pages = resetQueue,
                existingGroups = cur.scannedGroups,
                preferredGroupKey = cur.activeGroupKey
            )
            cur.copy(
                analyzingImage = false,
                queuedPages = resetQueue,
                scannedGroups = groups,
                activeGroupKey = nextKey,
                classSheetResult = activeSheet ?: cur.classSheetResult,
                multiScanProgress = MultiScanProgressState()
            )
        }
        showMessage("স্ক্যান কিউ থামানো হয়েছে — সম্পন্ন পাতাগুলোর তথ্য সুরক্ষিত আছে")
    }

    private fun rebuildScannedGroups(
        pages: List<QueuedScanPage>,
        existingGroups: List<ScannedSheetGroup>,
        preferredGroupKey: String?
    ): Triple<List<ScannedSheetGroup>, String?, ExtractedClassSheet?> {
        val groups = MultiPageScanQueue.groupExtractedClassSheets(pages, existingGroups)
        if (groups.isEmpty()) return Triple(emptyList(), null, null)
        val activeGroup = preferredGroupKey?.let { pk -> groups.find { it.groupKey == pk } }
            ?: groups.firstOrNull { !it.isSaved }
        return Triple(groups, activeGroup?.groupKey, activeGroup?.sheet)
    }

    fun selectScannedGroup(groupKey: String) {
        val cur = _aiState.value
        val target = cur.scannedGroups.find { it.groupKey == groupKey } ?: return
        _aiState.update { st ->
            st.copy(
                activeGroupKey = target.groupKey,
                classSheetResult = target.sheet,
                analysisResult = null
            )
        }
        val firstPageId = target.pageIds.firstOrNull()
        if (firstPageId != null && firstPageId != cur.activePageId && cur.queuedPages.any { it.id == firstPageId }) {
            focusQueuedPage(firstPageId)
        }
    }

    fun hideSavedGroupPreview() {
        val cur = _aiState.value
        val nextUnsaved = cur.scannedGroups.firstOrNull { !it.isSaved }
        _aiState.update { st ->
            st.copy(
                activeGroupKey = nextUnsaved?.groupKey,
                classSheetResult = nextUnsaved?.sheet,
                analysisResult = null
            )
        }
        val firstPageId = nextUnsaved?.pageIds?.firstOrNull()
        if (firstPageId != null && firstPageId != cur.activePageId && cur.queuedPages.any { it.id == firstPageId }) {
            focusQueuedPage(firstPageId)
        }
    }

    private fun updateActiveClassSheet(
        st: AiAssistantState,
        transform: (ExtractedClassSheet) -> ExtractedClassSheet
    ): AiAssistantState {
        val current = st.classSheetResult ?: return st
        val updatedSheet = transform(current)
        val nextGroups = if (st.scannedGroups.isNotEmpty() && st.activeGroupKey != null) {
            st.scannedGroups.map { g ->
                if (g.groupKey == st.activeGroupKey) g.copy(sheet = updatedSheet) else g
            }
        } else {
            st.scannedGroups
        }
        return st.copy(
            classSheetResult = updatedSheet,
            scannedGroups = nextGroups
        )
    }

    private suspend fun resolveQrMetaForPage(page: QueuedScanPage): BlankSheetQrMeta? {
        page.detection.offlineQrMeta?.let { return it }
        page.resolvedQrMeta?.takeIf { it.columnIds.isNotEmpty() }?.let { return it }
        val tid = page.detection.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
        if (tid != null) {
            val resolved = kotlinx.coroutines.withTimeoutOrNull(3_500L) {
                val cached = withContext(Dispatchers.IO) { sheetTemplateCache.get(tid) }
                cached ?: resolveSheetTemplateRemote(tid)
            }
            if (resolved != null) {
                val offline = page.detection.offlineQrMeta
                val merged = resolved.copy(
                    pageIndex = offline?.pageIndex ?: resolved.pageIndex,
                    totalPages = offline?.totalPages ?: resolved.totalPages
                )
                _aiState.update { cur ->
                    cur.copy(
                        queuedPages = cur.queuedPages.map { p ->
                            if (p.id == page.id) p.copy(resolvedQrMeta = merged) else p
                        }
                    )
                }
                return merged
            }
        }
        return page.resolvedQrMeta
    }

    private suspend fun applyDetectedSheetState(
        targetBmp: Bitmap,
        stats: PreparedImageStats,
        detection: SheetScanDetection,
        hasOriginalBackup: Boolean,
        switchToScannerTab: Boolean,
        keepExistingOnMiss: Boolean
    ) {
        val offlineMeta = detection.offlineQrMeta
        val tid = detection.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
        val cachedMeta = if (offlineMeta == null && tid != null) {
            withContext(Dispatchers.IO) { sheetTemplateCache.get(tid) }
        } else null

        val immediateMeta = when {
            offlineMeta != null -> offlineMeta
            cachedMeta != null -> cachedMeta
            detection.bestLocalMeta != null -> detection.bestLocalMeta
            keepExistingOnMiss -> _aiState.value.detectedSheetQr
            else -> null
        }

        val immediateSource = when {
            offlineMeta != null -> detection.sourceLabelBn.ifBlank { "ডান পাশের অফলাইন QR" }
            cachedMeta != null -> "${detection.sourceLabelBn.ifBlank { "বাম/নিচের QR" }} · অফলাইন ক্যাশ"
            detection.bestLocalMeta != null -> detection.sourceLabelBn
            keepExistingOnMiss && immediateMeta != null -> _aiState.value.sheetDetectionSource
            else -> null
        }

        val preservePreviousDetection = keepExistingOnMiss && detection.detectedCount == 0
        val nextDetection = if (preservePreviousDetection) _aiState.value.sheetDetection else detection
        val nextResolvedMeta = when {
            offlineMeta != null -> offlineMeta
            cachedMeta != null -> cachedMeta
            preservePreviousDetection -> _aiState.value.resolvedTemplateMeta
            else -> null
        }
        val nextResolvedSource = when {
            offlineMeta != null -> "ডান পাশের অফলাইন QR"
            cachedMeta != null -> "অফলাইন ক্যাশ"
            preservePreviousDetection -> _aiState.value.resolvedTemplateSource
            else -> null
        }

        val schoolId = activeSchool.value?.id?.trim().orEmpty()
        val needsOnlineFetch = offlineMeta == null && tid != null && cachedMeta == null && schoolId.isNotEmpty()

        val refreshedCropSrc = activeMasterBitmap?.let { master ->
            VisionImageOptimizer.scaleDownIfNeeded(master, 2048)
        } ?: targetBmp

        _aiState.update {
            it.copy(
                activeTab = if (switchToScannerTab) 1 else it.activeTab,
                selectedImageBitmap = targetBmp,
                cropSourceBitmap = refreshedCropSrc,
                preparedImageStats = stats,
                hasOriginalImageBackup = hasOriginalBackup,
                detectedSheetQr = immediateMeta,
                sheetDetectionSource = immediateSource,
                sheetDetection = nextDetection,
                resolvedTemplateMeta = nextResolvedMeta,
                resolvedTemplateSource = nextResolvedSource,
                resolvingSheetTemplate = needsOnlineFetch,
                analysisError = null
            )
        }

        if (needsOnlineFetch && tid != null) {
            val activeFocus = _aiState.value.activePageId
            viewModelScope.launch {
                val cloudMeta = withContext(Dispatchers.IO) {
                    cloudRepo.fetchSheetTemplate(schoolId, tid).getOrNull()?.also { fetched ->
                        sheetTemplateCache.put(fetched)
                    }
                }
                _aiState.update { cur ->
                    if (cur.selectedImageBitmap !== targetBmp) {
                        cur
                    } else if (cloudMeta != null) {
                        val pIdx = detection.offlineQrMeta?.pageIndex ?: cloudMeta.pageIndex
                        val pTot = detection.offlineQrMeta?.totalPages ?: cloudMeta.totalPages
                        val resolvedPage = cloudMeta.copy(pageIndex = pIdx, totalPages = pTot)
                        cur.copy(
                            detectedSheetQr = resolvedPage,
                            sheetDetectionSource = "Firestore ক্লাউড টেমপ্লেট",
                            resolvedTemplateMeta = resolvedPage,
                            resolvedTemplateSource = "Firestore ক্লাউড",
                            resolvingSheetTemplate = false,
                            queuedPages = if (activeFocus != null) {
                                cur.queuedPages.map { p ->
                                    if (p.id == activeFocus) p.copy(resolvedQrMeta = resolvedPage) else p
                                }
                            } else cur.queuedPages
                        )
                    } else {
                        cur.copy(resolvingSheetTemplate = false)
                    }
                }
            }
        }
    }

    fun analyzeSelectedMarksheet(teacherNote: String) {
        if (_aiState.value.queuedPages.isNotEmpty()) {
            runQueuedScan(
                scanMode = "single",
                clsHint = null,
                termHint = null,
                subKeyHint = null,
                teacherNote = teacherNote,
                importScope = ClassSheetImportScope.AUTO,
                sheetKindHint = null
            )
            return
        }
        val bmp = activeMasterBitmap ?: _aiState.value.selectedImageBitmap ?: return
        if (_aiState.value.analyzingImage) return
        val enhance = _aiState.value.documentEnhance
        val filterMode = _aiState.value.filterMode
        _aiState.update { it.copy(analyzingImage = true, analysisError = null, classSheetResult = null) }
        viewModelScope.launch {
            try {
                val result = aiRepository.analyzeMarksheetImage(bmp, teacherNote, enhance, filterMode)
                _aiState.update { it.copy(analyzingImage = false, classSheetResult = null, analysisResult = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiState.update {
                    it.copy(
                        analyzingImage = false,
                        analysisError = e.message ?: "ছবি বিশ্লেষণ করা যায়নি"
                    )
                }
            }
        }
    }

    private suspend fun resolveEffectiveSheetQrMeta(targetBmp: Bitmap): BlankSheetQrMeta? {
        val st = _aiState.value
        st.sheetDetection?.offlineQrMeta?.let { return it }

        val existingResolved = st.resolvedTemplateMeta
        if (existingResolved != null && existingResolved.columnIds.isNotEmpty()) {
            return existingResolved
        }

        val tid = st.sheetDetection?.templateId?.trim()?.uppercase()?.takeIf { it.length >= 6 }
        if (tid != null) {
            val resolved = kotlinx.coroutines.withTimeoutOrNull(3_500L) {
                val cached = withContext(Dispatchers.IO) { sheetTemplateCache.get(tid) }
                if (cached != null) {
                    cached to "অফলাইন ক্যাশ"
                } else if (st.resolvingSheetTemplate || activeSchool.value != null) {
                    val fetched = resolveSheetTemplateRemote(tid)
                    if (fetched != null) fetched to "Firestore ক্লাউড" else null
                } else {
                    null
                }
            }
            if (resolved != null) {
                val (meta, source) = resolved
                val offline = st.sheetDetection?.offlineQrMeta
                val merged = meta.copy(
                    pageIndex = offline?.pageIndex ?: meta.pageIndex,
                    totalPages = offline?.totalPages ?: meta.totalPages
                )
                _aiState.update { cur ->
                    if (cur.selectedImageBitmap !== targetBmp) cur
                    else cur.copy(
                        detectedSheetQr = merged,
                        sheetDetectionSource = "$source টেমপ্লেট",
                        resolvedTemplateMeta = merged,
                        resolvedTemplateSource = source,
                        resolvingSheetTemplate = false
                    )
                }
                return merged
            }
        }
        return _aiState.value.detectedSheetQr
    }

    fun analyzeClassSheet(
        clsHint: Int?,
        termHint: Int?,
        subKeyHint: String?,
        teacherNote: String,
        importScope: ClassSheetImportScope = ClassSheetImportScope.AUTO,
        sheetKindHint: ClassSheetKind? = null
    ) {
        if (_aiState.value.queuedPages.isNotEmpty()) {
            runQueuedScan(
                scanMode = "class",
                clsHint = clsHint,
                termHint = termHint,
                subKeyHint = subKeyHint,
                teacherNote = teacherNote,
                importScope = importScope,
                sheetKindHint = sheetKindHint
            )
            return
        }
        val bmp = activeMasterBitmap ?: _aiState.value.selectedImageBitmap ?: return
        if (_aiState.value.analyzingImage) return
        val enhance = _aiState.value.documentEnhance
        val filterMode = _aiState.value.filterMode

        _aiState.update {
            it.copy(
                analyzingImage = true,
                analysisError = null,
                analysisResult = null
            )
        }
        viewModelScope.launch {
            try {
                val qrMeta = resolveEffectiveSheetQrMeta(bmp)
                val result = aiRepository.analyzeClassSheetImage(
                    bmp, clsHint, termHint, subKeyHint, teacherNote, importScope, enhance, sheetKindHint, qrMeta, filterMode
                )
                _aiState.update {
                    it.copy(
                        analyzingImage = false,
                        classSheetResult = result,
                        scannedGroups = emptyList(),
                        activeGroupKey = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _aiState.update {
                    it.copy(
                        analyzingImage = false,
                        analysisError = t.message ?: "নম্বরপত্র স্ক্যান করা যায়নি"
                    )
                }
            }
        }
    }

    fun analyzeAutoSheet(
        clsHint: Int?,
        termHint: Int?,
        subKeyHint: String?,
        teacherNote: String,
        importScope: ClassSheetImportScope = ClassSheetImportScope.AUTO,
        sheetKindHint: ClassSheetKind? = null
    ) {
        if (_aiState.value.queuedPages.isNotEmpty()) {
            runQueuedScan(
                scanMode = "auto",
                clsHint = clsHint,
                termHint = termHint,
                subKeyHint = subKeyHint,
                teacherNote = teacherNote,
                importScope = importScope,
                sheetKindHint = sheetKindHint
            )
            return
        }
        val bmp = activeMasterBitmap ?: _aiState.value.selectedImageBitmap ?: return
        if (_aiState.value.analyzingImage) return
        val enhance = _aiState.value.documentEnhance
        val filterMode = _aiState.value.filterMode

        _aiState.update {
            it.copy(
                analyzingImage = true,
                analysisError = null,
                analysisResult = null,
                classSheetResult = null
            )
        }
        viewModelScope.launch {
            try {
                val qrMeta = resolveEffectiveSheetQrMeta(bmp)
                when (
                    val res = aiRepository.analyzeAutoSheetImage(
                        bitmap = bmp,
                        clsHint = clsHint,
                        termHint = termHint,
                        subKeyHint = subKeyHint,
                        teacherNote = teacherNote,
                        importScope = importScope,
                        documentEnhance = enhance,
                        sheetKindHint = sheetKindHint,
                        qrMeta = qrMeta,
                        filterMode = filterMode
                    )
                ) {
                    is AutoScanResult.ClassSheet -> {
                        _aiState.update {
                            it.copy(
                                analyzingImage = false,
                                classSheetResult = res.sheet,
                                scannedGroups = emptyList(),
                                activeGroupKey = null,
                                analysisResult = null
                            )
                        }
                    }
                    is AutoScanResult.SingleStudent -> {
                        _aiState.update {
                            it.copy(
                                analyzingImage = false,
                                analysisResult = res.marksheet,
                                classSheetResult = null,
                                scannedGroups = emptyList(),
                                activeGroupKey = null
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _aiState.update {
                    it.copy(
                        analyzingImage = false,
                        analysisError = t.message ?: "ছবি অটো-স্ক্যান করা যায়নি"
                    )
                }
            }
        }
    }

    private fun runQueuedScan(
        scanMode: String,
        clsHint: Int?,
        termHint: Int?,
        subKeyHint: String?,
        teacherNote: String,
        importScope: ClassSheetImportScope,
        sheetKindHint: ClassSheetKind?
    ) {
        if (_aiState.value.analyzingImage || _aiState.value.multiScanProgress.isRunning) return
        val snapshotQueue = _aiState.value.queuedPages
        if (snapshotQueue.isEmpty()) return

        // যদি সব পাতা আগেই সম্পন্ন হয়ে থাকে, তাহলে সবগুলো আবার রিসেট করে রি-স্ক্যান করবে;
        // নাহলে কেবল বাকি থাকা বা ব্যর্থ পাতাগুলো স্ক্যান করবে (অসম্পূর্ণ কাজ রিজিউম)।
        val hasPendingOrFailed = snapshotQueue.any {
            it.status == QueuedPageStatus.PENDING || it.status == QueuedPageStatus.FAILED
        }
        val effectiveQueue = if (hasPendingOrFailed) {
            snapshotQueue
        } else {
            snapshotQueue.map {
                it.copy(
                    status = QueuedPageStatus.PENDING,
                    errorMessage = null,
                    extractedClassSheet = null,
                    extractedSingle = null
                )
            }
        }
        val targetPageIds = effectiveQueue
            .filter { it.status == QueuedPageStatus.PENDING || it.status == QueuedPageStatus.FAILED }
            .map { it.id }
        if (targetPageIds.isEmpty()) return

        val enhance = _aiState.value.documentEnhance
        val filterMode = _aiState.value.filterMode
        _aiState.update {
            it.copy(
                queuedPages = effectiveQueue,
                scannedGroups = if (hasPendingOrFailed) it.scannedGroups else emptyList(),
                activeGroupKey = if (hasPendingOrFailed) it.activeGroupKey else null,
                classSheetResult = if (hasPendingOrFailed) it.classSheetResult else null,
                analyzingImage = true,
                analysisError = null,
                multiScanProgress = MultiScanProgressState(
                    isRunning = true,
                    currentPageNum = 1,
                    totalToScan = targetPageIds.size,
                    completedInRun = 0,
                    failedInRun = 0,
                    pauseCooldownSec = 0,
                    statusMessage = if (targetPageIds.size == 1) {
                        "পাতা স্ক্যান শুরু হচ্ছে..."
                    } else {
                        "মোট ${bn(targetPageIds.size.toString())}টি পাতার কিউ শুরু হচ্ছে..."
                    }
                )
            )
        }

        scanQueueJob?.cancel()
        scanQueueJob = viewModelScope.launch {
            var completedCount = 0
            var failedCount = 0
            var lastErrorMsg: String? = null

            try {
                for ((runIdx, pageId) in targetPageIds.withIndex()) {
                    if (!isActive) break
                    val curQueue = _aiState.value.queuedPages
                    val pageIndexInQueue = curQueue.indexOfFirst { it.id == pageId }
                    val page = curQueue.getOrNull(pageIndexInQueue) ?: continue
                    val displayPageNum = pageIndexInQueue + 1

                    // একটি ছবি প্রসেসিং শেষ হওয়ার পর কনফিগার করা বিরতি (৫–১৫ সে., ডিফল্ট ১১ সে.)
                    // এবং নির্বাচিত প্রাথমিক মডেলের RPM সীমা উভয়ই লাইভ কাউন্টডাউন সহ মেনে চলে।
                    val primaryModel = _geminiOrderedModels.value.firstOrNull().orEmpty()
                    fun computeCombinedWait(): Triple<Long, Long, Long> {
                        val gapMs = if (runIdx > 0) {
                            GeminiQuotaTracker.computeRemainingInterScanGapMs(appContext)
                        } else {
                            // যদি অল্প সময় আগেই আরেকটি স্ক্যান শেষ হয়ে থাকে, সেক্ষেত্রেও বিরতি মেনে চলবে
                            GeminiQuotaTracker.computeRemainingInterScanGapMs(appContext)
                        }
                        val rpmMs = if (primaryModel.isNotBlank()) {
                            GeminiQuotaTracker.computeWaitMsBeforeNextRequest(appContext, primaryModel)
                        } else 0L
                        return Triple(maxOf(gapMs, rpmMs), gapMs, rpmMs)
                    }

                    var (waitMs, gapMs, rpmMs) = computeCombinedWait()
                    while (waitMs > 0L && isActive) {
                        val waitSec = ((waitMs + 999L) / 1000L).toInt().coerceAtLeast(1)
                        val configuredDelaySec = GeminiQuotaTracker.getScanDelaySeconds(appContext)
                        val msg = if (rpmMs > gapMs && primaryModel.isNotBlank()) {
                            val effLimit = GeminiQuotaTracker.getEffectiveRpmLimit(appContext, primaryModel)
                            "সুরক্ষিত বিরতি (${bn(effLimit.toString())}/মি.): আর ${bn(waitSec.toString())} সে. পর পাতা ${bn(displayPageNum.toString())} শুরু হবে"
                        } else {
                            "মডেল বিরতি (${bn(configuredDelaySec.toString())}সে): আর ${bn(waitSec.toString())} সে. পর পাতা ${bn(displayPageNum.toString())} শুরু হবে"
                        }
                        _aiState.update { st ->
                            st.copy(
                                multiScanProgress = st.multiScanProgress.copy(
                                    currentPageNum = runIdx + 1,
                                    pauseCooldownSec = waitSec,
                                    statusMessage = msg
                                )
                            )
                        }
                        delay(minOf(waitMs, 500L))
                        val next = computeCombinedWait()
                        waitMs = next.first
                        gapMs = next.second
                        rpmMs = next.third
                    }

                    if (!isActive) break

                    _aiState.update { st ->
                        st.copy(
                            queuedPages = st.queuedPages.map { p ->
                                if (p.id == pageId) p.copy(status = QueuedPageStatus.SCANNING, errorMessage = null) else p
                            },
                            multiScanProgress = st.multiScanProgress.copy(
                                currentPageNum = runIdx + 1,
                                pauseCooldownSec = 0,
                                statusMessage = if (targetPageIds.size == 1) {
                                    "নম্বরপত্র স্ক্যান হচ্ছে..."
                                } else {
                                    "পাতা ${bn(displayPageNum.toString())} (${bn((runIdx + 1).toString())}/${bn(targetPageIds.size.toString())}) স্ক্যান হচ্ছে..."
                                }
                            )
                        )
                    }

                    val pageMasterBmp = withContext(Dispatchers.IO) {
                        MultiPageScanQueue.decodeCachedBitmap(page.sourceCachePath)
                    }
                    if (pageMasterBmp == null) {
                        failedCount++
                        lastErrorMsg = "পাতা ${bn(displayPageNum.toString())}-এর ছবি ফাইল পাওয়া যায়নি।"
                        _aiState.update { st ->
                            st.copy(
                                queuedPages = st.queuedPages.map { p ->
                                    if (p.id == pageId) p.copy(status = QueuedPageStatus.FAILED, errorMessage = lastErrorMsg) else p
                                },
                                multiScanProgress = st.multiScanProgress.copy(failedInRun = failedCount)
                            )
                        }
                        continue
                    }

                    try {
                        val qrMeta = resolveQrMetaForPage(page)
                        // একাধিক পাতার কিউতে প্রতিটি পাতার নিজস্ব QR কোডকে অগ্রাধিকার দিন,
                        // যাতে ১ম পাতার শ্রেণি/বিষয় অন্য পাতার QR তথ্যকে ঢেকে না দেয়।
                        val usePageQr = snapshotQueue.size > 1 && qrMeta != null
                        val pageClsHint = if (usePageQr) {
                            qrMeta!!.cls.takeIf { it in 1..20 } ?: clsHint
                        } else clsHint
                        val pageTermHint = if (usePageQr) {
                            qrMeta!!.term.takeIf { it in 1..3 } ?: termHint
                        } else termHint
                        val pageSubHint = if (usePageQr) {
                            qrMeta!!.subjectKey?.takeIf {
                                it.isNotBlank() && !it.equals(BlankSheetCatalog.ALL_SUBJECTS_KEY, ignoreCase = true)
                            } ?: subKeyHint
                        } else subKeyHint
                        val pageKindHint = if (usePageQr) qrMeta!!.sheetKind else sheetKindHint
                        val pageScope = if (usePageQr && qrMeta!!.importScope != ClassSheetImportScope.AUTO) {
                            qrMeta.importScope
                        } else importScope

                        when (scanMode) {
                            "class" -> {
                                val sheet = aiRepository.analyzeClassSheetImage(
                                    bitmap = pageMasterBmp,
                                    clsHint = pageClsHint,
                                    termHint = pageTermHint,
                                    subKeyHint = pageSubHint,
                                    teacherNote = teacherNote,
                                    importScope = pageScope,
                                    documentEnhance = enhance,
                                    sheetKindHint = pageKindHint,
                                    qrMeta = qrMeta,
                                    filterMode = filterMode
                                )
                                completedCount++
                                _aiState.update { st ->
                                    val updated = st.queuedPages.map { p ->
                                        if (p.id == pageId) {
                                            p.copy(
                                                status = QueuedPageStatus.DONE,
                                                errorMessage = null,
                                                extractedClassSheet = sheet,
                                                extractedSingle = null
                                            )
                                        } else p
                                    }
                                    val (groups, nextKey, activeSheet) = rebuildScannedGroups(
                                        pages = updated,
                                        existingGroups = st.scannedGroups,
                                        preferredGroupKey = st.activeGroupKey
                                    )
                                    st.copy(
                                        queuedPages = updated,
                                        scannedGroups = groups,
                                        activeGroupKey = nextKey,
                                        classSheetResult = activeSheet,
                                        analysisResult = null,
                                        multiScanProgress = st.multiScanProgress.copy(completedInRun = completedCount)
                                    )
                                }
                            }
                            "auto" -> {
                                when (
                                    val res = aiRepository.analyzeAutoSheetImage(
                                        bitmap = pageMasterBmp,
                                        clsHint = pageClsHint,
                                        termHint = pageTermHint,
                                        subKeyHint = pageSubHint,
                                        teacherNote = teacherNote,
                                        importScope = pageScope,
                                        documentEnhance = enhance,
                                        sheetKindHint = pageKindHint,
                                        qrMeta = qrMeta,
                                        filterMode = filterMode
                                    )
                                ) {
                                    is AutoScanResult.ClassSheet -> {
                                        completedCount++
                                        _aiState.update { st ->
                                            val updated = st.queuedPages.map { p ->
                                                if (p.id == pageId) {
                                                    p.copy(
                                                        status = QueuedPageStatus.DONE,
                                                        errorMessage = null,
                                                        extractedClassSheet = res.sheet,
                                                        extractedSingle = null
                                                    )
                                                } else p
                                            }
                                            val (groups, nextKey, activeSheet) = rebuildScannedGroups(
                                                pages = updated,
                                                existingGroups = st.scannedGroups,
                                                preferredGroupKey = st.activeGroupKey
                                            )
                                            st.copy(
                                                queuedPages = updated,
                                                scannedGroups = groups,
                                                activeGroupKey = nextKey,
                                                classSheetResult = activeSheet,
                                                analysisResult = null,
                                                multiScanProgress = st.multiScanProgress.copy(completedInRun = completedCount)
                                            )
                                        }
                                    }
                                    is AutoScanResult.SingleStudent -> {
                                        completedCount++
                                        _aiState.update { st ->
                                            val updated = st.queuedPages.map { p ->
                                                if (p.id == pageId) {
                                                    p.copy(
                                                        status = QueuedPageStatus.DONE,
                                                        errorMessage = null,
                                                        extractedClassSheet = null,
                                                        extractedSingle = res.marksheet
                                                    )
                                                } else p
                                            }
                                            val (groups, nextKey, activeSheet) = rebuildScannedGroups(
                                                pages = updated,
                                                existingGroups = st.scannedGroups,
                                                preferredGroupKey = st.activeGroupKey
                                            )
                                            st.copy(
                                                queuedPages = updated,
                                                scannedGroups = groups,
                                                activeGroupKey = nextKey,
                                                classSheetResult = activeSheet,
                                                analysisResult = if (activeSheet == null) res.marksheet else null,
                                                multiScanProgress = st.multiScanProgress.copy(completedInRun = completedCount)
                                            )
                                        }
                                    }
                                }
                            }
                            else -> {
                                val single = aiRepository.analyzeMarksheetImage(pageMasterBmp, teacherNote, enhance, filterMode)
                                completedCount++
                                _aiState.update { st ->
                                    val updated = st.queuedPages.map { p ->
                                        if (p.id == pageId) {
                                            p.copy(
                                                status = QueuedPageStatus.DONE,
                                                errorMessage = null,
                                                extractedClassSheet = null,
                                                extractedSingle = single
                                            )
                                        } else p
                                    }
                                    st.copy(
                                        queuedPages = updated,
                                        analysisResult = single,
                                        scannedGroups = emptyList(),
                                        activeGroupKey = null,
                                        classSheetResult = null,
                                        multiScanProgress = st.multiScanProgress.copy(completedInRun = completedCount)
                                    )
                                }
                            }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (t: Throwable) {
                        failedCount++
                        val errText = t.message ?: "স্ক্যান করা যায়নি"
                        lastErrorMsg = "পাতা ${bn(displayPageNum.toString())}: $errText"
                        _aiState.update { st ->
                            st.copy(
                                queuedPages = st.queuedPages.map { p ->
                                    if (p.id == pageId) p.copy(status = QueuedPageStatus.FAILED, errorMessage = errText) else p
                                },
                                multiScanProgress = st.multiScanProgress.copy(failedInRun = failedCount)
                            )
                        }
                    } finally {
                        GeminiQuotaTracker.markVisionScanCompleted()
                        val stSnap = _aiState.value
                        if (pageMasterBmp !== activeMasterBitmap &&
                            pageMasterBmp !== originalMarksheetBitmap &&
                            pageMasterBmp !== stSnap.selectedImageBitmap &&
                            pageMasterBmp !== stSnap.cropSourceBitmap &&
                            !pageMasterBmp.isRecycled
                        ) {
                            pageMasterBmp.recycle()
                        }
                    }
                }

                val summaryErr = if (failedCount > 0) {
                    val baseErr = lastErrorMsg ?: "কিছু পাতা স্ক্যান করা যায়নি"
                    if (completedCount > 0) {
                        "${bn(completedCount.toString())}টি পাতা সম্পন্ন হয়েছে, তবে ${bn(failedCount.toString())}টি ব্যর্থ ($baseErr)। 'বাকি পাতা স্ক্যান করুন' চাপলে শুধু বাকিগুলো চলবে।"
                    } else {
                        baseErr
                    }
                } else null

                _aiState.update { st ->
                    st.copy(
                        analyzingImage = false,
                        analysisError = summaryErr,
                        multiScanProgress = MultiScanProgressState()
                    )
                }
                if (failedCount == 0 && completedCount > 1) {
                    val groupCount = _aiState.value.scannedGroups.size
                    if (groupCount > 1) {
                        showMessage("${bn(completedCount.toString())}টি পাতা ${bn(groupCount.toString())}টি আলাদা শ্রেণি/বিষয় গ্রুপে সাজানো হয়েছে")
                    } else {
                        showMessage("${bn(completedCount.toString())}টি পাতা এক টেবিলে মার্জ হয়েছে")
                    }
                }
            } catch (e: CancellationException) {
                _aiState.update { st ->
                    st.copy(
                        analyzingImage = false,
                        queuedPages = st.queuedPages.map { p ->
                            if (p.status == QueuedPageStatus.SCANNING) p.copy(status = QueuedPageStatus.PENDING) else p
                        },
                        multiScanProgress = MultiScanProgressState()
                    )
                }
                throw e
            }
        }
    }

    fun loadSampleClassSheetPreview(
        clsHint: Int?,
        termHint: Int?,
        subKeyHint: String?,
        importScope: ClassSheetImportScope = ClassSheetImportScope.AUTO,
        sheetKindHint: ClassSheetKind? = null
    ) {
        if (_aiState.value.analyzingImage) return
        _aiState.update { it.copy(analyzingImage = true, analysisError = null, analysisResult = null) }
        viewModelScope.launch {
            try {
                val bmp = _aiState.value.selectedImageBitmap ?: Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888)
                val result = sampleAiRepository.analyzeClassSheetImage(
                    bmp, clsHint, termHint, subKeyHint, "", importScope, true, sheetKindHint
                )
                _aiState.update { it.copy(analyzingImage = false, classSheetResult = result) }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _aiState.update {
                    it.copy(analyzingImage = false, analysisError = t.message ?: "নমুনা প্রিভিউ লোড হয়নি")
                }
            }
        }
    }

    fun updateClassSheetMeta(cls: Int, term: Int, subKey: String) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                val safeCls = cls.coerceIn(1, 20)
                val nextHideTerm = term <= 0
                val safeTerm = if (nextHideTerm) current.term.coerceIn(1, 3) else term.coerceIn(1, 3)
                val hasWritten = (subjectsFor(safeCls, RELIGIONS.first()).find { it.key == subKey }?.written ?: 0) > 0
                val nextScope = if (!hasWritten && current.scope == ClassSheetImportScope.WR_ONLY) {
                    ClassSheetImportScope.BOTH
                } else {
                    current.scope
                }
                val nextRows = if (safeCls != current.cls || subKey != current.subKey || nextScope != current.scope) {
                    current.rows.map { r ->
                        ScanConstraintSolver.reconcileInterdependencies(
                            row = r,
                            cls = safeCls,
                            subKey = subKey,
                            scope = nextScope,
                            sheetKind = current.sheetKind,
                            monthlyWorkingDays = current.monthlyWorkingDays,
                            hasRollColumn = current.hasRollColumn,
                            hasNameColumn = current.hasNameColumn
                        )
                    }
                } else {
                    current.rows
                }
                current.copy(
                    cls = safeCls,
                    term = safeTerm,
                    subKey = subKey,
                    scope = nextScope,
                    hideTermInHeader = nextHideTerm,
                    rows = nextRows
                )
            }
        }
    }

    fun updateClassSheetScope(newScope: ClassSheetImportScope) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                val hasWritten = (subjectsFor(current.cls.coerceIn(1, 20), RELIGIONS.first())
                    .find { it.key == current.subKey }?.written ?: 0) > 0
                val safeScope = when (newScope) {
                    ClassSheetImportScope.WR_ONLY -> if (hasWritten) ClassSheetImportScope.WR_ONLY else ClassSheetImportScope.BOTH
                    ClassSheetImportScope.AUTO -> ClassSheetImportScope.BOTH
                    else -> newScope
                }
                val nextRows = current.rows.map { r ->
                    ScanConstraintSolver.reconcileInterdependencies(
                        row = r,
                        cls = current.cls,
                        subKey = current.subKey,
                        scope = safeScope,
                        sheetKind = current.sheetKind,
                        monthlyWorkingDays = current.monthlyWorkingDays,
                        hasRollColumn = current.hasRollColumn,
                        hasNameColumn = current.hasNameColumn
                    )
                }
                current.copy(scope = safeScope, rows = nextRows)
            }
        }
    }

    fun updateClassSheetKind(newKind: ClassSheetKind) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                if (current.sheetKind == newKind) return@updateActiveClassSheet current
                val safeScope = if (newKind != ClassSheetKind.SINGLE_TERM_MARKS) ClassSheetImportScope.BOTH else current.scope
                val nextRows = current.rows.map { r ->
                    ScanConstraintSolver.reconcileInterdependencies(
                        row = r,
                        cls = current.cls,
                        subKey = current.subKey,
                        scope = safeScope,
                        sheetKind = newKind,
                        monthlyWorkingDays = current.monthlyWorkingDays,
                        hasRollColumn = current.hasRollColumn,
                        hasNameColumn = current.hasNameColumn
                    )
                }
                current.copy(
                    sheetKind = newKind,
                    scope = safeScope,
                    rows = nextRows
                )
            }
        }
    }

    fun updateClassSheetSharedWorkingDays(term: Int, rawDays: String) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                val safeTerm = term.coerceIn(1, 3)
                val cleaned = fromBn(rawDays).filter { it.isDigit() }
                val nextMap = current.sharedWorkingDaysByTerm.toMutableMap().apply {
                    if (cleaned.isEmpty()) remove(safeTerm) else put(safeTerm, cleaned)
                }
                current.copy(sharedWorkingDaysByTerm = nextMap)
            }
        }
    }

    fun updateClassSheetMonthWorkingDays(month: Int, rawDays: String) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                val safeMonth = month.coerceIn(1, 12)
                val cleaned = fromBn(rawDays).filter { it.isDigit() }
                    .toIntOrNull()?.coerceIn(0, 31)?.takeIf { it > 0 }?.toString().orEmpty()
                val nextMap = current.monthlyWorkingDays.toMutableMap().apply {
                    if (cleaned.isEmpty()) remove(safeMonth) else put(safeMonth, cleaned)
                }
                val nextRows = current.rows.map { r ->
                    ScanConstraintSolver.reconcileInterdependencies(
                        row = r,
                        cls = current.cls,
                        subKey = current.subKey,
                        scope = current.scope,
                        sheetKind = current.sheetKind,
                        monthlyWorkingDays = nextMap,
                        hasRollColumn = current.hasRollColumn,
                        hasNameColumn = current.hasNameColumn
                    )
                }
                current.copy(monthlyWorkingDays = nextMap, rows = nextRows)
            }
        }
    }

    fun toggleScannedRowSelected(rowId: String) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                current.copy(
                    rows = current.rows.map { r -> if (r.id == rowId) r.copy(selected = !r.selected) else r }
                )
            }
        }
    }

    fun setAllScannedRowsSelected(selected: Boolean) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                current.copy(
                    rows = current.rows.map { r -> r.copy(selected = selected) }
                )
            }
        }
    }

    fun updateScannedRowField(
        rowId: String,
        rollText: String? = null,
        name: String? = null,
        markEntry: Pair<String, String>? = null,
        verifyField: String? = null
    ) {
        var previewLogDraft: (() -> Unit)? = null
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                val nextRows = current.rows.map { r ->
                    if (r.id != rowId) r
                    else {
                        val editedKey = markEntry?.first
                        val editedVal = markEntry?.second
                        val parsedRoll = fromBn((rollText ?: r.rollText).trim()).toIntOrNull() ?: 0
                        val resolvedName = (name ?: r.name).trim()
                        when {
                            rollText != null && rollText != r.rollText -> {
                                previewLogDraft = {
                                    logPreviewFieldChange(
                                        source = ChangeLogSource.SCAN_PREVIEW,
                                        cls = current.cls,
                                        roll = parsedRoll,
                                        studentName = resolvedName,
                                        fieldType = "standard",
                                        fieldKey = "roll",
                                        fieldLabelBn = "রোল",
                                        oldValue = r.rollText,
                                        newValue = rollText
                                    )
                                }
                            }
                            name != null && name != r.name -> {
                                previewLogDraft = {
                                    logPreviewFieldChange(
                                        source = ChangeLogSource.SCAN_PREVIEW,
                                        cls = current.cls,
                                        roll = parsedRoll,
                                        studentName = resolvedName,
                                        fieldType = "standard",
                                        fieldKey = "name",
                                        fieldLabelBn = "নাম",
                                        oldValue = r.name,
                                        newValue = name
                                    )
                                }
                            }
                            editedKey != null && editedVal != null -> {
                                val oldPreviewVal = when {
                                    editedKey == "REMARK" -> r.remark
                                    editedKey.startsWith("TRAIT:") -> r.traitValues[editedKey.removePrefix("TRAIT:")].orEmpty()
                                    editedKey == "CONT" -> r.sheetContinuousTotal.orEmpty()
                                    editedKey == "GRAND" -> r.sheetGrandTotal.orEmpty()
                                    else -> r.marksText[editedKey].orEmpty()
                                }
                                if (oldPreviewVal != editedVal) {
                                    val (fType, fKey) = when {
                                        editedKey == "REMARK" -> "text" to "REM_${current.term}"
                                        editedKey.startsWith("TRAIT:") -> "text" to editedKey.removePrefix("TRAIT:")
                                        editedKey.startsWith("T1_") || editedKey.startsWith("T2_") || editedKey.startsWith("T3_") -> {
                                            val tNum = editedKey[1]
                                            val comp = editedKey.substringAfter('_')
                                            "mark" to "${current.subKey}_${tNum}_$comp"
                                        }
                                        else -> "mark" to "${current.subKey}_${current.term}_$editedKey"
                                    }
                                    previewLogDraft = {
                                        logPreviewFieldChange(
                                            source = ChangeLogSource.SCAN_PREVIEW,
                                            cls = current.cls,
                                            roll = parsedRoll,
                                            studentName = resolvedName,
                                            fieldType = fType,
                                            fieldKey = fKey,
                                            fieldLabelBn = ActivityChangeLogStore.friendlyFieldLabelBn(fType, fKey, settings.value),
                                            oldValue = oldPreviewVal,
                                            newValue = editedVal
                                        )
                                    }
                                }
                            }
                        }

                        var nextMarks = r.marksText
                        var nextCont = r.sheetContinuousTotal
                        var nextGrand = r.sheetGrandTotal
                        var nextRemark = r.remark
                        var nextTraits = r.traitValues
                        val nextDeduced = r.deducedFields.toMutableMap()
                        val nextResolved = r.resolvedFields.toMutableSet()

                        if (rollText != null) nextResolved.add("roll")
                        if (name != null) nextResolved.add("name")

                        if (editedKey != null && editedVal != null) {
                            when {
                                editedKey == "REMARK" -> {
                                    nextRemark = editedVal
                                    nextResolved.add("remark")
                                }
                                editedKey.startsWith("TRAIT:") -> {
                                    val tKey = editedKey.removePrefix("TRAIT:")
                                    nextTraits = r.traitValues.toMutableMap().apply {
                                        if (editedVal.isEmpty()) remove(tKey) else put(tKey, editedVal)
                                    }
                                    nextResolved.add(tKey)
                                }
                                editedKey == "CONT" -> nextCont = editedVal.ifBlank { null }
                                editedKey == "GRAND" -> nextGrand = editedVal.ifBlank { null }
                                else -> {
                                    nextMarks = r.marksText.toMutableMap().apply {
                                        if (editedVal.isEmpty()) remove(editedKey) else put(editedKey, editedVal)
                                    }
                                }
                            }
                            if (editedKey != "REMARK" && !editedKey.startsWith("TRAIT:")) {
                                // ব্যবহারকারী নিজে এডিট করলে আগের অনুমান মুছে নতুন হিসাব চালু হবে
                                nextDeduced.remove(editedKey)
                                nextResolved.add(editedKey)
                                nextResolved.remove("arithmetic")

                                if (current.sheetKind == ClassSheetKind.THREE_TERM_MARKS &&
                                    (editedKey.startsWith("T1_") || editedKey.startsWith("T2_") || editedKey.startsWith("T3_"))
                                ) {
                                    val termPrefix = editedKey.substringBefore('_')
                                    nextResolved.remove("arithmetic_${termPrefix.lowercase()}")
                                    listOf("${termPrefix}_CONT", "${termPrefix}_WR", "${termPrefix}_TOTAL").forEach { sib ->
                                        if (sib != editedKey && sib in nextDeduced) {
                                            nextMarks = nextMarks.toMutableMap().apply { remove(sib) }
                                            nextDeduced.remove(sib)
                                            nextResolved.remove(sib)
                                        }
                                    }
                                } else {
                                    // আগে থেকে স্বয়ংক্রিয় হিসাবকৃত CONT/GRAND থাকলে সেগুলো পুনরায় হিসাবের সুযোগ দিন
                                    if (editedKey != "CONT" && "CONT" in nextDeduced) {
                                        nextCont = null
                                        nextDeduced.remove("CONT")
                                        nextResolved.remove("CONT")
                                    }
                                    if (editedKey != "GRAND" && "GRAND" in nextDeduced) {
                                        nextGrand = null
                                        nextDeduced.remove("GRAND")
                                        nextResolved.remove("GRAND")
                                    }
                                    // যদি user CONT বা GRAND এডিট করেন এবং WR স্বয়ংক্রিয় অনুমান ছিল, তবে পুনরায় অনুমান করুন
                                    if ((editedKey == "CONT" || editedKey == "GRAND") && "WR" in nextDeduced) {
                                        nextMarks = nextMarks.toMutableMap().apply { remove("WR") }
                                        nextDeduced.remove("WR")
                                        nextResolved.remove("WR")
                                    }
                                    // মাসিক উপস্থিতিতে কোনো মাস এডিট করলে আগের অনুমিত মোট মুছে পুনরায় যোগ করুন
                                    if (current.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE &&
                                        editedKey in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS &&
                                        BlankSheetCatalog.MONTHLY_TOTAL_ID in nextDeduced
                                    ) {
                                        nextMarks = nextMarks.toMutableMap().apply { remove(BlankSheetCatalog.MONTHLY_TOTAL_ID) }
                                        nextDeduced.remove(BlankSheetCatalog.MONTHLY_TOTAL_ID)
                                        nextResolved.remove(BlankSheetCatalog.MONTHLY_TOTAL_ID)
                                    }
                                }
                            }
                        }

                        var nextUseScannedName = r.useScannedNameForExisting
                        if (verifyField == "toggle_use_scanned_name") {
                            nextUseScannedName = !nextUseScannedName
                        } else if (verifyField != null) {
                            nextResolved.add(verifyField)
                        }

                        val updatedRow = r.copy(
                            rollText = rollText ?: r.rollText,
                            name = name ?: r.name,
                            marksText = nextMarks,
                            sheetContinuousTotal = nextCont,
                            sheetGrandTotal = nextGrand,
                            remark = nextRemark,
                            traitValues = nextTraits,
                            resolvedFields = nextResolved,
                            deducedFields = nextDeduced,
                            useScannedNameForExisting = nextUseScannedName
                        )
                        if (editedKey != null) {
                            ScanConstraintSolver.reconcileInterdependencies(
                                row = updatedRow,
                                cls = current.cls,
                                subKey = current.subKey,
                                scope = current.scope,
                                sheetKind = current.sheetKind,
                                monthlyWorkingDays = current.monthlyWorkingDays,
                                hasRollColumn = current.hasRollColumn,
                                hasNameColumn = current.hasNameColumn
                            )
                        } else {
                            updatedRow
                        }
                    }
                }
                current.copy(rows = nextRows)
            }
        }
        previewLogDraft?.invoke()
    }

    fun addBlankScannedRow() {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                val maxRoll = current.rows.mapNotNull { fromBn(it.rollText.trim()).toIntOrNull() }.maxOrNull() ?: 0
                val newRow = ScannedStudentRow(
                    rollText = if (current.hasRollColumn) (maxRoll + 1).toString() else "",
                    name = "",
                    marksText = emptyMap()
                )
                current.copy(rows = current.rows + newRow)
            }
        }
    }

    fun removeScannedRow(rowId: String) {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                current.copy(rows = current.rows.filterNot { it.id == rowId })
            }
        }
    }

    fun markAllScannedIssuesVerified() {
        _aiState.update { st ->
            updateActiveClassSheet(st) { current ->
                val extraThreeTerm = (1..3).flatMap { t ->
                    listOf("T${t}_CONT", "T${t}_WR", "T${t}_TOTAL", "arithmetic_t$t")
                }
                val extraTraits = (1..3).flatMap { t ->
                    listOf("DAYS_$t", "PRES_$t", "ACT_$t", "DISC_$t", "COND_$t", "REM_$t")
                }
                val extraMonthly = BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS + BlankSheetCatalog.MONTHLY_TOTAL_ID
                val extraCustom = (0 until 15).map { "CUS_$it" }
                val baseVerifyKeys = setOf(
                    "roll", "name", "remark", "TB", "ACT", "LANG", "CT", "WR", "TOTAL", "CONT", "GRAND", "arithmetic"
                ) + extraThreeTerm + extraTraits + extraMonthly + extraCustom
                val nextRows = current.rows.map { r ->
                    val allKeys = r.aiIssues.keys + baseVerifyKeys
                    r.copy(resolvedFields = r.resolvedFields + allKeys)
                }
                current.copy(rows = nextRows)
            }
        }
    }

    fun dismissClassSheetPreview() {
        val cur = _aiState.value
        val activeGroup = cur.activeGroupKey?.let { gk -> cur.scannedGroups.find { it.groupKey == gk } }
        if (activeGroup?.isSaved == true) {
            hideSavedGroupPreview()
            return
        }
        _aiState.update { it.copy(classSheetResult = null, scannedGroups = emptyList(), activeGroupKey = null) }
    }

    private fun findExistingStudentIndex(list: List<Student>, cls: Int, roll: Int?, name: String): Int {
        if (roll != null && roll > 0) {
            val byRoll = list.indexOfFirst { it.cls == cls && it.roll == roll }
            if (byRoll >= 0) return byRoll
        }
        val normName = Repo.normalizeStudentNameForDup(name)
        if (normName.isNotEmpty()) {
            val byName = list.indexOfFirst { it.cls == cls && Repo.normalizeStudentNameForDup(it.name) == normName }
            if (byName >= 0) return byName
        }
        return -1
    }

    fun syncCustomFormToResultCard(recordId: String) {
        if (!ensureYearUnlockedForEdit()) return
        val record = CustomFormLocalStore.loadRecords(appContext).find { it.id == recordId } ?: run {
            showMessage("সংরক্ষিত ফর্মটি খুঁজে পাওয়া যায়নি")
            return
        }
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        val cls = record.cls.coerceIn(1, 20)
        val term = record.term
        if (term !in 1..3) {
            showMessage("রিজাল্ট কার্ডে নিতে হলে প্রান্তিক (১ম–৩য়) নির্ধারিত থাকতে হবে")
            return
        }
        if (!perm.canAccessClass(cls) || !perm.canEditAttendance) {
            showMessage("এই শ্রেণির রিজাল্ট কার্ডে উপস্থিতি আপডেটের অনুমতি আপনার নেই")
            return
        }

        val prevList = students.value
        val out = prevList.toMutableList()
        var updatedCount = 0

        record.rows.forEach { row ->
            val pos = when {
                !row.studentId.isNullOrBlank() -> out.indexOfFirst { it.id == row.studentId }.takeIf { it >= 0 }
                    ?: findExistingStudentIndex(out, cls, row.roll, row.name)
                else -> findExistingStudentIndex(out, cls, row.roll, row.name)
            }
            if (pos < 0) return@forEach

            val monthTotal = row.totalPresent ?: run {
                val monthNums = BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS
                    .mapNotNull { k -> fromBn(row.values[k].orEmpty()).toDoubleOrNull() }
                if (monthNums.isNotEmpty()) monthNums.sum().toInt() else null
            }
            val base = out[pos]
            val nextX = base.x.toMutableMap()
            var modified = false
            if (monthTotal != null) {
                nextX["PRES_$term"] = monthTotal.toString()
                modified = true
            }
            record.termWorkingDays?.takeIf { it > 0 }?.let { wd ->
                nextX["DAYS_$term"] = wd.toString()
                modified = true
            }
            if (!modified) return@forEach

            val candidate = base.copy(x = nextX)
            val safe = if (school.isAdmin(currentUserId)) {
                StudentAuditHelper.stampForSave(candidate = candidate, existing = base, canManageStudents = true)
            } else {
                sanitizeStudentForPermissions(candidate, base, perm)
            }
            if (safe != null && safe != base) {
                out[pos] = safe
                updatedCount++
            }
        }

        if (updatedCount == 0) {
            showMessage("রিজাল্ট কার্ডে মিলিয়ে আপডেট করার মতো কোনো শিক্ষার্থী পাওয়া যায়নি")
            return
        }

        viewModelScope.launch {
            cloudRepo.syncBatchStudents(school.id, prevList, out, deleteRemoved = false)
                .onSuccess {
                    recordStudentListDiff(school.id, prevList, out, ChangeLogSource.AI_IMPORT)
                    _savedCustomForms.value = CustomFormLocalStore.markSyncedToResultCard(appContext, record.id)
                    _selectedClass.value = cls
                    showMessage("রিজাল্ট কার্ডে (${termNameBn(term)}) ${bn(updatedCount.toString())} জন শিক্ষার্থীর উপস্থিতি আপডেট হয়েছে")
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun deleteCustomFormRecord(recordId: String) {
        _savedCustomForms.value = CustomFormLocalStore.deleteRecord(appContext, recordId)
        showMessage("সংরক্ষিত ফর্ম মুছে ফেলা হয়েছে")
    }

    fun commitScannedClassSheet(alsoSyncToResultCard: Boolean = false) {
        if (!ensureYearUnlockedForEdit()) return
        val stateSnapshot = _aiState.value
        val sheet = stateSnapshot.classSheetResult ?: return
        val school = activeSchool.value ?: return
        if (stateSnapshot.savingClassSheet) return
        val onlyNewCells = stateSnapshot.onlyImportNewCells
        val targetGroupKey = stateSnapshot.activeGroupKey
        val targetGroupPageIds = targetGroupKey?.let { gk ->
            stateSnapshot.scannedGroups.find { it.groupKey == gk }?.pageIds?.toSet()
        }

        val perm = school.permissionsFor(currentUserId)
        val cls = sheet.cls.coerceIn(1, 20)
        val term = sheet.term.coerceIn(1, 3)
        val subKey = sheet.subKey

        if (!perm.canAccessClass(cls)) {
            showMessage("এই শ্রেণিতে (${classNameBn(cls, settings.value)}) ডেটা সংরক্ষণের অনুমতি আপনার নেই")
            return
        }
        when (sheet.sheetKind) {
            ClassSheetKind.ATTENDANCE_TRAITS, ClassSheetKind.MONTHLY_ATTENDANCE -> {
                if (!perm.canEditAttendance) {
                    showMessage("উপস্থিতি ও গুণাবলি পরিবর্তনের অনুমতি আপনার নেই")
                    return
                }
            }
            ClassSheetKind.CUSTOM_FORM -> Unit
            else -> {
                if (!perm.canEditSubject(subKey)) {
                    showMessage("এই বিষয়ে নম্বর পরিবর্তনের অনুমতি আপনার নেই")
                    return
                }
            }
        }

        val selectedRows = sheet.rows.filter { it.selected }
        if (selectedRows.isEmpty()) {
            showMessage("সংরক্ষণের জন্য অন্তত একজন শিক্ষার্থী নির্বাচন করুন")
            return
        }

        val prevList = students.value
        val rollCounts = selectedRows.mapNotNull { fromBn(it.rollText.trim()).toIntOrNull() }.groupingBy { it }.eachCount()
        val duplicates = rollCounts.filterValues { it > 1 }.keys
        val hasHardError = selectedRows.any { row ->
            val rInt = fromBn(row.rollText.trim()).toIntOrNull()
            val matchedIdx = findExistingStudentIndex(prevList, cls, rInt, row.name)
            val hasDbName = matchedIdx >= 0 && prevList[matchedIdx].name.isNotBlank()
            validateScannedStudentRow(
                row = row,
                cls = cls,
                subKey = subKey,
                duplicateRolls = duplicates,
                hasExistingDbName = hasDbName,
                scope = sheet.scope,
                sheetKind = sheet.sheetKind,
                sharedWorkingDaysByTerm = sheet.sharedWorkingDaysByTerm,
                monthlyWorkingDays = sheet.monthlyWorkingDays,
                hasRollColumn = sheet.hasRollColumn,
                hasNameColumn = sheet.hasNameColumn
            ).hasHardError
        }
        if (hasHardError) {
            showMessage("লাল চিহ্নিত ত্রুটিপূর্ণ ঘরগুলো ঠিক করে আবার সংরক্ষণ করুন")
            return
        }

        if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE || sheet.sheetKind == ClassSheetKind.CUSTOM_FORM) {
            val discoveredKeys = linkedSetOf<String>()
            sheet.templateColumnIds.forEach { cid ->
                when {
                    cid in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS || cid == BlankSheetCatalog.MONTHLY_TOTAL_ID -> discoveredKeys.add(cid)
                    cid.startsWith("CUS:") -> discoveredKeys.add("CUS_" + cid.removePrefix("CUS:"))
                }
            }
            selectedRows.forEach { row ->
                row.marksText.keys.forEach { k ->
                    if (k in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS || k == BlankSheetCatalog.MONTHLY_TOTAL_ID || k.startsWith("CUS_")) {
                        discoveredKeys.add(k)
                    }
                }
            }
            if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE) {
                sheet.monthlyWorkingDays.keys.sorted().forEach { m ->
                    discoveredKeys.add(BlankSheetCatalog.monthColId(m))
                }
                if (discoveredKeys.any { it in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS }) {
                    discoveredKeys.add(BlankSheetCatalog.MONTHLY_TOTAL_ID)
                }
            }

            val monthCols = discoveredKeys
                .filter { it in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS }
                .sorted()
            val customCols = discoveredKeys
                .filter { it.startsWith("CUS_") }
                .sortedBy { it.removePrefix("CUS_").toIntOrNull() ?: Int.MAX_VALUE }
            val otherCols = discoveredKeys.filter {
                it !in BlankSheetCatalog.MONTHLY_ATTENDANCE_IDS &&
                    it != BlankSheetCatalog.MONTHLY_TOTAL_ID &&
                    !it.startsWith("CUS_")
            }

            val activeMonthWorkingDaysSum = monthCols.sumOf { mk ->
                val m = BlankSheetCatalog.monthFromColId(mk) ?: return@sumOf 0
                fromBn(sheet.monthlyWorkingDays[m].orEmpty()).toIntOrNull()?.takeIf { it > 0 } ?: 0
            }.takeIf { it > 0 }

            val savedCols = buildList {
                monthCols.forEach { mk ->
                    val m = BlankSheetCatalog.monthFromColId(mk) ?: return@forEach
                    val wd = fromBn(sheet.monthlyWorkingDays[m].orEmpty()).toIntOrNull()?.takeIf { it > 0 }
                    add(SavedFormColumn(id = mk, label = "${BlankSheetCatalog.MONTH_FULL_NAMES_BN[m - 1]} উপস্থিত", workingDays = wd))
                }
                if (BlankSheetCatalog.MONTHLY_TOTAL_ID in discoveredKeys) {
                    add(SavedFormColumn(id = BlankSheetCatalog.MONTHLY_TOTAL_ID, label = "মোট উপস্থিত", workingDays = activeMonthWorkingDaysSum))
                }
                customCols.forEach { ck ->
                    val idx = ck.removePrefix("CUS_").toIntOrNull()
                    val title = idx?.let { sheet.customColumnTitles.getOrNull(it) }?.takeIf { it.isNotBlank() }
                        ?: "কলাম ${(idx ?: 0) + 1}"
                    add(SavedFormColumn(id = ck, label = title))
                }
                otherCols.forEach { ok ->
                    add(SavedFormColumn(id = ok, label = ok))
                }
            }

            val out = prevList.toMutableList()
            var syncedStudentCount = 0

            val savedRows = selectedRows.mapIndexed { idx, row ->
                val rollNum = fromBn(row.rollText.trim()).toIntOrNull()?.takeIf { it > 0 }
                val matchedIdx = findExistingStudentIndex(out, cls, rollNum, row.name)
                val matched = if (matchedIdx >= 0) out[matchedIdx] else null

                val values = linkedMapOf<String, String>()
                row.marksText.forEach { (k, v) ->
                    if (v.isNotBlank()) values[k] = v.trim()
                }
                var computedTotal: Int? = fromBn(values[BlankSheetCatalog.MONTHLY_TOTAL_ID].orEmpty())
                    .toDoubleOrNull()?.let { kotlin.math.round(it).toInt() }
                if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE) {
                    val monthNums = monthCols.mapNotNull { mk ->
                        fromBn(values[mk].orEmpty()).toDoubleOrNull()
                    }
                    if (computedTotal == null && monthNums.isNotEmpty()) {
                        computedTotal = kotlin.math.round(monthNums.sum()).toInt()
                        values[BlankSheetCatalog.MONTHLY_TOTAL_ID] = computedTotal.toString()
                    }
                }
                if (row.remark.isNotBlank()) {
                    values["REMARK"] = row.remark.trim()
                }

                if (alsoSyncToResultCard && sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE && matched != null && matchedIdx >= 0 && perm.canEditAttendance) {
                    val nextX = matched.x.toMutableMap()
                    var mod = false
                    if (computedTotal != null && (!onlyNewCells || nextX["PRES_$term"].isNullOrBlank())) {
                        nextX["PRES_$term"] = computedTotal.toString()
                        mod = true
                    }
                    if (activeMonthWorkingDaysSum != null && (!onlyNewCells || nextX["DAYS_$term"].isNullOrBlank())) {
                        nextX["DAYS_$term"] = activeMonthWorkingDaysSum.toString()
                        mod = true
                    }
                    if (mod) {
                        val candidate = matched.copy(x = nextX)
                        val safe = if (school.isAdmin(currentUserId)) {
                            StudentAuditHelper.stampForSave(candidate = candidate, existing = matched, canManageStudents = true)
                        } else {
                            sanitizeStudentForPermissions(candidate, matched, perm)
                        }
                        if (safe != null && safe != matched) {
                            out[matchedIdx] = safe
                            syncedStudentCount++
                        }
                    }
                }

                val effectiveName = if (matched != null && matched.name.isNotBlank() && (onlyNewCells || !row.useScannedNameForExisting)) {
                    matched.name
                } else {
                    row.name.trim().ifBlank { matched?.name.orEmpty() }
                }

                SavedCustomFormRow(
                    rowKey = matched?.id ?: rollNum?.let { "roll_$it" } ?: "row_${idx + 1}",
                    studentId = matched?.id,
                    roll = rollNum ?: matched?.roll,
                    name = effectiveName,
                    values = values,
                    totalPresent = computedTotal
                )
            }

            val effectiveTerm = if (sheet.hideTermInHeader) -1 else term
            val recordTitle = sheet.sheetTitle.ifBlank {
                if (sheet.sheetKind == ClassSheetKind.MONTHLY_ATTENDANCE) "মাসিক উপস্থিতি" else "কাস্টম ফর্ম"
            }
            val rawRecord = SavedCustomFormRecord(
                id = "${cls}_${effectiveTerm}_${sheet.sheetKind.name}_${System.currentTimeMillis()}",
                cls = cls,
                term = effectiveTerm,
                titleBn = recordTitle,
                sheetKindName = sheet.sheetKind.name,
                columns = savedCols,
                termWorkingDays = activeMonthWorkingDaysSum,
                rows = savedRows,
                syncedToResultCardAtMs = if (alsoSyncToResultCard && syncedStudentCount > 0) System.currentTimeMillis() else null
            )
            val existingFormRecord = if (onlyNewCells) {
                _savedCustomForms.value.firstOrNull {
                    it.cls == cls && it.term == effectiveTerm && it.sheetKindName == sheet.sheetKind.name
                }
            } else null
            val mergedCustomResult = if (onlyNewCells && existingFormRecord != null) {
                ScannedSheetMergeHelper.mergeCustomFormRecordEmptyCellsOnly(existingFormRecord, rawRecord)
            } else null
            if (onlyNewCells && mergedCustomResult != null &&
                mergedCustomResult.newlyFilledCells == 0 &&
                mergedCustomResult.addedRows == 0 &&
                syncedStudentCount == 0
            ) {
                showMessage("নতুন কোনো ফাঁকা ঘর পাওয়া যায়নি (সব তথ্য আগেই সংরক্ষিত আছে)")
                return
            }
            val record = mergedCustomResult?.record ?: rawRecord

            _savedCustomForms.value = CustomFormLocalStore.upsertRecord(appContext, record)

            if (alsoSyncToResultCard && syncedStudentCount > 0) {
                _aiState.update { it.copy(savingClassSheet = true) }
                viewModelScope.launch {
                    cloudRepo.syncBatchStudents(school.id, prevList, out, deleteRemoved = false)
                        .onSuccess {
                            recordStudentListDiff(school.id, prevList, out, ChangeLogSource.AI_IMPORT)
                            _selectedClass.value = cls
                            val label = "$recordTitle (${bn(savedRows.size.toString())} জন)"
                            saveRawImportCopy(
                                source = RawImportSource.AI_SCAN,
                                labelBn = label,
                                rawText = RawImportBackupStore.serializeClassSheetRawText(sheet)
                            )
                            markConfirmedPagesForCurrentScan(
                                labelBn = label,
                                rowCount = savedRows.size,
                                sourceType = "AI_CLASS_SHEET",
                                explicitPageIds = targetGroupPageIds
                            )
                            val remainingUnsaved = completeCommittedGroupInState(
                                savedGroupKey = targetGroupKey,
                                savedSummaryBn = label
                            )
                            val extraGroupNote = if (remainingUnsaved > 0) {
                                " — বাকি ${bn(remainingUnsaved.toString())}টি গ্রুপ পরবর্তী প্রিভিউতে"
                            } else ""
                            showUndoableMessage(
                                msg = "আলাদা জমা ও রিজাল্ট কার্ডে (${bn(syncedStudentCount.toString())} জন) সংরক্ষিত হয়েছে$extraGroupNote",
                                snapshot = BatchCommitUndoSnapshot(
                                    schoolId = school.id,
                                    prevStudents = prevList,
                                    prevSettings = null,
                                    addedCustomFormRecordId = record.id
                                )
                            )
                        }
                        .onFailure { e ->
                            _aiState.update { it.copy(savingClassSheet = false) }
                            showMessage("ফর্ম আলাদা জমা হয়েছে, তবে রিজাল্ট কার্ড সিঙ্ক ব্যর্থ: ${friendlyFirestoreErrorMessage(e)}")
                        }
                }
            } else {
                val label = "$recordTitle (${bn(savedRows.size.toString())} জন)"
                saveRawImportCopy(
                    source = RawImportSource.AI_SCAN,
                    labelBn = label,
                    rawText = RawImportBackupStore.serializeClassSheetRawText(sheet)
                )
                markConfirmedPagesForCurrentScan(
                    labelBn = label,
                    rowCount = savedRows.size,
                    sourceType = "AI_CLASS_SHEET",
                    explicitPageIds = targetGroupPageIds
                )
                val remainingUnsaved = completeCommittedGroupInState(
                    savedGroupKey = targetGroupKey,
                    savedSummaryBn = label
                )
                val extraGroupNote = if (remainingUnsaved > 0) {
                    " — বাকি ${bn(remainingUnsaved.toString())}টি গ্রুপ পরবর্তী প্রিভিউতে"
                } else ""
                showUndoableMessage(
                    msg = "$recordTitle আলাদা জমা হয়েছে (${bn(savedRows.size.toString())} জন)$extraGroupNote — ফাঁকা ফর্মের 'জমা' থেকে দেখতে পারবেন",
                    snapshot = BatchCommitUndoSnapshot(
                        schoolId = school.id,
                        prevStudents = null,
                        prevSettings = null,
                        addedCustomFormRecordId = record.id
                    )
                )
            }
            return
        }

        val out = prevList.toMutableList()
        var addedCount = 0
        var updatedCount = 0
        var skippedNoPerm = 0

        selectedRows.forEach { row ->
            val roll = fromBn(row.rollText.trim()).toIntOrNull() ?: return@forEach
            val pos = out.indexOfFirst { it.cls == cls && it.roll == roll }
            if (pos < 0 && !perm.canManageStudents) {
                skippedNoPerm++
                return@forEach
            }
            val base = if (pos >= 0) out[pos] else createEmptyStudent(cls, roll)
            val mergeResult = ScannedSheetMergeHelper.applyScannedRowToStudent(
                base = base,
                isExistingStudent = pos >= 0,
                row = row,
                sheet = sheet,
                cls = cls,
                term = term,
                subKey = subKey,
                canManageStudents = perm.canManageStudents,
                canEditAttendance = perm.canEditAttendance,
                onlyFillEmptyCells = onlyNewCells
            )
            if (pos >= 0 && onlyNewCells && !mergeResult.changed) {
                return@forEach
            }
            val candidate = mergeResult.candidate
            val safe = if (school.isAdmin(currentUserId)) {
                StudentAuditHelper.stampForSave(
                    candidate = candidate,
                    existing = if (pos >= 0) base else null,
                    canManageStudents = true
                )
            } else {
                sanitizeStudentForPermissions(candidate, if (pos >= 0) base else null, perm)
            }
            if (safe != null) {
                if (pos >= 0) {
                    out[pos] = safe
                    updatedCount++
                } else {
                    out.add(safe)
                    addedCount++
                }
            }
        }

        val existingById = prevList.associateBy { it.id }
        val changedList = out.filter { s -> existingById[s.id] != s }
        if (changedList.isEmpty()) {
            showMessage(
                when {
                    skippedNoPerm > 0 -> "নতুন শিক্ষার্থী যোগ করার অনুমতি নেই (শুধু তালিকার শিক্ষার্থীদের তথ্য আপডেট হবে)"
                    onlyNewCells -> "নতুন কোনো ফাঁকা ঘর পাওয়া যায়নি (সব তথ্য আগেই সংরক্ষিত আছে)"
                    else -> "কোনো পরিবর্তিত ডেটা পাওয়া যায়নি"
                }
            )
            return
        }

        _aiState.update { it.copy(savingClassSheet = true) }
        viewModelScope.launch {
            cloudRepo.syncBatchStudents(school.id, prevList, out, deleteRemoved = false)
                .onSuccess {
                    recordStudentListDiff(school.id, prevList, out, ChangeLogSource.AI_IMPORT)
                    _selectedClass.value = cls
                    val totalConfirmedRows = addedCount + updatedCount
                    val label = "${classNameBn(cls, settings.value)} (${bn(totalConfirmedRows.toString())} জন)"
                    saveRawImportCopy(
                        source = RawImportSource.AI_SCAN,
                        labelBn = label,
                        rawText = RawImportBackupStore.serializeClassSheetRawText(sheet)
                    )
                    markConfirmedPagesForCurrentScan(
                        labelBn = label,
                        rowCount = totalConfirmedRows,
                        sourceType = "AI_CLASS_SHEET",
                        explicitPageIds = targetGroupPageIds
                    )
                    val remainingUnsaved = completeCommittedGroupInState(
                        savedGroupKey = targetGroupKey,
                        savedSummaryBn = label
                    )
                    val msg = buildString {
                        append("স্ক্যান ডেটা সংরক্ষিত: ")
                        if (addedCount > 0) append("নতুন ${bn(addedCount.toString())} জন")
                        if (addedCount > 0 && updatedCount > 0) append(", ")
                        if (updatedCount > 0) append("হালনাগাদ ${bn(updatedCount.toString())} জন")
                        if (skippedNoPerm > 0) append(" (${bn(skippedNoPerm.toString())} জন নতুন বাদ পড়েছে)")
                        if (remainingUnsaved > 0) append(" — বাকি ${bn(remainingUnsaved.toString())}টি গ্রুপ পরবর্তী প্রিভিউতে")
                    }
                    showUndoableMessage(
                        msg = msg,
                        snapshot = BatchCommitUndoSnapshot(
                            schoolId = school.id,
                            prevStudents = prevList,
                            prevSettings = null
                        )
                    )
                }
                .onFailure { e ->
                    _aiState.update { it.copy(savingClassSheet = false) }
                    showMessage(friendlyFirestoreErrorMessage(e))
                }
        }
    }

    fun applyExtractedMarksheet(ext: ExtractedMarksheet): Student {
        val perm = activePermissions.value
        val cls = (ext.student.cls ?: _selectedClass.value).coerceIn(1, 20)
        val roll = ext.student.roll?.takeIf { it > 0 }
            ?: AcademicYearEngine.nextNewAdmissionRoll(students.value.filter { it.cls == cls })

        val existing = students.value.find { it.cls == cls && it.roll == roll }
        if (!ensureYearUnlockedForEdit()) {
            return existing ?: createEmptyStudent(cls, roll)
        }
        if (!perm.canAccessClass(cls)) {
            showMessage("এই শ্রেণিতে (${classNameBn(cls, settings.value)}) নম্বর বা তথ্য সংরক্ষণের অনুমতি আপনার নেই")
            return existing ?: createEmptyStudent(cls, roll)
        }
        if (existing == null && !perm.canManageStudents) {
            showMessage("নতুন শিক্ষার্থী যোগ করার অনুমতি আপনার নেই")
            return createEmptyStudent(cls, roll)
        }
        val base = existing ?: createEmptyStudent(cls, roll)

        val nextM = base.m.toMutableMap()
        ext.marks.forEach { item ->
            val sub = item.key.substringBefore('_')
            if (perm.canEditSubject(sub)) {
                nextM[item.key] = item.value
            }
        }

        val t = ext.term.coerceIn(1, 3)
        val nextX = base.x.toMutableMap()
        if (perm.canEditAttendance) {
            ext.attendanceAndTraits.days?.takeIf { it.isNotBlank() }?.let { nextX["DAYS_$t"] = it }
            ext.attendanceAndTraits.present?.takeIf { it.isNotBlank() }?.let { nextX["PRES_$t"] = it }
            ext.attendanceAndTraits.act?.takeIf { it.isNotBlank() }?.let { nextX["ACT_$t"] = it }
            ext.attendanceAndTraits.disc?.takeIf { it.isNotBlank() }?.let { nextX["DISC_$t"] = it }
            ext.attendanceAndTraits.cond?.takeIf { it.isNotBlank() }?.let { nextX["COND_$t"] = it }
            ext.attendanceAndTraits.remark?.takeIf { it.isNotBlank() }?.let { nextX["REM_$t"] = it }
        }

        val updated = if (perm.canManageStudents) {
            base.copy(
                name = ext.student.name?.takeIf { it.isNotBlank() } ?: base.name,
                guardian = ext.student.guardian?.takeIf { it.isNotBlank() } ?: base.guardian,
                village = ext.student.village?.takeIf { it.isNotBlank() } ?: base.village,
                union = ext.student.union?.takeIf { it.isNotBlank() } ?: base.union,
                upazila = (ext.student.upazila?.takeIf { it.isNotBlank() } ?: base.upazila).ifBlank { DEFAULT_UPAZILA },
                district = (ext.student.district?.takeIf { it.isNotBlank() } ?: base.district).ifBlank { DEFAULT_DISTRICT },
                mobile = ext.student.mobile?.takeIf { it.isNotBlank() } ?: base.mobile,
                religion = ext.student.religion?.takeIf { it.isNotBlank() } ?: base.religion,
                m = nextM,
                x = nextX
            )
        } else {
            base.copy(m = nextM, x = nextX)
        }
        upsertStudent(updated)
        _selectedClass.value = cls
        markConfirmedPagesForCurrentScan(
            labelBn = "${updated.name.ifBlank { "রোল ${bn(roll.toString())}" }} (${classNameBn(cls, settings.value)})",
            rowCount = 1,
            sourceType = "AI_SINGLE_SHEET"
        )
        showMessage("${updated.name.ifBlank { "রোল ${bn(roll.toString())}" }} শিক্ষার্থীর অনুমোদিত তথ্য সংরক্ষিত হয়েছে")
        return updated
    }

    private fun completeCommittedGroupInState(
        savedGroupKey: String?,
        savedSummaryBn: String
    ): Int {
        var remainingUnsavedCount = 0
        var nextFocusPageId: String? = null
        _aiState.update { cur ->
            val baseGroups = if (cur.scannedGroups.isNotEmpty()) {
                cur.scannedGroups
            } else {
                cur.classSheetResult?.let { sheet ->
                    val gKey = savedGroupKey ?: MultiPageScanQueue.buildGroupKey(sheet)
                    val pageIds = cur.queuedPages.filter { it.extractedClassSheet != null }.map { it.id }
                        .ifEmpty { cur.queuedPages.map { it.id } }
                    val pageNums = pageIds.mapNotNull { pid ->
                        val idx = cur.queuedPages.indexOfFirst { it.id == pid }
                        if (idx >= 0) idx + 1 else null
                    }
                    listOf(
                        ScannedSheetGroup(
                            groupKey = gKey,
                            pageIds = pageIds,
                            pageNumbers = pageNums,
                            sheet = sheet
                        )
                    )
                }.orEmpty()
            }
            val resolvedKey = savedGroupKey ?: cur.activeGroupKey ?: baseGroups.firstOrNull()?.groupKey
            val updatedGroups = if (resolvedKey != null) {
                baseGroups.map { g ->
                    if (g.groupKey == resolvedKey) {
                        g.copy(
                            sheet = cur.classSheetResult ?: g.sheet,
                            isSaved = true,
                            savedSummaryBn = savedSummaryBn
                        )
                    } else g
                }
            } else {
                baseGroups
            }
            val unsaved = updatedGroups.filter { !it.isSaved }
            remainingUnsavedCount = unsaved.size
            val nextGroup = unsaved.firstOrNull()
            if (nextGroup != null) {
                nextFocusPageId = nextGroup.pageIds.firstOrNull()
                cur.copy(
                    savingClassSheet = false,
                    scannedGroups = updatedGroups,
                    activeGroupKey = nextGroup.groupKey,
                    classSheetResult = nextGroup.sheet
                )
            } else {
                cur.copy(
                    savingClassSheet = false,
                    classSheetResult = null,
                    scannedGroups = updatedGroups,
                    activeGroupKey = null
                )
            }
        }
        val focusId = nextFocusPageId
        if (focusId != null && _aiState.value.queuedPages.any { it.id == focusId }) {
            focusQueuedPage(focusId)
        }
        return remainingUnsavedCount
    }

    private fun markConfirmedPagesForCurrentScan(
        labelBn: String,
        rowCount: Int,
        sourceType: String,
        explicitPageIds: Set<String>? = null
    ) {
        val st = _aiState.value
        val queue = st.queuedPages
        if (queue.isEmpty()) return
        val targetIds = explicitPageIds?.takeIf { it.isNotEmpty() }
            ?: queue.filter { it.status == QueuedPageStatus.DONE }.map { it.id }.toSet()
                .ifEmpty {
                    listOfNotNull(st.activePageId ?: queue.firstOrNull()?.id).toSet()
                }
        if (targetIds.isEmpty()) return

        _aiState.update { cur ->
            cur.copy(
                queuedPages = cur.queuedPages.map { p ->
                    if (p.id in targetIds) {
                        p.copy(isConfirmedAdded = true, confirmedNote = labelBn)
                    } else p
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val hashes = queue.filter { it.id in targetIds }.mapNotNull { page ->
                page.imageHash?.takeIf { it.isNotBlank() }
                    ?: ConfirmedImageStore.computeFileHash(page.originalCachePath)
            }
            if (hashes.isNotEmpty()) {
                ConfirmedImageStore.markConfirmed(
                    context = appContext,
                    hashes = hashes,
                    labelBn = labelBn,
                    rowCount = rowCount,
                    sourceType = sourceType
                )
            }
        }
    }

    fun toggleQueuedPageConfirmed(pageId: String) {
        val page = _aiState.value.queuedPages.find { it.id == pageId } ?: return
        val nextConfirmed = !page.isConfirmedAdded
        val note = if (nextConfirmed) {
            page.confirmedNote ?: if (page.scannedRowCount > 0) "${bn(page.scannedRowCount.toString())} জন যুক্ত" else "ম্যানুয়ালি যুক্ত"
        } else null
        _aiState.update { cur ->
            cur.copy(
                queuedPages = cur.queuedPages.map { p ->
                    if (p.id == pageId) {
                        p.copy(isConfirmedAdded = nextConfirmed, confirmedNote = note)
                    } else p
                }
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val hash = page.imageHash?.takeIf { it.isNotBlank() }
                ?: ConfirmedImageStore.computeFileHash(page.originalCachePath)
            if (!hash.isNullOrBlank()) {
                if (nextConfirmed) {
                    ConfirmedImageStore.markConfirmed(
                        context = appContext,
                        hashes = listOf(hash),
                        labelBn = note ?: "ম্যানুয়ালি যুক্ত",
                        rowCount = page.scannedRowCount,
                        sourceType = "MANUAL"
                    )
                } else {
                    ConfirmedImageStore.unmarkConfirmed(appContext, hash)
                }
            }
        }
    }

    private fun applyDiscoveredModels(fetched: List<DiscoveredGeminiModel>) {
        if (fetched.isEmpty()) return
        val prevIds = _geminiAvailableModels.value.map { it.id }.toSet()
        val newlyDetected = if (prevIds.isNotEmpty()) {
            fetched.map { it.id }.filter { it !in prevIds }.toSet()
        } else {
            emptySet()
        }
        if (newlyDetected.isNotEmpty()) {
            _geminiNewModelIds.value = _geminiNewModelIds.value + newlyDetected
        }
        _geminiAvailableModels.value = fetched
        GeminiApiConfig.saveCachedModels(appContext, fetched)
    }

    fun refreshGeminiModels(rawApiKey: String? = null, silent: Boolean = false) {
        if (_geminiRefreshingModels.value) return
        val keyToUse = GeminiApiConfig.normalizeApiKey(rawApiKey ?: _geminiApiKey.value)
        if (keyToUse.isBlank()) {
            if (!silent) {
                _geminiModelsError.value = "লাইভ মডেল লোড করতে আগে Gemini API Key লিখুন।"
            }
            return
        }
        _geminiRefreshingModels.value = true
        if (!silent) _geminiModelsError.value = null
        viewModelScope.launch {
            DirectGeminiAiRepository.fetchModelsOnly(keyToUse)
                .onSuccess { fetched ->
                    _geminiModelsError.value = null
                    applyDiscoveredModels(fetched)
                    if (!silent) {
                        showMessage("${bn(fetched.size.toString())}টি লাইভ মডেল লোড হয়েছে — তালিকা থেকে পছন্দের ৩টি মডেল বাছুন")
                    }
                }
                .onFailure { e ->
                    if (!silent) {
                        _geminiModelsError.value = e.message ?: "লাইভ মডেল তালিকা লোড করা যায়নি।"
                    }
                }
            _geminiRefreshingModels.value = false
        }
    }

    fun removeCustomGeminiModel(modelId: String) {
        val clean = modelId.trim().removePrefix("models/").trim()
        _geminiCustomModels.value = GeminiApiConfig.removeCustomModel(appContext, clean)
        val remaining = _geminiOrderedModels.value.filter { it != clean }
        if (remaining != _geminiOrderedModels.value) {
            _geminiOrderedModels.value = GeminiApiConfig.saveOrderedModels(appContext, remaining)
            directAiRepository.clearCooldowns()
        }
    }

    fun toggleOrderedGeminiModel(rawModelId: String) {
        val cachedIds = _geminiAvailableModels.value.map { it.id }.toSet()
        val clean = rawModelId.trim().removePrefix("models/").trim()
        val (next, changed) = GeminiApiConfig.toggleOrderedModel(
            current = _geminiOrderedModels.value,
            rawModelId = clean,
            cachedIds = cachedIds + clean
        )
        if (!changed) {
            if (_geminiOrderedModels.value.size >= GeminiApiConfig.MAX_ORDERED_MODELS) {
                showMessage("সর্বোচ্চ ৩টি মডেল নির্বাচন করা যায় — আগে একটি সরান বা ক্রমের স্লটে পরিবর্তন করুন")
            }
            return
        }
        _geminiOrderedModels.value = GeminiApiConfig.saveOrderedModels(appContext, next)
        directAiRepository.clearCooldowns()
    }

    fun setOrderedGeminiModelSlot(slotIndex: Int, rawModelId: String?) {
        val cachedIds = _geminiAvailableModels.value.map { it.id }.toSet()
        val cleanNew = rawModelId?.trim()?.removePrefix("models/")?.trim().orEmpty()
        if (cleanNew.isNotBlank() && cleanNew !in cachedIds) {
            GeminiApiConfig.rememberCustomModel(appContext, cleanNew)
        }
        val updated = GeminiApiConfig.assignOrderedModelSlot(
            current = _geminiOrderedModels.value,
            slotIndex = slotIndex,
            rawModelId = cleanNew.ifBlank { null },
            cachedIds = if (cleanNew.isNotBlank()) cachedIds + cleanNew else cachedIds
        )
        _geminiOrderedModels.value = GeminiApiConfig.saveOrderedModels(appContext, updated)
        _geminiCustomModels.value = GeminiApiConfig.getCustomModels(appContext)
        directAiRepository.clearCooldowns()
    }

    fun moveOrderedGeminiModel(index: Int, delta: Int) {
        val reordered = GeminiApiConfig.moveOrderedModelSlot(_geminiOrderedModels.value, index, delta)
        if (reordered != _geminiOrderedModels.value) {
            _geminiOrderedModels.value = GeminiApiConfig.saveOrderedModels(appContext, reordered)
            directAiRepository.clearCooldowns()
        }
    }

    fun setGeminiModelRpmLimit(modelId: String, newLimit: Int?) {
        val eff = GeminiQuotaTracker.setCustomRpmLimit(appContext, modelId, newLimit)
        val def = GeminiQuotaTracker.defaultRpmLimitForModel(modelId)
        if (newLimit == null || eff == def) {
            showMessage("$modelId-এর মিনিট সীমা ডিফল্ট (${bn(def.toString())}/মি.)-এ ফিরেছে")
        } else {
            showMessage("$modelId-এর মিনিট সীমা ${bn(eff.toString())}/মি. সেট করা হয়েছে")
        }
    }

    fun setGeminiScanDelaySeconds(seconds: Int) {
        val saved = GeminiQuotaTracker.setScanDelaySeconds(appContext, seconds)
        showMessage("একাধিক ছবির মাঝে ${bn(saved.toString())} সেকেন্ড বিরতি সেট করা হয়েছে")
    }

    fun addCustomGeminiModel(rawModelId: String) {
        val clean = rawModelId.trim().removePrefix("models/").trim()
        if (clean.isBlank()) return
        if (GeminiApiConfig.isExcludedModelId(clean)) {
            showMessage("এই মডেলটি টেক্সট/ছবি বিশ্লেষণের জন্য উপযুক্ত নয়")
            return
        }
        _geminiCustomModels.value = GeminiApiConfig.rememberCustomModel(appContext, clean)
        val cur = _geminiOrderedModels.value
        if (clean !in cur) {
            if (cur.size < GeminiApiConfig.MAX_ORDERED_MODELS) {
                _geminiOrderedModels.value = GeminiApiConfig.saveOrderedModels(appContext, cur + clean)
                directAiRepository.clearCooldowns()
                showMessage("$clean মডেলটি ক্রম ${bn((cur.size + 1).toString())}-এ যুক্ত হয়েছে")
            } else {
                showMessage("$clean কাস্টম তালিকায় যুক্ত হয়েছে; ৩টি স্লট পূর্ণ থাকায় স্লটে ট্যাপ করে বসান")
            }
        }
    }

    fun saveGeminiApiKey(rawApiKey: String) {
        val savedKey = GeminiApiConfig.saveApiKey(appContext, rawApiKey)
        directAiRepository.clearCooldowns()
        _geminiApiKey.value = savedKey
        _geminiTestStatus.value = null
        _geminiTestSuccess.value = null
        showMessage(
            if (savedKey.isNotBlank()) "Gemini API Key সংরক্ষিত হয়েছে"
            else "API Key খালি আছে"
        )
    }

    fun saveGeminiConfig(rawApiKey: String, orderedModels: List<String> = _geminiOrderedModels.value) {
        GeminiApiConfig.saveConfig(appContext, rawApiKey, orderedModels)
        val savedKey = GeminiApiConfig.getApiKey(appContext)
        val savedOrdered = GeminiApiConfig.getOrderedModels(appContext)
        directAiRepository.clearCooldowns()
        _geminiApiKey.value = savedKey
        _geminiOrderedModels.value = savedOrdered
        _geminiCustomModels.value = GeminiApiConfig.getCustomModels(appContext)
        _geminiTestStatus.value = null
        _geminiTestSuccess.value = null
        showMessage(
            when {
                savedKey.isBlank() -> "API Key দিন এবং পছন্দের ৩টি মডেল নির্বাচন করুন"
                savedOrdered.isEmpty() -> "API Key সংরক্ষিত হয়েছে; এবার লাইভ মডেল থেকে পছন্দের ৩টি মডেল বাছুন"
                else -> "API Key ও ${bn(savedOrdered.size.toString())}টি মডেলের ক্রম সংরক্ষিত হয়েছে"
            }
        )
    }

    fun clearGeminiApiKey() {
        GeminiApiConfig.clearApiKey(appContext)
        directAiRepository.clearCooldowns()
        _geminiApiKey.value = ""
        _geminiAvailableModels.value = emptyList()
        _geminiNewModelIds.value = emptySet()
        _geminiModelsError.value = null
        _geminiTestStatus.value = null
        _geminiTestSuccess.value = null
        showMessage("Gemini API Key মুছে ফেলা হয়েছে")
    }

    fun testGeminiConnection(rawApiKey: String) {
        if (_geminiTesting.value) return
        val cleanKey = GeminiApiConfig.normalizeApiKey(rawApiKey)
        if (cleanKey.isBlank()) {
            _geminiTestSuccess.value = false
            _geminiTestStatus.value = "পরীক্ষার জন্য আপনার Gemini API Key লিখুন।"
            return
        }
        val firstOrdered = _geminiOrderedModels.value.firstOrNull().orEmpty()
        directAiRepository.clearCooldowns()
        _geminiTesting.value = true
        _geminiTestStatus.value = null
        _geminiTestSuccess.value = null
        _geminiModelsError.value = null
        viewModelScope.launch {
            val result = DirectGeminiAiRepository.testConnectionAndListModels(cleanKey, firstOrdered)
            _geminiTestSuccess.value = result.ok
            _geminiTestStatus.value = result.message
            if (result.availableModels.isNotEmpty()) {
                applyDiscoveredModels(result.availableModels)
            }
            if (result.ok || result.availableModels.isNotEmpty()) {
                GeminiApiConfig.saveApiKey(appContext, cleanKey)
                _geminiApiKey.value = cleanKey
            }
            _geminiTesting.value = false
        }
    }

    fun draftRemark(student: Student, term: Int, onResult: (String) -> Unit) {
        if (_draftingRemarkTerm.value != null) return
        _draftingRemarkTerm.value = term
        viewModelScope.launch {
            try {
                val res = aiRepository.draftRemark(buildStudentAiContext(student), term)
                onResult(res.remark)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage("খসড়া তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
            } finally {
                _draftingRemarkTerm.value = null
            }
        }
    }

    suspend fun resolveSheetTemplateRemote(templateId: String): BlankSheetQrMeta? {
        val schoolId = activeSchool.value?.id?.takeIf { it.isNotBlank() } ?: return null
        val tid = templateId.trim().uppercase().takeIf { it.length >= 6 } ?: return null
        return cloudRepo.fetchSheetTemplate(schoolId, tid).getOrNull()?.also { fetched ->
            withContext(Dispatchers.IO) { sheetTemplateCache.put(fetched) }
        }
    }

    // ---------- Birth Registration Certificate Scanner ----------

    fun openBirthCertScanner() {
        if (!ensureYearUnlockedForEdit()) return
        if (!activePermissions.value.canManageStudents) {
            showMessage("নতুন শিক্ষার্থী যোগ বা স্ক্যান করার অনুমতি আপনার নেই")
            return
        }
        birthCertOriginalBitmap = null
        birthCertMasterBitmap = null
        _birthCertSurveyFillMode.value = false
        _birthCertScanState.value = BirthCertScanModalState(isOpen = true)
    }

    fun openBirthCertScannerForSurvey() {
        birthCertOriginalBitmap = null
        birthCertMasterBitmap = null
        _birthCertSurveyFillMode.value = true
        _birthCertScanState.value = BirthCertScanModalState(isOpen = true)
    }

    fun closeBirthCertScanner() {
        birthCertLoadJob?.cancel()
        birthCertScanJob?.cancel()
        birthCertOriginalBitmap = null
        birthCertMasterBitmap = null
        _birthCertSurveyFillMode.value = false
        _birthCertScanState.value = BirthCertScanModalState()
    }

    fun clearBirthCertError() {
        _birthCertScanState.update { it.copy(error = null) }
    }

    fun clearBirthCertImage() {
        birthCertLoadJob?.cancel()
        birthCertScanJob?.cancel()
        birthCertOriginalBitmap = null
        birthCertMasterBitmap = null
        _birthCertScanState.update {
            it.copy(
                selectedBitmap = null,
                cropSourceBitmap = null,
                originalCropBitmap = null,
                needsInitialGalleryCrop = false,
                filterMode = VisionFilterMode.DOCUMENT_CLEAN,
                autoCleaned = false,
                hasOriginalBackup = false,
                preparedStats = null,
                loadingImage = false,
                scanning = false,
                error = null,
                extracted = null,
                isDarkThemeDetected = false,
                imageHash = null,
                isConfirmedAdded = false,
                confirmedNote = null
            )
        }
    }

    fun loadBirthCertImage(
        uri: Uri,
        autoScanAfterLoad: Boolean = false,
        fromDocumentScanner: Boolean = false
    ) {
        birthCertLoadJob?.cancel()
        birthCertScanJob?.cancel()
        _birthCertScanState.update {
            it.copy(
                loadingImage = true,
                scanning = false,
                needsInitialGalleryCrop = false,
                error = null,
                extracted = null
            )
        }
        birthCertLoadJob = viewModelScope.launch {
            try {
                val (decoded, imgHash, priorConfirmed) = withContext(Dispatchers.IO) {
                    val bmp = VisionImageOptimizer.decodeUriBitmap(appContext, uri, 2200)
                    val hash = ConfirmedImageStore.computeUriHash(appContext, uri)
                        ?: bmp?.let { ConfirmedImageStore.computeBitmapHash(it) }
                    val rec = ConfirmedImageStore.getRecord(appContext, hash)
                    Triple(bmp, hash, rec)
                }
                if (decoded == null) {
                    _birthCertScanState.update {
                        it.copy(
                            loadingImage = false,
                            error = "ছবিটি পড়া যায়নি — স্পষ্ট ছবি বা স্ক্রিনশট নির্বাচন করে আবার চেষ্টা করুন।"
                        )
                    }
                    return@launch
                }
                val (masterBmp, isDark, initialFilter, didAutoTransform, autoCleaned, dispBmp, cropPrev, origPrev, stats) =
                    withContext(Dispatchers.Default) {
                        val dark = BirthCertPreprocessor.isDarkThemeImage(decoded)
                        val autoPrepared = if (!fromDocumentScanner && !dark) {
                            VisionImageOptimizer.autoStraightenAndCrop(decoded)
                        } else null
                        val master = autoPrepared?.bitmap ?: decoded
                        val didAuto = (autoPrepared?.anyAutoTransformApplied == true) && (master !== decoded)
                        val cleanedFlag = fromDocumentScanner || didAuto
                        val filter = if (dark || fromDocumentScanner) VisionFilterMode.ORIGINAL else VisionFilterMode.DOCUMENT_CLEAN
                        val disp = VisionImageOptimizer.buildFilteredBitmap(master, filter, 2048)
                        val cropSrc = VisionImageOptimizer.scaleDownIfNeeded(master, 2048)
                        val origSrc = VisionImageOptimizer.scaleDownIfNeeded(decoded, 2048)
                        val st = VisionImageOptimizer.computeStatsOnly(master, filter)
                        Tuple9Compat(master, dark, filter, didAuto, cleanedFlag, disp, cropSrc, origSrc, st)
                    }

                birthCertOriginalBitmap = decoded
                birthCertMasterBitmap = masterBmp
                _birthCertScanState.update {
                    it.copy(
                        loadingImage = false,
                        selectedBitmap = dispBmp,
                        cropSourceBitmap = cropPrev,
                        originalCropBitmap = origPrev,
                        needsInitialGalleryCrop = !fromDocumentScanner,
                        filterMode = initialFilter,
                        autoCleaned = autoCleaned,
                        hasOriginalBackup = didAutoTransform,
                        preparedStats = stats,
                        isDarkThemeDetected = isDark,
                        imageHash = imgHash,
                        isConfirmedAdded = priorConfirmed != null,
                        confirmedNote = priorConfirmed?.labelBn,
                        error = null
                    )
                }
                if (autoScanAfterLoad && isGeminiConfigured.value) {
                    scanBirthCertWithAi()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _birthCertScanState.update {
                    it.copy(
                        loadingImage = false,
                        error = t.message ?: "ছবি লোড করা যায়নি"
                    )
                }
            }
        }
    }

    private data class Tuple9Compat<A, B, C, D, E, F, G, H, I>(
        val a: A,
        val b: B,
        val c: C,
        val d: D,
        val e: E,
        val f: F,
        val g: G,
        val h: H,
        val i: I
    )

    fun dismissBirthCertInitialCrop() {
        _birthCertScanState.update { it.copy(needsInitialGalleryCrop = false) }
    }

    fun applyBirthCertInitialQuadEdit(
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) {
        val origSource = birthCertOriginalBitmap?.takeIf { !it.isRecycled }
            ?: birthCertMasterBitmap?.takeIf { !it.isRecycled }
            ?: _birthCertScanState.value.selectedBitmap?.takeIf { !it.isRecycled }
            ?: run {
                dismissBirthCertInitialCrop()
                return
            }
        if (_birthCertScanState.value.loadingImage || _birthCertScanState.value.scanning) return
        val didGeometryChange = rotate90Steps % 4 != 0 ||
            kotlin.math.abs(straightenDegrees) > 0.1f ||
            !cropQuad.isFullFrame
        _birthCertScanState.update { it.copy(needsInitialGalleryCrop = false, filterMode = filterMode, error = null) }
        viewModelScope.launch {
            try {
                val (transformedMaster, dispBmp, cropPrev, stats) = withContext(Dispatchers.Default) {
                    val transformed = VisionImageOptimizer.transformQuadBitmap(
                        src = origSource,
                        rotate90Steps = rotate90Steps,
                        straightenDegrees = straightenDegrees,
                        cropQuad = cropQuad
                    )
                    val disp = VisionImageOptimizer.buildFilteredBitmap(transformed, filterMode, 2048)
                    val cropSrc = VisionImageOptimizer.scaleDownIfNeeded(transformed, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(transformed, filterMode)
                    Tuple4Compat(transformed, disp, cropSrc, st)
                }
                birthCertMasterBitmap = transformedMaster
                _birthCertScanState.update {
                    it.copy(
                        selectedBitmap = dispBmp,
                        cropSourceBitmap = cropPrev,
                        filterMode = filterMode,
                        preparedStats = stats,
                        hasOriginalBackup = didGeometryChange,
                        autoCleaned = didGeometryChange,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _birthCertScanState.update { it.copy(error = "ছবি ক্রপ বা সোজা করা যায়নি") }
            }
        }
    }

    fun setBirthCertFilterMode(mode: VisionFilterMode) {
        if (_birthCertScanState.value.loadingImage || _birthCertScanState.value.scanning) return
        val master = birthCertMasterBitmap?.takeIf { !it.isRecycled }
            ?: _birthCertScanState.value.selectedBitmap?.takeIf { !it.isRecycled }
            ?: return
        _birthCertScanState.update { it.copy(filterMode = mode, error = null) }
        viewModelScope.launch {
            try {
                val (dispBmp, stats) = withContext(Dispatchers.Default) {
                    val disp = VisionImageOptimizer.buildFilteredBitmap(master, mode, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(master, mode)
                    disp to st
                }
                _birthCertScanState.update { cur ->
                    if (cur.filterMode == mode) {
                        cur.copy(selectedBitmap = dispBmp, preparedStats = stats)
                    } else cur
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _birthCertScanState.update { it.copy(error = "ফিল্টার পরিবর্তন করা যায়নি") }
            }
        }
    }

    fun rotateBirthCertImage90() {
        val currentMaster = birthCertMasterBitmap?.takeIf { !it.isRecycled }
            ?: _birthCertScanState.value.selectedBitmap?.takeIf { !it.isRecycled }
            ?: return
        if (_birthCertScanState.value.loadingImage || _birthCertScanState.value.scanning) return
        val filterMode = _birthCertScanState.value.filterMode
        viewModelScope.launch {
            try {
                val (rotatedMaster, dispBmp, cropPrev, stats) = withContext(Dispatchers.Default) {
                    val r = VisionImageOptimizer.rotate90Clockwise(currentMaster)
                    val disp = VisionImageOptimizer.buildFilteredBitmap(r, filterMode, 2048)
                    val cropSrc = VisionImageOptimizer.scaleDownIfNeeded(r, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(r, filterMode)
                    Tuple4Compat(r, disp, cropSrc, st)
                }
                birthCertMasterBitmap = rotatedMaster
                _birthCertScanState.update {
                    it.copy(
                        selectedBitmap = dispBmp,
                        cropSourceBitmap = cropPrev,
                        preparedStats = stats,
                        hasOriginalBackup = true,
                        autoCleaned = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _birthCertScanState.update { it.copy(error = "ছবি ঘোরানো যায়নি") }
            }
        }
    }

    fun applyBirthCertQuadEdit(
        rotate90Steps: Int,
        straightenDegrees: Float,
        cropQuad: NormalizedCropQuad,
        filterMode: VisionFilterMode
    ) {
        val currentMaster = birthCertMasterBitmap?.takeIf { !it.isRecycled }
            ?: _birthCertScanState.value.selectedBitmap?.takeIf { !it.isRecycled }
            ?: return
        if (_birthCertScanState.value.loadingImage || _birthCertScanState.value.scanning) return
        _birthCertScanState.update { it.copy(filterMode = filterMode, error = null) }
        viewModelScope.launch {
            try {
                val (transformedMaster, dispBmp, cropPrev, stats) = withContext(Dispatchers.Default) {
                    val transformed = VisionImageOptimizer.transformQuadBitmap(
                        src = currentMaster,
                        rotate90Steps = rotate90Steps,
                        straightenDegrees = straightenDegrees,
                        cropQuad = cropQuad
                    )
                    val disp = VisionImageOptimizer.buildFilteredBitmap(transformed, filterMode, 2048)
                    val cropSrc = VisionImageOptimizer.scaleDownIfNeeded(transformed, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(transformed, filterMode)
                    Tuple4Compat(transformed, disp, cropSrc, st)
                }
                birthCertMasterBitmap = transformedMaster
                _birthCertScanState.update {
                    it.copy(
                        selectedBitmap = dispBmp,
                        cropSourceBitmap = cropPrev,
                        filterMode = filterMode,
                        preparedStats = stats,
                        hasOriginalBackup = true,
                        autoCleaned = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _birthCertScanState.update { it.copy(error = "ছবি ক্রপ বা সোজা করা যায়নি") }
            }
        }
    }

    fun restoreOriginalBirthCertImage() {
        val orig = birthCertOriginalBitmap?.takeIf { !it.isRecycled } ?: return
        if (_birthCertScanState.value.loadingImage || _birthCertScanState.value.scanning) return
        viewModelScope.launch {
            try {
                val (isDark, resetFilter, dispBmp, cropPrev, stats) = withContext(Dispatchers.Default) {
                    val dark = BirthCertPreprocessor.isDarkThemeImage(orig)
                    val filter = if (dark) VisionFilterMode.ORIGINAL else VisionFilterMode.DOCUMENT_CLEAN
                    val disp = VisionImageOptimizer.buildFilteredBitmap(orig, filter, 2048)
                    val cropSrc = VisionImageOptimizer.scaleDownIfNeeded(orig, 2048)
                    val st = VisionImageOptimizer.computeStatsOnly(orig, filter)
                    Tuple5Compat(dark, filter, disp, cropSrc, st)
                }
                birthCertMasterBitmap = orig
                _birthCertScanState.update {
                    it.copy(
                        selectedBitmap = dispBmp,
                        cropSourceBitmap = cropPrev,
                        originalCropBitmap = cropPrev,
                        needsInitialGalleryCrop = false,
                        filterMode = resetFilter,
                        isDarkThemeDetected = isDark,
                        preparedStats = stats,
                        hasOriginalBackup = false,
                        autoCleaned = false,
                        error = null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                _birthCertScanState.update { it.copy(error = "আসল ছবি পুনরুদ্ধার করা যায়নি") }
            }
        }
    }

    private data class Tuple5Compat<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E
    )

    fun scanBirthCertWithAi(hintNote: String = "") {
        val stateSnap = _birthCertScanState.value
        val scanBmp = birthCertMasterBitmap ?: stateSnap.selectedBitmap ?: run {
            _birthCertScanState.update { it.copy(error = "আগে জন্ম নিবন্ধন সনদের ছবি তুলুন বা নির্বাচন করুন।") }
            return
        }
        if (stateSnap.scanning) return
        birthCertScanJob?.cancel()
        _birthCertScanState.update { it.copy(scanning = true, error = null) }
        birthCertScanJob = viewModelScope.launch {
            try {
                val res = aiRepository.analyzeBirthCertificateImage(
                    bitmap = scanBmp,
                    hintNote = hintNote,
                    filterMode = stateSnap.filterMode
                )
                _birthCertScanState.update {
                    it.copy(
                        scanning = false,
                        extracted = res,
                        isDarkThemeDetected = it.isDarkThemeDetected || res.darkThemeDetected,
                        error = if (!res.hasAnyCoreData) {
                            "ছবি থেকে জন্ম নিবন্ধনের তথ্য স্পষ্টভাবে পড়া যায়নি। ছবি ঘুরিয়ে বা ক্রপ করে আবার চেষ্টা করুন।"
                        } else null
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (t: Throwable) {
                _birthCertScanState.update {
                    it.copy(
                        scanning = false,
                        error = t.message ?: "জন্ম নিবন্ধন সনদ স্ক্যান করা যায়নি।"
                    )
                }
            }
        }
    }

    fun parseBirthCertTextOffline(rawText: String) {
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            _birthCertScanState.update { it.copy(error = "পেস্ট করার মতো কোনো টেক্সট পাওয়া যায়নি।") }
            return
        }
        val parsed = BirthCertOfflineTextParser.parse(clean)
        _birthCertScanState.update {
            it.copy(
                extracted = parsed,
                error = if (!parsed.hasAnyCoreData) {
                    "টেক্সট থেকে জন্ম নিবন্ধন তথ্য শনাক্ত হয়নি — নিচের ঘরে হাতে সম্পাদনা করতে পারেন।"
                } else null
            )
        }
    }

    fun saveBirthCertStudent(
        edited: ExtractedBirthCertificate,
        cls: Int,
        roll: Int,
        religion: String,
        mobile: String,
        updateExistingStudentId: String?,
        extras: com.kgps.result.ai.BirthCertManualExtras = com.kgps.result.ai.BirthCertManualExtras(),
        onSaved: () -> Unit = {}
    ) {
        if (!ensureYearUnlockedForEdit()) return
        val school = activeSchool.value ?: return
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents) {
            showMessage("শিক্ষার্থী যোগ বা সম্পাদনার অনুমতি আপনার নেই")
            return
        }
        BirthCertPostProcessor.validateClassRollRule(cls, roll)?.let { msg ->
            _birthCertScanState.update { it.copy(error = msg) }
            showMessage(msg)
            return
        }
        if (!perm.canAccessClass(cls)) {
            val msg = "নির্বাচিত শ্রেণিতে শিক্ষার্থী যোগ করার অনুমতি আপনার নেই"
            _birthCertScanState.update { it.copy(error = msg) }
            showMessage(msg)
            return
        }
        if (edited.nameBn.isBlank() && edited.nameEn.isBlank()) {
            val msg = "কমপক্ষে শিক্ষার্থীর নাম দিন"
            _birthCertScanState.update { it.copy(error = msg) }
            return
        }

        val existingTarget = updateExistingStudentId?.let { id ->
            students.value.find { it.id == id }
        }
        val plan = BirthCertPostProcessor.buildStudentSavePlan(
            extracted = edited,
            cls = cls,
            roll = roll,
            religion = religion,
            mobile = mobile,
            existingTarget = existingTarget,
            settings = settings.value,
            isAdmin = school.isAdmin(currentUserId),
            extras = extras
        )
        val candidateStudent = if (existingTarget == null && !plan.student.x.containsKey(X_KEY_PROMO_STATUS)) {
            plan.student.copy(x = plan.student.x + (X_KEY_PROMO_STATUS to PROMO_STATUS_NEW))
        } else {
            plan.student
        }
        val safeStudent = sanitizeStudentForPermissions(candidateStudent, existingTarget, perm)
        if (safeStudent == null) {
            showMessage("এই শ্রেণিতে শিক্ষার্থী সংরক্ষণের অনুমতি আপনার নেই")
            return
        }

        _birthCertScanState.update { it.copy(saving = true, error = null) }
        viewModelScope.launch {
            if (plan.settingsChanged && school.isAdmin(currentUserId)) {
                cloudRepo.updateSchoolSettings(school, plan.updatedSettings).onFailure { e ->
                    _birthCertScanState.update { it.copy(saving = false, error = friendlyFirestoreErrorMessage(e)) }
                    return@launch
                }
            }
            val birthImageHash = _birthCertScanState.value.imageHash
            cloudRepo.upsertStudent(school.id, safeStudent, existingTarget)
                .onSuccess {
                    if (safeStudent.cls > 0 && perm.canAccessClass(safeStudent.cls)) {
                        _selectedClass.value = safeStudent.cls
                    }
                    val enNote = if (plan.autoSavedEnglishLabels.isNotEmpty()) {
                        " · ইংরেজি তথ্য অটো-সেভ"
                    } else ""
                    val clsLabel = if (safeStudent.cls <= 0) "শ্রেণি অনির্ধারিত" else "${classNameBn(safeStudent.cls, plan.updatedSettings)} শ্রেণি"
                    val rollLabel = if (safeStudent.roll <= 0) "রোল বিহীন" else "রোল ${bn(safeStudent.roll.toString())}"
                    val actionWord = if (existingTarget != null) "আপডেট" else "যুক্ত"
                    if (!birthImageHash.isNullOrBlank()) {
                        withContext(Dispatchers.IO) {
                            ConfirmedImageStore.markConfirmed(
                                context = appContext,
                                hashes = listOf(birthImageHash),
                                labelBn = "${safeStudent.name} · $clsLabel",
                                rowCount = 1,
                                sourceType = "BIRTH_CERT"
                            )
                        }
                    }
                    showMessage("${safeStudent.name} ($clsLabel, $rollLabel) $actionWord হয়েছে$enNote")
                    closeBirthCertScanner()
                    onSaved()
                }
                .onFailure { e ->
                    val errMsg = friendlyFirestoreErrorMessage(e)
                    _birthCertScanState.update { it.copy(saving = false, error = errMsg) }
                    showMessage(errMsg)
                }
        }
    }

    fun saveClassRollAssignments(
        cls: Int,
        draftRolls: Map<String, Int>,
        onComplete: () -> Unit = {}
    ) {
        if (!ensureYearUnlockedForEdit()) {
            onComplete()
            return
        }
        val school = activeSchool.value ?: run {
            onComplete()
            return
        }
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents || !perm.canAccessClass(cls) || cls <= 0) {
            showMessage("এই শ্রেণির রোল পরিবর্তনের অনুমতি আপনার নেই")
            onComplete()
            return
        }
        val prevList = students.value
        val classStudents = prevList.filter { it.cls == cls }
        val dupRolls = RollAssignmentPlanner.findDuplicateRolls(classStudents, draftRolls)
        if (dupRolls.isNotEmpty()) {
            showMessage("একই শ্রেণিতে ডুপ্লিকেট রোল দেওয়া যাবে না")
            onComplete()
            return
        }
        val (updatedList, changedCount) = RollAssignmentPlanner.applyRollUpdates(
            allStudents = prevList,
            cls = cls,
            draftRolls = draftRolls
        )
        if (changedCount <= 0) {
            showMessage("রোল নম্বরে কোনো পরিবর্তন নেই")
            onComplete()
            return
        }
        viewModelScope.launch {
            cloudRepo.syncBatchStudents(school.id, prevList, updatedList, deleteRemoved = false)
                .onSuccess {
                    recordStudentListDiff(school.id, prevList, updatedList, ChangeLogSource.BATCH_EDIT)
                    showMessage("${classNameBn(cls, settings.value)} শ্রেণির ${bn(changedCount.toString())} জন শিক্ষার্থীর রোল সংরক্ষিত হয়েছে")
                    onComplete()
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                    onComplete()
                }
        }
    }

    fun saveRollChangePlan(
        rows: List<RollChangeDraftRow>,
        onComplete: () -> Unit = {}
    ) {
        if (!ensureYearUnlockedForEdit()) {
            onComplete()
            return
        }
        val school = activeSchool.value ?: run {
            onComplete()
            return
        }
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents) {
            showMessage("রোল পরিবর্তনের অনুমতি আপনার নেই")
            onComplete()
            return
        }
        val modifiedRows = rows.filter { it.isModified }
        if (modifiedRows.isEmpty()) {
            showMessage("রোল বা অবস্থায় কোনো পরিবর্তন নেই")
            onComplete()
            return
        }
        val hasDisallowedClass = modifiedRows.any { row ->
            val srcDenied = row.sourceCls > 0 && !perm.canAccessClass(row.sourceCls)
            val tgtDenied = row.status.assignsNewActiveRoll &&
                row.targetCls != null &&
                row.targetCls > 0 &&
                !perm.canAccessClass(row.targetCls)
            srcDenied || tgtDenied
        }
        if (hasDisallowedClass) {
            showMessage("এই শ্রেণির রোল পরিবর্তনের অনুমতি আপনার নেই")
            onComplete()
            return
        }
        val dupMap = RollAssignmentPlanner.findTargetClassDuplicateRolls(rows)
        if (dupMap.isNotEmpty()) {
            showMessage("একই শ্রেণিতে ডুপ্লিকেট রোল দেওয়া যাবে না")
            onComplete()
            return
        }
        val prevList = students.value
        val (updatedList, changedCount) = RollAssignmentPlanner.applyRollChangeDecisions(
            allStudents = prevList,
            rows = rows
        )
        if (changedCount <= 0) {
            showMessage("রোল বা অবস্থায় কোনো পরিবর্তন নেই")
            onComplete()
            return
        }
        viewModelScope.launch {
            cloudRepo.syncBatchStudents(school.id, prevList, updatedList, deleteRemoved = false)
                .onSuccess {
                    recordStudentListDiff(school.id, prevList, updatedList, ChangeLogSource.BATCH_EDIT)
                    showMessage("${bn(changedCount.toString())} জন শিক্ষার্থীর রোল ও অবস্থা সংরক্ষিত হয়েছে (কোনো রোল মুছে যায়নি)")
                    onComplete()
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                    onComplete()
                }
        }
    }

    fun saveSingleRollChangeDecision(
        row: RollChangeDraftRow,
        onComplete: (Boolean) -> Unit = {}
    ) {
        if (!ensureYearUnlockedForEdit()) {
            onComplete(false)
            return
        }
        val school = activeSchool.value ?: run {
            onComplete(false)
            return
        }
        val perm = school.permissionsFor(currentUserId)
        if (!perm.canManageStudents) {
            showMessage("রোল পরিবর্তনের অনুমতি আপনার নেই")
            onComplete(false)
            return
        }
        val srcDenied = row.sourceCls > 0 && !perm.canAccessClass(row.sourceCls)
        val tgtDenied = row.status.assignsNewActiveRoll &&
            row.targetCls != null &&
            row.targetCls > 0 &&
            !perm.canAccessClass(row.targetCls)
        if (srcDenied || tgtDenied) {
            showMessage("এই শ্রেণির রোল পরিবর্তনের অনুমতি আপনার নেই")
            onComplete(false)
            return
        }
        val prevList = students.value
        val (updatedList, changedCount) = RollAssignmentPlanner.applyRollChangeDecisions(
            allStudents = prevList,
            rows = listOf(row)
        )
        if (changedCount <= 0) {
            showMessage("${row.student.name.ifBlank { "শিক্ষার্থী" }}-এর তথ্য সংরক্ষিত আছে")
            onComplete(true)
            return
        }
        viewModelScope.launch {
            cloudRepo.syncBatchStudents(school.id, prevList, updatedList, deleteRemoved = false)
                .onSuccess {
                    recordStudentListDiff(school.id, prevList, updatedList, ChangeLogSource.BATCH_EDIT)
                    showMessage("${row.student.name.ifBlank { "শিক্ষার্থী" }}-এর রোল ও অবস্থা সংরক্ষিত হয়েছে")
                    onComplete(true)
                }
                .onFailure { e ->
                    showMessage(friendlyFirestoreErrorMessage(e))
                    onComplete(false)
                }
        }
    }
}

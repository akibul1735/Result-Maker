@file:OptIn(ExperimentalMaterial3Api::class)

package com.kgps.result

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.kgps.result.ai.ExtractedBirthCertificate
import com.kgps.result.backup.AutoBackupManager
import com.kgps.result.backup.AutoBackupStatus
import com.kgps.result.backup.TopSyncBadgeState
import com.kgps.result.backup.resolveTopSyncBadgeInfo
import com.kgps.result.cloud.CloudSessionState
import com.kgps.result.cloud.JoinRequestItem
import com.kgps.result.cloud.LocalPreviewSchoolGateway
import com.kgps.result.cloud.LocalUserSchoolGateway
import com.kgps.result.cloud.SchoolWorkspace
import com.kgps.result.cloud.TeacherPermissions
import com.kgps.result.cloud.attemptAutoSignIn
import com.kgps.result.cloud.authStateFlow
import com.kgps.result.cloud.onGoogleSignInClicked
import com.kgps.result.cloud.signOutFromGoogle
import com.kgps.result.ui.components.SummaryTableConfigCard
import com.kgps.result.ui.components.TwoTierYearUnlockDialog
import com.kgps.result.ui.screens.AcademicYearPromotionDialog
import com.kgps.result.ui.screens.AdmitCardPdfScreen
import com.kgps.result.ui.screens.AiAssistantScreen
import com.kgps.result.ui.screens.AuthScreen
import com.kgps.result.ui.screens.OfficeHubScreen
import com.kgps.result.ui.screens.BasicStudentImportDialog
import com.kgps.result.ui.screens.BatchStudentEditDialog
import com.kgps.result.ui.screens.BirthCertScanDialog
import com.kgps.result.ui.screens.BlankSheetPdfScreen
import com.kgps.result.ui.screens.BulkSheetScreen
import com.kgps.result.ui.screens.DashboardScreen
import com.kgps.result.ui.screens.ReportStudioScreen
import com.kgps.result.ui.screens.ResultSummaryPdfScreen
import com.kgps.result.ui.screens.TemplateMakerScreen
import com.kgps.result.ui.screens.RosterScreen
import com.kgps.result.ui.screens.SchoolHubScreen
import com.kgps.result.ui.screens.SeatPlanPdfScreen
import com.kgps.result.ui.screens.SettingsScreen
import com.kgps.result.ui.screens.SmartCsvImportDialog
import com.kgps.result.ui.screens.formatBackupShortTime
import com.kgps.result.ui.screens.StudentEditorScreen
import com.kgps.result.ui.screens.TabulationPdfScreen
import com.kgps.result.ui.screens.TestimonialPdfScreen
import com.kgps.result.ui.screens.MonthlyReturnScreen
import com.kgps.result.ui.screens.ChildSurveyScreen
import com.kgps.result.ui.screens.AttendanceScreen
import com.kgps.result.ui.screens.AgeDateCalculatorScreen
import com.kgps.result.ui.screens.ledger.LedgerRootScreen
import androidx.compose.foundation.layout.widthIn
import com.kgps.result.ui.theme.AmberBg
import com.kgps.result.ui.theme.AmberBorder
import com.kgps.result.ui.theme.AmberNotice
import com.kgps.result.ui.theme.AppThemeMode
import com.kgps.result.ui.theme.AppThemeState
import com.kgps.result.ui.theme.EmeraldGrade
import com.kgps.result.ui.theme.HeroTealGradientColors
import com.kgps.result.ui.theme.IndigoOffice
import com.kgps.result.ui.theme.IndigoSoft
import com.kgps.result.ui.theme.ResultMakerTheme
import com.kgps.result.ui.theme.RoseBg
import com.kgps.result.ui.theme.RoseDanger
import com.kgps.result.ui.theme.SlateBg
import com.kgps.result.ui.theme.SlateMuted
import com.kgps.result.ui.theme.SlateOutline
import com.kgps.result.ui.theme.SlateSurfaceVariant
import com.kgps.result.ui.theme.SlateText
import com.kgps.result.ui.theme.TealContainer
import com.kgps.result.ui.theme.TealDark
import com.kgps.result.ui.theme.TealPrimary
import com.kgps.result.ui.theme.TealSoft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            )
        )
        setContent {
            val rootContext = LocalContext.current
            LaunchedEffect(Unit) {
                withContext(Dispatchers.IO) {
                    MonthlyReturnLocalStore.restoreShahnazParvinIfNeeded(rootContext)
                }
            }
            var appFontId by remember { mutableStateOf(Repo.loadAppFont(rootContext)) }
            var appEnglishFontId by remember { mutableStateOf(Repo.loadAppEnglishFont(rootContext)) }
            var appThemeMode by remember { mutableStateOf(Repo.loadAppThemeMode(rootContext)) }
            val onRefreshAppFonts = remember(rootContext) {
                {
                    appFontId = Repo.loadAppFont(rootContext)
                    appEnglishFontId = Repo.loadAppEnglishFont(rootContext)
                    appThemeMode = Repo.loadAppThemeMode(rootContext)
                }
            }
            val systemDark = isSystemInDarkTheme()
            val useDarkTheme = when (appThemeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }
            SideEffect {
                val barStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle
                )
            }
            ResultMakerTheme(
                themeMode = appThemeMode,
                appFontId = appFontId,
                appEnglishFontId = appEnglishFontId
            ) {
                AppRoot(
                    appFontId = appFontId,
                    appEnglishFontId = appEnglishFontId,
                    appThemeMode = appThemeMode,
                    onSelectAppFont = { nextFont ->
                        appFontId = nextFont
                        Repo.saveAppFont(rootContext, nextFont)
                    },
                    onSelectAppEnglishFont = { nextFont ->
                        appEnglishFontId = nextFont
                        Repo.saveAppEnglishFont(rootContext, nextFont)
                    },
                    onSelectAppThemeMode = { nextMode ->
                        appThemeMode = nextMode
                        Repo.saveAppThemeMode(rootContext, nextMode)
                    },
                    onRefreshAppFonts = onRefreshAppFonts
                )
            }
        }
    }
}

private data class NavItem(
    val section: NavSection,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PRIMARY_NAV_ITEMS = listOf(
    NavItem(NavSection.DASHBOARD, "হোম", Icons.Rounded.Home, Icons.Outlined.Home),
    NavItem(NavSection.ROSTER, "শিক্ষার্থী", Icons.Rounded.People, Icons.Outlined.People),
    NavItem(NavSection.SHEET, "নম্বর", Icons.Rounded.EditNote, Icons.Outlined.EditNote),
    NavItem(NavSection.OFFICE_HUB, "অফিস", Icons.Rounded.AccountBalance, Icons.Outlined.AccountBalance),
    NavItem(NavSection.ASSISTANT, "AI সহায়ক", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
)

private fun isPreviewEmulator(): Boolean {
    val fingerprint = Build.FINGERPRINT.lowercase()
    val model = Build.MODEL.lowercase()
    val manufacturer = Build.MANUFACTURER.lowercase()
    val brand = Build.BRAND.lowercase()
    val device = Build.DEVICE.lowercase()
    val product = Build.PRODUCT.lowercase()
    val hardware = Build.HARDWARE.lowercase()
    return fingerprint.startsWith("generic") ||
        fingerprint.startsWith("unknown") ||
        fingerprint.contains("emulator") ||
        model.contains("google_sdk") ||
        model.contains("emulator") ||
        model.contains("android sdk built for") ||
        model.contains("cuttlefish") ||
        manufacturer.contains("genymotion") ||
        (brand.startsWith("generic") && device.startsWith("generic")) ||
        product.contains("sdk") ||
        product.contains("emulator") ||
        product.contains("simulator") ||
        product.contains("cf_") ||
        device.contains("emu") ||
        device.contains("vsoc") ||
        hardware.contains("goldfish") ||
        hardware.contains("ranchu") ||
        hardware.contains("cutf")
}

@Composable
private fun AppRoot(
    appFontId: String,
    appEnglishFontId: String,
    appThemeMode: AppThemeMode,
    onSelectAppFont: (String) -> Unit,
    onSelectAppEnglishFont: (String) -> Unit,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onRefreshAppFonts: () -> Unit
) {
    val context = LocalContext.current
    val previewEmulator = remember { isPreviewEmulator() }

    if (previewEmulator) {
        val appContext = context.applicationContext
        val vm: ResultMakerViewModel = viewModel(
            key = LocalPreviewSchoolGateway.PREVIEW_UID,
            factory = viewModelFactory {
                initializer {
                    val localGateway = LocalPreviewSchoolGateway(appContext)
                    val autoBackupManager = AutoBackupManager(appContext, LocalPreviewSchoolGateway.PREVIEW_UID)
                    val localSeed = Repo.load(appContext)
                    val savedStateHandle = createSavedStateHandle()
                    ResultMakerViewModel(
                        appContext = appContext,
                        cloudRepo = localGateway,
                        autoBackupManager = autoBackupManager,
                        contentResolver = appContext.contentResolver,
                        currentUserId = LocalPreviewSchoolGateway.PREVIEW_UID,
                        currentUserDisplayName = LocalPreviewSchoolGateway.PREVIEW_NAME,
                        currentUserEmail = LocalPreviewSchoolGateway.PREVIEW_EMAIL,
                        initialLocalSnapshot = localSeed,
                        isLocalPreviewMode = true,
                        onUiFontsChanged = onRefreshAppFonts,
                        savedStateHandle = savedStateHandle
                    )
                }
            }
        )
        AuthenticatedWorkspaceHost(
            vm = vm,
            appFontId = appFontId,
            appEnglishFontId = appEnglishFontId,
            appThemeMode = appThemeMode,
            onSelectAppFont = onSelectAppFont,
            onSelectAppEnglishFont = onSelectAppEnglishFont,
            onSelectAppThemeMode = onSelectAppThemeMode,
            onSignOut = {
                vm.showMessage("প্রিভিউ এমুলেটর অফলাইন লোকাল মোডে চলছে (Firebase বন্ধ)।")
            }
        )
        return
    }

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )
    var checkingAutoSignIn by remember { mutableStateOf(Firebase.auth.currentUser == null) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    checkingAutoSignIn = false
                    authError = null
                },
                onUnauthenticated = {
                    checkingAutoSignIn = false
                },
                scope = scope
            )
        } else {
            checkingAutoSignIn = false
        }
    }

    val user = currentUser
    if (checkingAutoSignIn && user == null) {
        Surface(Modifier.fillMaxSize(), color = SlateBg) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(color = TealPrimary)
                    Text("অ্যাকাউন্ট যাচাই করা হচ্ছে...", color = SlateMuted, fontSize = 13.sp)
                }
            }
        }
        return
    }

    if (user == null) {
        AuthScreen(
            isSigningIn = isSigningIn,
            errorMessage = authError,
            onGoogleSignIn = {
                isSigningIn = true
                authError = null
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isSigningIn = false
                        authError = null
                    },
                    onAuthError = { msg ->
                        isSigningIn = false
                        authError = msg
                    },
                    onAuthCancelled = {
                        isSigningIn = false
                    },
                    scope = scope
                )
            }
        )
        return
    }

    key(user.uid) {
        val appContext = context.applicationContext
        val vm: ResultMakerViewModel = viewModel(
            key = user.uid,
            factory = viewModelFactory {
                initializer {
                    val localGateway = LocalUserSchoolGateway(
                        appContext = appContext,
                        userId = user.uid,
                        userDisplayName = user.displayName.orEmpty(),
                        userEmail = user.email.orEmpty()
                    )
                    val autoBackupManager = AutoBackupManager(appContext, user.uid)
                    val localSeed = Repo.load(appContext)
                    val savedStateHandle = createSavedStateHandle()
                    ResultMakerViewModel(
                        appContext = appContext,
                        cloudRepo = localGateway,
                        autoBackupManager = autoBackupManager,
                        contentResolver = appContext.contentResolver,
                        currentUserId = user.uid,
                        currentUserDisplayName = user.displayName.orEmpty(),
                        currentUserEmail = user.email.orEmpty(),
                        initialLocalSnapshot = localSeed,
                        isLocalPreviewMode = false,
                        isBlankSeedInstall = localGateway.isBlankSeedInstall,
                        onUiFontsChanged = onRefreshAppFonts,
                        savedStateHandle = savedStateHandle
                    )
                }
            }
        )

        val performSignOut: () -> Unit = {
            signOutFromGoogle(
                credentialManager = credentialManager,
                scope = scope,
                onBeforeSignOut = { vm.prepareForSignOut() }
            )
        }

        AuthenticatedWorkspaceHost(
            vm = vm,
            appFontId = appFontId,
            appEnglishFontId = appEnglishFontId,
            appThemeMode = appThemeMode,
            onSelectAppFont = onSelectAppFont,
            onSelectAppEnglishFont = onSelectAppEnglishFont,
            onSelectAppThemeMode = onSelectAppThemeMode,
            onSignOut = performSignOut
        )
    }
}

@Composable
private fun AuthenticatedWorkspaceHost(
    vm: ResultMakerViewModel,
    appFontId: String,
    appEnglishFontId: String,
    appThemeMode: AppThemeMode,
    onSelectAppFont: (String) -> Unit,
    onSelectAppEnglishFont: (String) -> Unit,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onSignOut: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, vm) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP || event == Lifecycle.Event.ON_DESTROY) {
                vm.relockArchivedYears()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
    val snackbarCanUndo by vm.snackbarCanUndo.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage, snackbarCanUndo) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            val result = snackbarHostState.showSnackbar(
                message = msg,
                actionLabel = if (snackbarCanUndo) "ফিরিয়ে নিন" else null,
                duration = if (snackbarCanUndo) SnackbarDuration.Long else SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && snackbarCanUndo) {
                vm.undoLastBatchCommit()
            } else {
                vm.clearMessage()
            }
        }
    }

    val sessionState by vm.sessionState.collectAsStateWithLifecycle()
    val inSchoolHub by vm.inSchoolHub.collectAsStateWithLifecycle()
    val schools by vm.mySchools.collectAsStateWithLifecycle()
    val activeSchool by vm.activeSchool.collectAsStateWithLifecycle()
    val hubBusy by vm.hubBusy.collectAsStateWithLifecycle()
    val lookupBusy by vm.lookupBusy.collectAsStateWithLifecycle()
    val codePreview by vm.codePreview.collectAsStateWithLifecycle()
    val lookupError by vm.lookupError.collectAsStateWithLifecycle()
    val pendingJoinSchoolName by vm.pendingJoinSchoolName.collectAsStateWithLifecycle()

    val pendingDriveConsent by vm.pendingDriveConsent.collectAsStateWithLifecycle()
    val driveConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        vm.handleDriveConsentIntentResult(result.resultCode, result.data)
    }
    LaunchedEffect(pendingDriveConsent) {
        val sender = pendingDriveConsent ?: return@LaunchedEffect
        driveConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

    val pendingSecondaryDriveConsent by vm.pendingSecondaryDriveConsent.collectAsStateWithLifecycle()
    val secondaryDriveConsentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        vm.handleSecondaryDriveConsentIntentResult(result.resultCode, result.data)
    }
    LaunchedEffect(pendingSecondaryDriveConsent) {
        val sender = pendingSecondaryDriveConsent ?: return@LaunchedEffect
        secondaryDriveConsentLauncher.launch(IntentSenderRequest.Builder(sender).build())
    }

    val startupDriveRestorePrompt by vm.startupDriveRestorePrompt.collectAsStateWithLifecycle()

    Box(Modifier.fillMaxSize()) {
        when (val state = sessionState) {
            is CloudSessionState.Loading -> {
                Surface(Modifier.fillMaxSize(), color = SlateBg) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = TealPrimary)
                            Text("বিদ্যালয়ের তথ্য লোড হচ্ছে...", color = SlateMuted, fontSize = 13.sp)
                        }
                    }
                }
            }

            is CloudSessionState.Error -> {
                SchoolHubScreen(
                    userDisplayName = vm.currentUserDisplayName,
                    userEmail = vm.currentUserEmail,
                    currentUserId = vm.currentUserId,
                    schools = schools,
                    activeSchoolId = activeSchool?.id.orEmpty(),
                    pendingJoinSchoolName = pendingJoinSchoolName,
                    localSeedCount = vm.localSeedCount,
                    localSeedSettings = vm.localSeedSettings,
                    isBusy = hubBusy,
                    lookupBusy = lookupBusy,
                    codePreview = codePreview,
                    lookupError = lookupError,
                    cloudError = state.message,
                    onRetryCloud = vm::retryCloudConnection,
                    onSelectSchool = vm::selectSchool,
                    onCreateSchool = vm::createSchool,
                    onLookupCode = vm::lookupSchoolCode,
                    onClearCodePreview = vm::clearCodePreview,
                    onJoinWithPreview = vm::joinWithCodePreview,
                    onCancelPendingRequest = vm::cancelPendingJoinRequest,
                    onBackToApp = null,
                    onSignOut = onSignOut
                )
            }

            is CloudSessionState.Ready -> {
                val currentActive = activeSchool
                if (inSchoolHub || currentActive == null) {
                    SchoolHubScreen(
                        userDisplayName = vm.currentUserDisplayName,
                        userEmail = vm.currentUserEmail,
                        currentUserId = vm.currentUserId,
                        schools = schools,
                        activeSchoolId = currentActive?.id.orEmpty(),
                        pendingJoinSchoolName = pendingJoinSchoolName,
                        localSeedCount = vm.localSeedCount,
                        localSeedSettings = vm.localSeedSettings,
                        isBusy = hubBusy,
                        lookupBusy = lookupBusy,
                        codePreview = codePreview,
                        lookupError = lookupError,
                        onSelectSchool = vm::selectSchool,
                        onCreateSchool = vm::createSchool,
                        onLookupCode = vm::lookupSchoolCode,
                        onClearCodePreview = vm::clearCodePreview,
                        onJoinWithPreview = vm::joinWithCodePreview,
                        onCancelPendingRequest = vm::cancelPendingJoinRequest,
                        onBackToApp = if (currentActive != null) ({ vm.closeSchoolHub() }) else null,
                        onSignOut = onSignOut
                    )
                } else {
                    ResultMakerWorkspace(
                        vm = vm,
                        activeSchool = currentActive,
                        appFontId = appFontId,
                        appEnglishFontId = appEnglishFontId,
                        appThemeMode = appThemeMode,
                        onSelectAppFont = onSelectAppFont,
                        onSelectAppEnglishFont = onSelectAppEnglishFont,
                        onSelectAppThemeMode = onSelectAppThemeMode,
                        onOpenSchoolHub = vm::openSchoolHub,
                        onSignOut = onSignOut
                    )
                }
            }
        }

        // Global top confirmation banner overlay across all screens, dismissible by left/right swipe
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 64.dp, start = 12.dp, end = 12.dp)
                .zIndex(20f),
            contentAlignment = Alignment.TopCenter
        ) {
            ResultMakerSnackbarHost(snackbarHostState)
        }

        startupDriveRestorePrompt?.let { prompt ->
            BackHandler(enabled = !prompt.busy) {
                vm.dismissStartupRestoreAndKeepCurrent()
            }
            AlertDialog(
                onDismissRequest = {
                    if (!prompt.busy) vm.dismissStartupRestoreAndKeepCurrent()
                },
                modifier = Modifier.testTag("startup_drive_restore_dialog"),
                title = {
                    Text(
                        text = if (prompt.needsDriveConsentFirst) {
                            "Google Drive ব্যাকআপ যাচাই করুন"
                        } else {
                            "Google Drive-এ পূর্বের ব্যাকআপ পাওয়া গেছে"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (prompt.needsDriveConsentFirst) {
                            Text(
                                text = "নতুন ডিভাইস বা নতুন ইনস্টল শনাক্ত হয়েছে। আপনার Google Drive-এ আগের বিদ্যালয়ের ডেটা বা ব্যাকআপ আছে কি না তা খুঁজতে অনুমতি দিন।",
                                fontSize = 13.sp,
                                color = SlateText
                            )
                        } else {
                            val discovery = prompt.discovery
                            if (discovery != null) {
                                Text(
                                    text = buildString {
                                        if (discovery.schoolName.isNotBlank()) {
                                            append("বিদ্যালয়: ${discovery.schoolName}\n")
                                        }
                                        if (discovery.schoolYear.isNotBlank()) {
                                            append("শিক্ষাবর্ষ: ${bn(discovery.schoolYear)} · ")
                                        }
                                        if (discovery.studentCount > 0) {
                                            append("শিক্ষার্থী: ${bn(discovery.studentCount.toString())} জন\n")
                                        }
                                        if (discovery.hasModularSync) {
                                            append("মডুলার সিঙ্ক ফাইল: ${bn(discovery.chunkCount.toString())}টি\n")
                                        }
                                        discovery.latestFullBackupFile?.let { f ->
                                            append("সর্বশেষ পূর্ণ ব্যাকআপ: ${f.name}")
                                        }
                                    }.trim(),
                                    fontSize = 12.5.sp,
                                    color = SlateText
                                )
                            }
                            Text(
                                text = "আগের তথ্য ফিরিয়ে আনতে \"রিস্টোর করুন\" চাপুন। ডিভাইস পরিবর্তন করলেও পুরোনো ডিভাইসের কোনো ব্যাকআপ মুছে ফেলা হবে না।",
                                fontSize = 12.sp,
                                color = SlateMuted
                            )
                        }
                        if (!prompt.error.isNullOrBlank()) {
                            Text(
                                text = prompt.error,
                                fontSize = 11.5.sp,
                                color = RoseDanger
                            )
                        }
                        if (prompt.busy) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = TealPrimary)
                                Text("Google Drive যাচাই ও রিস্টোর হচ্ছে...", fontSize = 12.sp, color = TealDark)
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            if (prompt.needsDriveConsentFirst) {
                                vm.confirmStartupDriveConsentCheck()
                            } else {
                                vm.restoreAllFromDriveNow()
                            }
                        },
                        enabled = !prompt.busy,
                        modifier = Modifier.testTag("startup_drive_restore_confirm_btn")
                    ) {
                        Text(
                            if (prompt.needsDriveConsentFirst) "Drive খুঁজুন" else "রিস্টোর করুন"
                        )
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { vm.dismissStartupRestoreAndKeepCurrent() },
                        enabled = !prompt.busy,
                        modifier = Modifier.testTag("startup_drive_restore_dismiss_btn")
                    ) {
                        Text("পরে করব")
                    }
                }
            )
        }
    }
}

@Composable
private fun ResultMakerSnackbarHost(snackbarHostState: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    SnackbarHost(hostState = snackbarHostState) { data ->
        val offsetX = remember(data) { Animatable(0f) }
        var cardWidthPx by remember(data) { mutableFloatStateOf(0f) }
        val fadeDistance = (cardWidthPx.coerceAtLeast(320f) * 0.75f).coerceAtLeast(1f)
        val swipeAlpha = (1f - (abs(offsetX.value) / fadeDistance)).coerceIn(0f, 1f)

        Snackbar(
            snackbarData = data,
            containerColor = TealSoft,
            contentColor = SlateText,
            actionColor = TealPrimary,
            dismissActionContentColor = SlateMuted,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .testTag("app_confirmation_snackbar")
                .onSizeChanged { cardWidthPx = it.width.toFloat() }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        scope.launch {
                            offsetX.snapTo(offsetX.value + delta)
                        }
                    },
                    onDragStopped = { velocity ->
                        scope.launch {
                            val dismissThreshold = (cardWidthPx * 0.24f).coerceAtLeast(100f)
                            val cur = offsetX.value
                            val sameDirectionFling =
                                abs(velocity) > 500f && (cur == 0f || cur * velocity >= 0f)
                            if (abs(cur) >= dismissThreshold || sameDirectionFling) {
                                val direction = when {
                                    cur > 0f -> 1f
                                    cur < 0f -> -1f
                                    velocity >= 0f -> 1f
                                    else -> -1f
                                }
                                val target = direction * (cardWidthPx.coerceAtLeast(320f) * 1.15f)
                                offsetX.animateTo(
                                    targetValue = target,
                                    animationSpec = tween(durationMillis = 150)
                                )
                                data.dismiss()
                            } else {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    )
                                )
                            }
                        }
                    }
                )
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .graphicsLayer { alpha = swipeAlpha }
                .shadow(
                    elevation = 6.dp,
                    shape = RoundedCornerShape(14.dp),
                    clip = false
                )
                .border(
                    width = 1.dp,
                    color = TealPrimary.copy(alpha = 0.40f),
                    shape = RoundedCornerShape(14.dp)
                )
        )
    }
}

@Composable
fun ResultMakerWorkspace(
    vm: ResultMakerViewModel,
    activeSchool: SchoolWorkspace,
    appFontId: String,
    appEnglishFontId: String,
    appThemeMode: AppThemeMode,
    onSelectAppFont: (String) -> Unit,
    onSelectAppEnglishFont: (String) -> Unit,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onOpenSchoolHub: () -> Unit,
    onSignOut: () -> Unit
) {
    val ctx = LocalContext.current
    val students by vm.students.collectAsStateWithLifecycle()
    val syncMeta by vm.studentSyncMeta.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val joinRequests by vm.joinRequests.collectAsStateWithLifecycle()
    val permissions by vm.activePermissions.collectAsStateWithLifecycle()
    val backupStatus by vm.backupStatus.collectAsStateWithLifecycle()
    val driveFiles by vm.driveFiles.collectAsStateWithLifecycle()
    val driveFilesLoading by vm.driveFilesLoading.collectAsStateWithLifecycle()
    val cls by vm.selectedClass.collectAsStateWithLifecycle()
    val section by vm.currentSection.collectAsStateWithLifecycle()
    val editingStudent by vm.editingStudent.collectAsStateWithLifecycle()
    val studioStudentId by vm.studioStudentId.collectAsStateWithLifecycle()
    val csvImportState by vm.csvImportState.collectAsStateWithLifecycle()
    val csvBridgeSession by vm.csvBridgeSession.collectAsStateWithLifecycle()
    val changeLogs by vm.changeLogs.collectAsStateWithLifecycle()
    val rawImportRecords by vm.rawImportRecords.collectAsStateWithLifecycle()
    val rawImportDriveStatus by vm.rawImportDriveStatus.collectAsStateWithLifecycle()
    val basicStudentImportState by vm.basicStudentImportState.collectAsStateWithLifecycle()
    val birthCertScanState by vm.birthCertScanState.collectAsStateWithLifecycle()
    val birthCertSurveyFillMode by vm.birthCertSurveyFillMode.collectAsStateWithLifecycle()
    var surveyBirthCertCallback by remember { mutableStateOf<((ExtractedBirthCertificate, String, String, Student?) -> Unit)?>(null) }
    val batchEditOpen by vm.batchEditOpen.collectAsStateWithLifecycle()
    val batchEditInitialClass by vm.batchEditInitialClass.collectAsStateWithLifecycle()
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val draftingTerm by vm.draftingRemarkTerm.collectAsStateWithLifecycle()
    val geminiApiKey by vm.geminiApiKey.collectAsStateWithLifecycle()
    val geminiOrderedModels by vm.geminiOrderedModels.collectAsStateWithLifecycle()
    val geminiAvailableModels by vm.geminiAvailableModels.collectAsStateWithLifecycle()
    val geminiCustomModels by vm.geminiCustomModels.collectAsStateWithLifecycle()
    val geminiNewModelIds by vm.geminiNewModelIds.collectAsStateWithLifecycle()
    val geminiRefreshingModels by vm.geminiRefreshingModels.collectAsStateWithLifecycle()
    val geminiModelsError by vm.geminiModelsError.collectAsStateWithLifecycle()
    val geminiTesting by vm.geminiTesting.collectAsStateWithLifecycle()
    val geminiTestStatus by vm.geminiTestStatus.collectAsStateWithLifecycle()
    val geminiTestSuccess by vm.geminiTestSuccess.collectAsStateWithLifecycle()
    val isGeminiConfigured by vm.isGeminiConfigured.collectAsStateWithLifecycle()
    val includeClassHighest by vm.includeClassHighestInReport.collectAsStateWithLifecycle()
    val includeSummaryTable by vm.includeSummaryTableInReport.collectAsStateWithLifecycle()
    val summaryColumns by vm.summaryTableColumns.collectAsStateWithLifecycle()
    val showCoverAddress by vm.showCoverAddressInReport.collectAsStateWithLifecycle()
    val reportDesign by vm.reportDesign.collectAsStateWithLifecycle()
    val singleTermReportTerm by vm.singleTermReportTerm.collectAsStateWithLifecycle()
    val singleTermEstablishedYear by vm.singleTermEstablishedYear.collectAsStateWithLifecycle()
    val singleTermShowHeadmasterSignature by vm.singleTermShowHeadmasterSignature.collectAsStateWithLifecycle()
    val singleTermShowClassTeacherSignature by vm.singleTermShowClassTeacherSignature.collectAsStateWithLifecycle()
    val singleTermWatermarkConfig by vm.singleTermWatermarkConfig.collectAsStateWithLifecycle()
    val singleTermFontConfig by vm.singleTermFontConfig.collectAsStateWithLifecycle()
    val bookletShowHeadmasterSignature by vm.bookletShowHeadmasterSignature.collectAsStateWithLifecycle()
    val bookletShowClassTeacherSignature by vm.bookletShowClassTeacherSignature.collectAsStateWithLifecycle()
    val bulkSheetState by vm.bulkSheetState.collectAsStateWithLifecycle()
    val tabulationLaunchOverride by vm.tabulationLaunchOverride.collectAsStateWithLifecycle()
    val signatureVersion by vm.signatureVersion.collectAsStateWithLifecycle()
    val settingsFocusRequest by vm.settingsFocusRequest.collectAsStateWithLifecycle()
    val multiYearState by vm.multiYearState.collectAsStateWithLifecycle()
    val currentAcademicYear by vm.currentAcademicYear.collectAsStateWithLifecycle()
    val selectedAcademicYear by vm.selectedAcademicYear.collectAsStateWithLifecycle()
    val isViewingArchivedYear by vm.isViewingArchivedYear.collectAsStateWithLifecycle()
    val isYearEditLocked by vm.isYearEditLocked.collectAsStateWithLifecycle()
    val isArchivedYearUnlocked by vm.isArchivedYearUnlocked.collectAsStateWithLifecycle()
    val pendingUnlockYearPrompt by vm.pendingUnlockYearPrompt.collectAsStateWithLifecycle()
    val promotionWizardOpen by vm.promotionWizardOpen.collectAsStateWithLifecycle()
    val allLeaversAcrossYears by vm.allLeaversAcrossYears.collectAsStateWithLifecycle()
    val hasPromotionHistoryInYear by vm.hasPromotionHistoryInYear.collectAsStateWithLifecycle()

    val snackbarMessage by vm.snackbarMessage.collectAsStateWithLifecycle()
    val workspaceScope = rememberCoroutineScope()
    var askSignOut by remember { mutableStateOf(false) }

    var pendingPdfStudents by remember { mutableStateOf<List<Student>>(emptyList()) }
    var pendingPdfStudentIdsEncoded by rememberSaveable { mutableStateOf("") }
    var pendingPdfStepOptions by remember { mutableStateOf(BatchPdfStepOptions()) }
    var pendingPdfOptionPrompt by remember { mutableStateOf<Pair<List<Student>, String>?>(null) }
    var pdfExportingCount by remember { mutableStateOf<Int?>(null) }
    var pendingBlankPdfPages by remember { mutableStateOf<List<BlankSheetPageSpec>>(emptyList()) }
    var pendingBlankPdfOrientation by remember { mutableStateOf(BlankSheetOrientation.PORTRAIT) }
    val blankPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val pagesToWrite = pendingBlankPdfPages
        val orientationToWrite = pendingBlankPdfOrientation
        if (uri != null && pagesToWrite.isNotEmpty()) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            BlankSheetPdfGen.write(
                                ctx = ctx,
                                pages = pagesToWrite,
                                settings = settings,
                                orientation = orientationToWrite,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("ফাঁকা ফর্ম PDF সংরক্ষিত হয়েছে (${bn(pagesToWrite.size.toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingSeatPlanPdfPages by remember { mutableStateOf<List<SeatPlanPageSpec>>(emptyList()) }
    val seatPlanPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val pagesToWrite = pendingSeatPlanPdfPages
        if (uri != null && pagesToWrite.isNotEmpty()) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            SeatPlanPdfGen.write(
                                ctx = ctx,
                                pages = pagesToWrite,
                                settings = settings,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("আসন বিন্যাস PDF সংরক্ষিত হয়েছে (${bn(pagesToWrite.size.toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingTabulationPdfPages by remember { mutableStateOf<List<TabulationPageSpec>>(emptyList()) }
    val tabulationPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val pagesToWrite = pendingTabulationPdfPages
        if (uri != null && pagesToWrite.isNotEmpty()) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            TabulationPdfGen.write(
                                ctx = ctx,
                                pages = pagesToWrite,
                                settings = settings,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("ফলাফল টেবিল PDF সংরক্ষিত হয়েছে (${bn(pagesToWrite.size.toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingResultSummaryPdf by remember { mutableStateOf<ResultSummaryDocumentSpec?>(null) }
    val resultSummaryPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val docToWrite = pendingResultSummaryPdf
        if (uri != null && docToWrite != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            ResultSummaryPdfGen.write(
                                ctx = ctx,
                                doc = docToWrite,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("ফলাফল সারসংক্ষেপ PDF সংরক্ষিত হয়েছে (১ পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingTemplateMakerPdf by remember { mutableStateOf<TemplateDocumentSpec?>(null) }
    val templateMakerPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val docToWrite = pendingTemplateMakerPdf
        if (uri != null && docToWrite != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            TemplateMakerPdfGen.write(
                                ctx = ctx,
                                doc = docToWrite,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    val cnt = docToWrite.pages.size.coerceAtLeast(1)
                    vm.showMessage("টেমপ্লেট PDF সংরক্ষিত হয়েছে (${bn(cnt.toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingAdmitCardPdf by remember { mutableStateOf<Pair<List<AdmitCardPageSpec>, Bitmap?>?>(null) }
    val admitCardPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingAdmitCardPdf
        if (uri != null && payload != null && payload.first.isNotEmpty()) {
            val (pagesToWrite, sigBmp) = payload
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            AdmitCardPdfGen.write(
                                ctx = ctx,
                                pages = pagesToWrite,
                                settings = settings,
                                signatureBitmap = sigBmp,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("প্রবেশপত্র PDF সংরক্ষিত হয়েছে (${bn(pagesToWrite.size.toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingTestimonialPdf by remember { mutableStateOf<Triple<List<TestimonialPageSpec>, Bitmap?, TestimonialCustomAssets>?>(null) }
    val testimonialPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingTestimonialPdf
        if (uri != null && payload != null && payload.first.isNotEmpty()) {
            val (pagesToWrite, sigBmp, customAssets) = payload
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            TestimonialPdfGen.write(
                                ctx = ctx,
                                pages = pagesToWrite,
                                settings = settings,
                                students = students,
                                signatureBitmap = sigBmp,
                                out = out,
                                customAssets = customAssets
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("প্রশংসাপত্র PDF সংরক্ষিত হয়েছে (${bn(pagesToWrite.size.toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingMonthlyReturnPdf by remember { mutableStateOf<ResolvedMonthlyReturn?>(null) }
    val monthlyReturnPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingMonthlyReturnPdf
        if (uri != null && payload != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            MonthlyReturnPdfGen.write(
                                ctx = ctx,
                                resolved = payload,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("মাসিক রিটার্ন PDF সংরক্ষিত হয়েছে (২ পৃষ্ঠা Legal)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingChildSurveyPdf by remember { mutableStateOf<ChildSurveyPdfPayload?>(null) }
    val childSurveyPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingChildSurveyPdf
        if (uri != null && payload != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            ChildSurveyPdfGen.write(
                                ctx = ctx,
                                payload = payload,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("শিশু জরিপ PDF সংরক্ষিত হয়েছে (${bn(ChildSurveyPdfGen.pageCount(payload).toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingAttendancePdf by remember { mutableStateOf<AttendancePdfPayload?>(null) }
    val attendancePdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingAttendancePdf
        if (uri != null && payload != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            AttendancePdfGen.write(
                                ctx = ctx,
                                payload = payload,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("হাজিরা প্রতিবেদন PDF সংরক্ষিত হয়েছে (${bn(AttendancePdfGen.pageCount(payload).toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingChildSurveyRegisterPdf by remember { mutableStateOf<ChildSurveyRegisterPdfPayload?>(null) }
    val childSurveyRegisterPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingChildSurveyRegisterPdf
        if (uri != null && payload != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            ChildSurveyRegisterPdfGen.write(
                                ctx = ctx,
                                payload = payload,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("শিশু জরিপ তালিকা ফর্ম PDF সংরক্ষিত হয়েছে (${bn(ChildSurveyRegisterPdfGen.pageCount(payload).toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingChildSurveyHouseholdPdf by remember { mutableStateOf<ChildSurveyHouseholdPdfPayload?>(null) }
    val childSurveyHouseholdPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingChildSurveyHouseholdPdf
        if (uri != null && payload != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            ChildSurveyHouseholdPdfGen.write(
                                ctx = ctx,
                                payload = payload,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("খানা-ভিত্তিক শিশু জরিপ PDF সংরক্ষিত হয়েছে (${bn(ChildSurveyHouseholdPdfGen.pageCount(payload).toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingChildSurveyAgeReportPdf by remember { mutableStateOf<ChildSurveyAgeReportPdfPayload?>(null) }
    val childSurveyAgeReportPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val payload = pendingChildSurveyAgeReportPdf
        if (uri != null && payload != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            ChildSurveyAgeReportPdfGen.write(
                                ctx = ctx,
                                payload = payload,
                                out = out
                            )
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("বয়সভিত্তিক জরিপ রিপোর্ট PDF সংরক্ষিত হয়েছে (${bn(ChildSurveyAgeReportPdfGen.pageCount(payload).toString())} পৃষ্ঠা)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    var pendingChildSurveyCsv by remember { mutableStateOf<String?>(null) }
    val childSurveyCsvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        val csvContent = pendingChildSurveyCsv
        if (uri != null && csvContent != null) {
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(csvContent.toByteArray(Charsets.UTF_8))
                        }
                    }
                }
                result.onSuccess {
                    vm.showMessage("শিশু জরিপ CSV সংরক্ষিত হয়েছে")
                }.onFailure { e ->
                    vm.showMessage("CSV সংরক্ষণ করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        val listToWrite = if (pendingPdfStudents.isNotEmpty()) {
            pendingPdfStudents
        } else if (pendingPdfStudentIdsEncoded.isNotEmpty()) {
            val studentById = students.associateBy { it.id }
            pendingPdfStudentIdsEncoded.split("\u001F").mapNotNull { studentById[it] }
        } else {
            emptyList()
        }
        val stepOptionsToWrite = pendingPdfStepOptions
        if (uri != null && listToWrite.isNotEmpty()) {
            pdfExportingCount = listToWrite.size
            workspaceScope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        ctx.contentResolver.openOutputStream(uri)?.use { out ->
                            if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                                SingleTermReportPdfGen.write(
                                    ctx = ctx,
                                    students = listToWrite,
                                    st = settings,
                                    out = out,
                                    term = singleTermReportTerm,
                                    allStudents = students,
                                    establishedYear = singleTermEstablishedYear,
                                    showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                    watermarkConfig = singleTermWatermarkConfig,
                                    showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                    fontConfig = singleTermFontConfig,
                                    stepOptions = stepOptionsToWrite
                                )
                            } else {
                                PdfGen.write(
                                    ctx = ctx,
                                    students = listToWrite,
                                    st = settings,
                                    out = out,
                                    allStudents = students,
                                    showClassHighest = includeClassHighest,
                                    showSummaryTable = includeSummaryTable,
                                    summaryColumns = summaryColumns,
                                    showCoverAddress = showCoverAddress,
                                    showHeadmasterSignature = bookletShowHeadmasterSignature,
                                    showClassTeacherSignature = bookletShowClassTeacherSignature,
                                    stepOptions = stepOptionsToWrite
                                )
                            }
                        }
                    }
                }
                pdfExportingCount = null
                result.onSuccess {
                    vm.showMessage("PDF সংরক্ষিত হয়েছে (${bn(listToWrite.size.toString())} জন)")
                }.onFailure { e ->
                    vm.showMessage("PDF তৈরি করা যায়নি: ${e.message ?: "ত্রুটি"}")
                }
            }
        }
    }

    val printReportsByDesign: (List<Student>, String, BatchPdfStepOptions) -> Unit = { list, jobName, stepOptions ->
        if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
            SingleTermReportPdfGen.printStudents(
                ctx = ctx,
                students = list,
                st = settings,
                jobName = jobName,
                term = singleTermReportTerm,
                allStudents = students,
                establishedYear = singleTermEstablishedYear,
                showHeadmasterSignature = singleTermShowHeadmasterSignature,
                watermarkConfig = singleTermWatermarkConfig,
                showClassTeacherSignature = singleTermShowClassTeacherSignature,
                fontConfig = singleTermFontConfig,
                stepOptions = stepOptions
            )
        } else {
            PdfGen.printStudents(
                ctx = ctx,
                students = list,
                st = settings,
                jobName = jobName,
                allStudents = students,
                showClassHighest = includeClassHighest,
                showSummaryTable = includeSummaryTable,
                summaryColumns = summaryColumns,
                showCoverAddress = showCoverAddress,
                showHeadmasterSignature = bookletShowHeadmasterSignature,
                showClassTeacherSignature = bookletShowClassTeacherSignature,
                stepOptions = stepOptions
            )
        }
    }

    val makePdf: (List<Student>, String, BatchPdfStepOptions) -> Unit = { list, fileName, stepOptions ->
        if (!permissions.canExportPdf) {
            vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
        } else if (list.isEmpty()) {
            vm.showMessage("PDF তৈরির জন্য কোনো শিক্ষার্থী নেই")
        } else {
            pendingPdfStudents = list
            pendingPdfStudentIdsEncoded = list.joinToString("\u001F") { it.id }
            pendingPdfStepOptions = stepOptions
            val effectiveFileName = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT && !fileName.contains("প্রান্তিক")) {
                val stem = fileName.removeSuffix(".pdf")
                "$stem-${termNameBn(singleTermReportTerm)}.pdf"
            } else {
                fileName
            }
            pdfLauncher.launch(effectiveFileName)
        }
    }

    val emailReportsByDesign: (List<Student>, String, BatchPdfStepOptions) -> Unit = { list, fileName, stepOptions ->
        if (!permissions.canExportPdf) {
            vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
        } else if (list.isEmpty()) {
            vm.showMessage("ইমেইল করার জন্য কোনো শিক্ষার্থী নেই")
        } else {
            val effectiveFileName = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT && !fileName.contains("প্রান্তিক")) {
                val stem = fileName.removeSuffix(".pdf")
                "$stem-${termNameBn(singleTermReportTerm)}.pdf"
            } else {
                fileName
            }
            val recipientEmail = if (list.size == 1) {
                StudentProfileHelper.resolveEmail(list.first(), settings)
            } else {
                ""
            }
            val emailTitle = if (list.size == 1) {
                "${list.first().name.ifBlank { "শিক্ষার্থী" }} এর ফলাফল প্রতিবেদন"
            } else {
                "ফলাফল প্রতিবেদন (${bn(list.size.toString())} জন)"
            }
            pendingPdfStudents = list
            pendingPdfStepOptions = stepOptions
            pdfExportingCount = list.size
            workspaceScope.launch {
                try {
                    PdfEmailHelper.exportAndEmailPdf(
                        context = ctx,
                        fileName = effectiveFileName,
                        subject = PdfEmailHelper.buildPdfEmailSubject(emailTitle, settings.school),
                        body = PdfEmailHelper.buildPdfEmailBody(
                            titleBn = emailTitle,
                            detailLines = listOf("শিক্ষার্থী সংখ্যা: ${bn(list.size.toString())} জন"),
                            schoolName = settings.school
                        ),
                        recipientEmail = recipientEmail,
                        onFeedback = vm::showMessage
                    ) { out ->
                        if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                            SingleTermReportPdfGen.write(
                                ctx = ctx,
                                students = list,
                                st = settings,
                                out = out,
                                term = singleTermReportTerm,
                                allStudents = students,
                                establishedYear = singleTermEstablishedYear,
                                showHeadmasterSignature = singleTermShowHeadmasterSignature,
                                watermarkConfig = singleTermWatermarkConfig,
                                showClassTeacherSignature = singleTermShowClassTeacherSignature,
                                fontConfig = singleTermFontConfig,
                                stepOptions = stepOptions
                            )
                        } else {
                            PdfGen.write(
                                ctx = ctx,
                                students = list,
                                st = settings,
                                out = out,
                                allStudents = students,
                                showClassHighest = includeClassHighest,
                                showSummaryTable = includeSummaryTable,
                                summaryColumns = summaryColumns,
                                showCoverAddress = showCoverAddress,
                                showHeadmasterSignature = bookletShowHeadmasterSignature,
                                showClassTeacherSignature = bookletShowClassTeacherSignature,
                                stepOptions = stepOptions
                            )
                        }
                    }
                } finally {
                    pdfExportingCount = null
                }
            }
        }
    }

    val requestPdfWithOption: (List<Student>, String) -> Unit = { list, fileName ->
        if (!permissions.canExportPdf) {
            vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
        } else if (list.isEmpty()) {
            vm.showMessage("PDF তৈরির জন্য কোনো শিক্ষার্থী নেই")
        } else {
            pendingPdfOptionPrompt = list to fileName
        }
    }

    val isAdmin = activeSchool.isAdmin(vm.currentUserId)
    val showCollaborationUi = !vm.isLocalPreviewMode && activeSchool.joinCode != "LOCAL"
    val isEditing = editingStudent != null
    val isSettings = section == NavSection.SETTINGS
    val isBlankSheet = section == NavSection.BLANK_SHEET
    val isSeatPlan = section == NavSection.SEAT_PLAN
    val isTabulation = section == NavSection.TABULATION
    val isResultSummary = section == NavSection.RESULT_SUMMARY
    val isTemplateMaker = section == NavSection.TEMPLATE_MAKER
    val isAdmitCard = section == NavSection.ADMIT_CARD
    val isTestimonial = section == NavSection.TESTIMONIAL
    val isMonthlyReturn = section == NavSection.MONTHLY_RETURN
    val isChildSurvey = section == NavSection.CHILD_SURVEY
    val isAttendance = section == NavSection.ATTENDANCE
    val isAgeCalc = section == NavSection.AGE_CALC
    val isPersonalLedger = section == NavSection.PERSONAL_LEDGER
    var ageCalcNumeralMode by rememberSaveable { mutableStateOf(AgeCalcNumeralMode.BENGALI) }
    val secondaryTitle = when {
        isSettings -> if (showCollaborationUi) "সেটিংস, সদস্য ও ব্যাকআপ" else "সেটিংস ও ব্যাকআপ"
        isBlankSheet -> "ফাঁকা ফর্ম / শিট PDF"
        isSeatPlan -> "আসন বিন্যাস (সিট প্ল্যান)"
        isTabulation -> "ফলাফল টেবিল (ট্যাবুলেশন)"
        isResultSummary -> "ফলাফল সারসংক্ষেপ"
        isTemplateMaker -> "টেমপ্লেট মেকার"
        isAdmitCard -> "প্রবেশপত্র (Admit Card)"
        isTestimonial -> "প্রশংসাপত্র / প্রত্যয়নপত্র মেকার"
        isMonthlyReturn -> "বিদ্যালয়ের মাসিক বিবরণী (রিটার্ন)"
        isChildSurvey -> "বার্ষিক শিশু জরিপ ও খানা"
        isAttendance -> "হাজিরা ও মাসিক উপস্থিতি"
        isAgeCalc -> "বয়স ও তারিখ ক্যালকুলেটর"
        isPersonalLedger -> "ব্যক্তিগত হিসাব খাতা"
        else -> null
    }
    val showPrimaryChrome = !isEditing && secondaryTitle == null
    val officeHubListState = rememberLazyListState()
    var rosterFabMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(section, isEditing) {
        if (section != NavSection.ROSTER || isEditing) {
            rosterFabMenuExpanded = false
        }
    }

    BackHandler(enabled = !isEditing && (section == NavSection.ROSTER || section == NavSection.SHEET || section == NavSection.OFFICE_HUB || section == NavSection.ASSISTANT)) {
        vm.navigate(NavSection.DASHBOARD)
    }

    BackHandler(enabled = !isEditing && (section == NavSection.STUDIO || section == NavSection.BLANK_SHEET || section == NavSection.SEAT_PLAN || section == NavSection.TABULATION || section == NavSection.RESULT_SUMMARY || section == NavSection.TEMPLATE_MAKER || section == NavSection.ADMIT_CARD || section == NavSection.TESTIMONIAL || section == NavSection.MONTHLY_RETURN || section == NavSection.CHILD_SURVEY || section == NavSection.ATTENDANCE || section == NavSection.AGE_CALC || section == NavSection.PERSONAL_LEDGER || section == NavSection.SETTINGS)) {
        vm.navigateBackFromTool()
    }

    BackHandler(enabled = rosterFabMenuExpanded && !isEditing && section == NavSection.ROSTER) {
        rosterFabMenuExpanded = false
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = SlateBg,
            topBar = {
                if (!isEditing && !isSettings && !isChildSurvey && !isAttendance) {
                    ResultMakerTopBar(
                        settings = settings,
                        activeSchool = activeSchool,
                        currentUserId = vm.currentUserId,
                        isLocalPreviewMode = vm.isLocalPreviewMode,
                        pendingRequestCount = joinRequests.size,
                        backupStatus = backupStatus,
                        viewedYear = selectedAcademicYear,
                        isViewingArchivedYear = isViewingArchivedYear,
                        isYearEditLocked = isYearEditLocked,
                        isArchivedYearUnlocked = isArchivedYearUnlocked,
                        appThemeMode = appThemeMode,
                        onSelectAppThemeMode = onSelectAppThemeMode,
                        onRequestUnlockYear = vm::requestUnlockArchivedYear,
                        onRelockYear = vm::relockArchivedYears,
                        secondaryTitle = secondaryTitle,
                        secondaryBackTag = when {
                            isBlankSheet -> "blank_sheet_back_btn"
                            isSeatPlan -> "seat_plan_back_btn"
                            isTabulation -> "tabulation_back_btn"
                            isAdmitCard -> "admit_card_back_btn"
                            isTestimonial -> "testimonial_back_btn"
                            isMonthlyReturn -> "monthly_return_back_btn"
                            isChildSurvey -> "child_survey_back_btn"
                            isAttendance -> "attendance_back_btn"
                            isAgeCalc -> "age_calc_back_btn"
                            else -> "settings_back_btn"
                        },
                        secondaryTrailingAction = if (isAgeCalc) {
                            {
                                val isBn = ageCalcNumeralMode == AgeCalcNumeralMode.BENGALI
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .clickable {
                                            ageCalcNumeralMode = if (isBn) AgeCalcNumeralMode.ENGLISH else AgeCalcNumeralMode.BENGALI
                                        }
                                        .testTag("age_calc_numeral_toggle")
                                ) {
                                    Surface(
                                        color = IndigoSoft,
                                        border = BorderStroke(1.dp, IndigoOffice.copy(alpha = 0.45f)),
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = if (isBn) "১২৩ / 123" else "123 / ১২৩",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = IndigoOffice,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        } else null,
                        onBackFromSecondary = vm::navigateBackFromTool,
                        onBackupNow = vm::backupNowAll,
                        onSyncNow = vm::syncDriveNow,
                        onOpenSettings = { vm.navigate(NavSection.SETTINGS) },
                        onOpenSchoolHub = onOpenSchoolHub,
                        onRequestSignOut = {
                            if (vm.isLocalPreviewMode) onSignOut() else askSignOut = true
                        }
                    )
                }
            },
            floatingActionButton = {
                val canAddStudent = permissions.canManageStudents && permissions.effectiveClasses().isNotEmpty()
                val canBirthCertScan = permissions.canManageStudents
                if (!isEditing && section == NavSection.ROSTER && (canAddStudent || canBirthCertScan)) {
                    val fabRotation by animateFloatAsState(
                        targetValue = if (rosterFabMenuExpanded) 45f else 0f,
                        animationSpec = tween(200),
                        label = "roster_fab_rotation"
                    )
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnimatedVisibility(
                            visible = rosterFabMenuExpanded,
                            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
                            exit = shrinkVertically(tween(150)) + fadeOut(tween(120))
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (canBirthCertScan) {
                                    RosterFabOptionItem(
                                        label = "জন্ম নিবন্ধন",
                                        icon = Icons.Rounded.QrCodeScanner,
                                        testTag = "roster_fab_opt_birth_cert_scan",
                                        onClick = {
                                            rosterFabMenuExpanded = false
                                            vm.openBirthCertScanner()
                                        }
                                    )
                                }
                                if (canAddStudent) {
                                    RosterFabOptionItem(
                                        label = "নতুন শিক্ষার্থী",
                                        icon = Icons.Rounded.PersonAdd,
                                        testTag = "roster_fab_opt_new_student",
                                        onClick = {
                                            rosterFabMenuExpanded = false
                                            vm.openNewStudentEditor(NavSection.ROSTER)
                                        }
                                    )
                                }
                            }
                        }

                        FloatingActionButton(
                            onClick = { rosterFabMenuExpanded = !rosterFabMenuExpanded },
                            containerColor = if (rosterFabMenuExpanded) TealContainer else TealPrimary,
                            contentColor = if (rosterFabMenuExpanded) TealDark else Color.White,
                            modifier = Modifier.testTag("roster_fab_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = if (rosterFabMenuExpanded) "মেনু বন্ধ করুন" else "যোগ ও ইমপোর্ট মেনু",
                                modifier = Modifier.rotate(fabRotation)
                            )
                        }
                    }
                }
            },
            bottomBar = {
                val imeOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                val hideBottomBarForIme = section == NavSection.ASSISTANT && imeOpen
                if (showPrimaryChrome && !useRail && !hideBottomBarForIme) {
                    Column {
                        HorizontalDivider(color = SlateOutline.copy(alpha = 0.7f), thickness = 0.75.dp)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            PRIMARY_NAV_ITEMS.forEach { item ->
                                val selected = section == item.section ||
                                    (item.section == NavSection.OFFICE_HUB && section == NavSection.STUDIO)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { vm.navigate(item.section) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.section.labelBn
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.shortLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            softWrap = false,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = TealDark,
                                        selectedTextColor = TealDark,
                                        indicatorColor = TealContainer,
                                        unselectedIconColor = SlateMuted,
                                        unselectedTextColor = SlateMuted
                                    ),
                                    modifier = Modifier.testTag("nav_bar_${item.section.route}")
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                if (showPrimaryChrome && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        PRIMARY_NAV_ITEMS.forEach { item ->
                            val selected = section == item.section ||
                                (item.section == NavSection.OFFICE_HUB && section == NavSection.STUDIO)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { vm.navigate(item.section) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.section.labelBn
                                    )
                                },
                                label = {
                                    Text(
                                        item.shortLabel,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = TealDark,
                                    selectedTextColor = TealDark,
                                    indicatorColor = TealContainer,
                                    unselectedIconColor = SlateMuted,
                                    unselectedTextColor = SlateMuted
                                ),
                                modifier = Modifier.testTag("nav_rail_${item.section.route}")
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        NavigationRailItem(
                            selected = isSettings,
                            onClick = { vm.navigate(NavSection.SETTINGS) },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = "সেটিংস") },
                            label = { Text("সেটিংস", fontSize = 11.sp) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = TealDark,
                                selectedTextColor = TealDark,
                                indicatorColor = TealContainer,
                                unselectedIconColor = SlateMuted,
                                unselectedTextColor = SlateMuted
                            ),
                            modifier = Modifier.testTag("nav_rail_settings")
                        )
                    }
                }

                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        val activeEdit = editingStudent
                        var lastEditingStudent by remember { mutableStateOf(activeEdit) }
                        if (activeEdit != null) {
                            lastEditingStudent = activeEdit
                        }

                        val primarySections = remember {
                            setOf(
                                NavSection.DASHBOARD,
                                NavSection.ROSTER,
                                NavSection.SHEET,
                                NavSection.OFFICE_HUB,
                                NavSection.ASSISTANT
                            )
                        }
                        AnimatedContent(
                            targetState = section,
                            transitionSpec = {
                                val enteringSecondary = initialState in primarySections && targetState !in primarySections
                                val exitingSecondary = initialState !in primarySections && targetState in primarySections
                                when {
                                    enteringSecondary ->
                                        (slideInHorizontally(tween(200)) { it / 10 } + fadeIn(tween(180)))
                                            .togetherWith(fadeOut(tween(130)))
                                    exitingSecondary ->
                                        (slideInHorizontally(tween(180)) { -it / 12 } + fadeIn(tween(170)))
                                            .togetherWith(slideOutHorizontally(tween(170)) { it / 10 } + fadeOut(tween(130)))
                                    else ->
                                        fadeIn(tween(160)).togetherWith(fadeOut(tween(120)))
                                }
                            },
                            label = "workspace_section_transition"
                        ) { targetSection ->
                            when (targetSection) {
                                NavSection.DASHBOARD -> DashboardScreen(
                                    students = students,
                                    settings = settings,
                                    selectedClass = cls,
                                    permissions = permissions,
                                    isAdmin = isAdmin,
                                    pendingRequestCount = joinRequests.size,
                                    backupStatus = backupStatus,
                                    includeClassHighest = includeClassHighest,
                                    onToggleClassHighest = vm::setIncludeClassHighestInReport,
                                    includeSummaryTable = includeSummaryTable,
                                    summaryColumns = summaryColumns,
                                    onToggleSummaryTable = vm::setIncludeSummaryTableInReport,
                                    onUpdateSummaryColumns = vm::setSummaryTableColumns,
                                    reportDesign = reportDesign,
                                    onChangeReportDesign = vm::setReportDesign,
                                    singleTerm = singleTermReportTerm,
                                    onChangeSingleTerm = vm::setSingleTermReportTerm,
                                    onOpenApprovals = { vm.navigate(NavSection.SETTINGS) },
                                    onOpenSettings = { vm.navigate(NavSection.SETTINGS) },
                                    onCsvImport = { vm.openCsvImport("") },
                                    onBasicStudentImport = { vm.openBasicStudentImport("") },
                                    onOpenBirthCertScan = vm::openBirthCertScanner,
                                    onBatchEdit = { vm.openBatchEdit(null) },
                                    onAiScan = vm::openAiScanner,
                                    onAllPdf = {
                                        val allowedCls = permissions.effectiveClasses().toSet()
                                        requestPdfWithOption(
                                            students.filter { it.cls in allowedCls }.sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll })),
                                            "সব-শ্রেণির-প্রতিবেদন.pdf"
                                        )
                                    },
                                    onOpenBlankSheetPdf = vm::openBlankSheetPdf,
                                    onOpenSeatPlanPdf = vm::openSeatPlanPdf,
                                    onOpenTabulationPdf = vm::openTabulationPdf,
                                    onOpenAdmitCardPdf = vm::openAdmitCardPdf,
                                    onOpenTestimonialPdf = vm::openTestimonialPdf,
                                    onOpenMonthlyReturnPdf = vm::openMonthlyReturnPdf,
                                    onOpenChildSurvey = vm::openChildSurvey,
                                    onOpenAttendance = vm::openAttendance,
                                    onOpenAgeCalculator = vm::openAgeCalculator,
                                    onPrintBatch = { batchList, jobName, stepOptions ->
                                        if (!permissions.canExportPdf) {
                                            vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                                        } else if (batchList.isEmpty()) {
                                            vm.showMessage("প্রিন্ট করার জন্য কোনো শিক্ষার্থী নির্বাচিত নেই")
                                        } else {
                                            printReportsByDesign(batchList, jobName, stepOptions)
                                        }
                                    },
                                    onExportBatchPdf = { batchList, fileName, stepOptions ->
                                        makePdf(batchList, fileName, stepOptions)
                                    },
                                    onEmailBatchPdf = { batchList, fileName, stepOptions ->
                                        emailReportsByDesign(batchList, fileName, stepOptions)
                                    },
                                    onBackupNowAll = vm::backupNowAll,
                                    onOpenStudent = { vm.openEditor(it, NavSection.DASHBOARD) },
                                    onPreviewStudent = { vm.openStudio(it.id) },
                                    onOpenSheetInClass = vm::openSheetForClass,
                                    onOpenOfficeHub = { vm.navigate(NavSection.OFFICE_HUB) },
                                    changeLogs = changeLogs,
                                    onRestoreChangeLog = vm::restoreChangeLogEntry,
                                    onEditChangeLogValue = vm::editChangeLogEntryValue,
                                    rawImportRecords = rawImportRecords,
                                    rawImportDriveStatus = rawImportDriveStatus,
                                    onSyncRawImportBackup = { vm.syncRawImportBackupWithDrive(interactive = true) },
                                    onDeleteRawImportRecord = vm::deleteRawImportRecord,
                                    statusMessage = snackbarMessage
                                )

                                NavSection.ROSTER -> RosterScreen(
                                    students = students,
                                    settings = settings,
                                    cls = cls,
                                    permissions = permissions,
                                    syncMeta = syncMeta,
                                    hasOverlayFab = permissions.canManageStudents,
                                    viewedYear = selectedAcademicYear,
                                    isViewingArchivedYear = isViewingArchivedYear,
                                    isYearEditLocked = isYearEditLocked,
                                    isArchivedYearUnlocked = isArchivedYearUnlocked,
                                    hasPromotionHistoryInYear = hasPromotionHistoryInYear,
                                    allLeaversAcrossYears = allLeaversAcrossYears,
                                    onRequestUnlockYear = vm::requestUnlockArchivedYear,
                                    onRelockYear = vm::relockArchivedYears,
                                    onSelectClass = vm::selectClass,
                                    onOpenStudent = { vm.openEditor(it, NavSection.ROSTER) },
                                    onNewStudentInClass = { targetCls ->
                                        vm.selectClass(targetCls)
                                        vm.openNewStudentEditor(NavSection.ROSTER)
                                    },
                                    onDeleteStudent = vm::deleteStudent,
                                    onPreviewStudent = { vm.openStudio(it.id) },
                                    onSaveClassRolls = vm::saveClassRollAssignments,
                                    onSaveRollChangePlan = vm::saveRollChangePlan,
                                    onSaveSingleRollChange = vm::saveSingleRollChangeDecision,
                                    onMarkStudentLeaver = vm::markStudentAsLeaver,
                                    onRestoreLeaver = vm::restoreLeaverToActiveClass,
                                    onOpenBirthCertScan = vm::openBirthCertScanner,
                                    onOpenCsvImport = { vm.openCsvImport("") },
                                    onOpenBasicImport = { vm.openBasicStudentImport("") },
                                    onBatchEdit = { vm.openBatchEdit(cls) },
                                    onShowMessage = vm::showMessage
                                )

                                NavSection.SHEET -> BulkSheetScreen(
                                    students = students,
                                    settings = settings,
                                    cls = cls,
                                    permissions = permissions,
                                    sheetState = bulkSheetState,
                                    onChangeMode = vm::setBulkSheetMode,
                                    onChangeTerm = vm::setBulkSheetTerm,
                                    onChangeSubKey = vm::setBulkSheetSubKey,
                                    onChangeNavDir = vm::setBulkSheetNavDir,
                                    onChangeUseBnDigits = vm::setBulkSheetUseBnDigits,
                                    onSelectClass = vm::selectClass,
                                    onUpsertStudent = vm::upsertStudent,
                                    onPatchStudentField = vm::patchStudentField,
                                    onOpenStudent = { vm.openEditor(it, NavSection.SHEET) },
                                    onClassPdf = {
                                        requestPdfWithOption(
                                            students.filter { it.cls == cls }.sortedBy { it.roll },
                                            "শ্রেণি-$cls-প্রতিবেদন.pdf"
                                        )
                                    },
                                    onEmailClassPdf = {
                                        emailReportsByDesign(
                                            students.filter { it.cls == cls }.sortedBy { it.roll },
                                            "শ্রেণি-$cls-প্রতিবেদন.pdf",
                                            BatchPdfStepOptions()
                                        )
                                    },
                                    onBatchEdit = { targetCls -> vm.openBatchEdit(targetCls) },
                                    onBatchPatchTraits = vm::batchUpdateTraits,
                                    onBatchPatchAttendance = vm::batchUpdateAttendance,
                                    onBatchPatchRemarks = vm::batchUpdateRemarks,
                                    onShowMessage = vm::showMessage,
                                    onAiScan = vm::openAiScanner,
                                    onOpenTabulationPdf = {
                                        vm.openTabulationPdfFromSheet(
                                            selectedClass = cls,
                                            mode = bulkSheetState.mode,
                                            term = bulkSheetState.term
                                        )
                                    }
                                )

                                NavSection.OFFICE_HUB -> OfficeHubScreen(
                                    students = students,
                                    settings = settings,
                                    selectedClass = cls,
                                    permissions = permissions,
                                    listState = officeHubListState,
                                    includeClassHighest = includeClassHighest,
                                    onToggleClassHighest = vm::setIncludeClassHighestInReport,
                                    includeSummaryTable = includeSummaryTable,
                                    summaryColumns = summaryColumns,
                                    onToggleSummaryTable = vm::setIncludeSummaryTableInReport,
                                    onUpdateSummaryColumns = vm::setSummaryTableColumns,
                                    reportDesign = reportDesign,
                                    onChangeReportDesign = vm::setReportDesign,
                                    singleTerm = singleTermReportTerm,
                                    onChangeSingleTerm = vm::setSingleTermReportTerm,
                                    onOpenStudio = { vm.openStudio(null) },
                                    onOpenTabulationPdf = vm::openTabulationPdf,
                                    onOpenResultSummaryPdf = vm::openResultSummaryPdf,
                                    onOpenTemplateMaker = vm::openTemplateMaker,
                                    onOpenAdmitCardPdf = vm::openAdmitCardPdf,
                                    onOpenSeatPlanPdf = vm::openSeatPlanPdf,
                                    onOpenBlankSheetPdf = vm::openBlankSheetPdf,
                                    onOpenMonthlyReturnPdf = vm::openMonthlyReturnPdf,
                                    onOpenTestimonialPdf = vm::openTestimonialPdf,
                                    onOpenChildSurvey = vm::openChildSurvey,
                                    onOpenAttendance = vm::openAttendance,
                                    onOpenAgeCalculator = vm::openAgeCalculator,
                                    onOpenPersonalLedger = vm::openPersonalLedger,
                                    onPrintBatch = { batchList, jobName, stepOptions ->
                                        if (!permissions.canExportPdf) {
                                            vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                                        } else if (batchList.isEmpty()) {
                                            vm.showMessage("প্রিন্ট করার জন্য কোনো শিক্ষার্থী নির্বাচিত নেই")
                                        } else {
                                            printReportsByDesign(batchList, jobName, stepOptions)
                                        }
                                    },
                                    onExportBatchPdf = { batchList, fileName, stepOptions ->
                                        makePdf(batchList, fileName, stepOptions)
                                    },
                                    onEmailBatchPdf = { batchList, fileName, stepOptions ->
                                        emailReportsByDesign(batchList, fileName, stepOptions)
                                    },
                                    onOpenSettings = { vm.navigate(NavSection.SETTINGS) },
                                    statusMessage = snackbarMessage
                                )

                                NavSection.STUDIO,
                                NavSection.BLANK_SHEET,
                                NavSection.SEAT_PLAN,
                                NavSection.TABULATION,
                                NavSection.RESULT_SUMMARY,
                                NavSection.TEMPLATE_MAKER,
                                NavSection.ADMIT_CARD,
                                NavSection.TESTIMONIAL,
                                NavSection.MONTHLY_RETURN,
                                NavSection.CHILD_SURVEY,
                                NavSection.ATTENDANCE,
                                NavSection.AGE_CALC,
                                NavSection.PERSONAL_LEDGER -> WorkspaceSecondaryToolSection(
                                    section = targetSection,
                                    vm = vm,
                                    ctx = ctx,
                                    students = students,
                                    settings = settings,
                                    activeSchool = activeSchool,
                                    permissions = permissions,
                                    backupStatus = backupStatus,
                                    cls = cls,
                                    studioStudentId = studioStudentId,
                                    includeClassHighest = includeClassHighest,
                                    includeSummaryTable = includeSummaryTable,
                                    summaryColumns = summaryColumns,
                                    showCoverAddress = showCoverAddress,
                                    reportDesign = reportDesign,
                                    singleTermReportTerm = singleTermReportTerm,
                                    singleTermEstablishedYear = singleTermEstablishedYear,
                                    singleTermShowHeadmasterSignature = singleTermShowHeadmasterSignature,
                                    singleTermShowClassTeacherSignature = singleTermShowClassTeacherSignature,
                                    singleTermWatermarkConfig = singleTermWatermarkConfig,
                                    singleTermFontConfig = singleTermFontConfig,
                                    bookletShowHeadmasterSignature = bookletShowHeadmasterSignature,
                                    bookletShowClassTeacherSignature = bookletShowClassTeacherSignature,
                                    tabulationLaunchOverride = tabulationLaunchOverride,
                                    signatureVersion = signatureVersion,
                                    onPrintReportsByDesign = printReportsByDesign,
                                    onMakePdf = makePdf,
                                    onEmailReportsByDesign = emailReportsByDesign,
                                    statusMessage = snackbarMessage,
                                    onLaunchBlankPdf = { pages, orientation, fileName ->
                                        pendingBlankPdfPages = pages
                                        pendingBlankPdfOrientation = orientation
                                        blankPdfLauncher.launch(fileName)
                                    },
                                    onEmailBlankPdf = { pages, orientation, fileName ->
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("ফাঁকা ফর্ম / শিট PDF", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "ফাঁকা ফর্ম / শিট",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(pages.size.toString())}টি"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                BlankSheetPdfGen.write(
                                                    ctx = ctx,
                                                    pages = pages,
                                                    settings = settings,
                                                    orientation = orientation,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchSeatPlanPdf = { pages, fileName ->
                                        pendingSeatPlanPdfPages = pages
                                        seatPlanPdfLauncher.launch(fileName)
                                    },
                                    onEmailSeatPlanPdf = { pages, fileName ->
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("আসন বিন্যাস PDF", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "পরীক্ষার আসন বিন্যাস",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(pages.size.toString())}টি"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                SeatPlanPdfGen.write(
                                                    ctx = ctx,
                                                    pages = pages,
                                                    settings = settings,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchTabulationPdf = { pages, fileName ->
                                        pendingTabulationPdfPages = pages
                                        tabulationPdfLauncher.launch(fileName)
                                    },
                                    onEmailTabulationPdf = { pages, fileName ->
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("ফলাফল টেবিল (ট্যাবুলেশন) PDF", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "ফলাফল টেবিল (ট্যাবুলেশন শিট)",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(pages.size.toString())}টি"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                TabulationPdfGen.write(
                                                    ctx = ctx,
                                                    pages = pages,
                                                    settings = settings,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    selectedAcademicYear = selectedAcademicYear,
                                    onLaunchResultSummaryPdf = { doc, fileName ->
                                        pendingResultSummaryPdf = doc
                                        resultSummaryPdfLauncher.launch(fileName)
                                    },
                                    onEmailResultSummaryPdf = { doc, fileName ->
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("ফলাফল সারসংক্ষেপ PDF", doc.schoolName),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = doc.titleLine,
                                                    detailLines = listOf("মোট পৃষ্ঠা: ১ পৃষ্ঠা (A4 পোর্ট্রেট)"),
                                                    schoolName = doc.schoolName
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                ResultSummaryPdfGen.write(
                                                    ctx = ctx,
                                                    doc = doc,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchTemplateMakerPdf = { doc, fileName ->
                                        pendingTemplateMakerPdf = doc
                                        templateMakerPdfLauncher.launch(fileName)
                                    },
                                    onEmailTemplateMakerPdf = { doc, fileName ->
                                        workspaceScope.launch {
                                            val pageCnt = doc.pages.size.coerceAtLeast(1)
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject(doc.template.name.ifBlank { "টেমপ্লেট PDF" }, settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = doc.template.name.ifBlank { "টেমপ্লেট মেকার" },
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(pageCnt.toString())} পৃষ্ঠা"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                TemplateMakerPdfGen.write(
                                                    ctx = ctx,
                                                    doc = doc,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchAdmitPdf = { pages, sigBmp, fileName ->
                                        pendingAdmitCardPdf = pages to sigBmp
                                        admitCardPdfLauncher.launch(fileName)
                                    },
                                    onEmailAdmitPdf = { pages, sigBmp, fileName ->
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("প্রবেশপত্র PDF", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "প্রবেশপত্র (Admit Card)",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(pages.size.toString())}টি"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                AdmitCardPdfGen.write(
                                                    ctx = ctx,
                                                    pages = pages,
                                                    settings = settings,
                                                    signatureBitmap = sigBmp,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchTestimonialPdf = { pages, sigBmp, customAssets, fileName ->
                                        pendingTestimonialPdf = Triple(pages, sigBmp, customAssets)
                                        testimonialPdfLauncher.launch(fileName)
                                    },
                                    onEmailTestimonialPdf = { pages, sigBmp, customAssets, fileName ->
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("প্রশংসাপত্র / প্রত্যয়নপত্র PDF", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "প্রশংসাপত্র / প্রত্যয়নপত্র",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(pages.size.toString())}টি"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                TestimonialPdfGen.write(
                                                    ctx = ctx,
                                                    pages = pages,
                                                    settings = settings,
                                                    students = students,
                                                    signatureBitmap = sigBmp,
                                                    out = out,
                                                    customAssets = customAssets
                                                )
                                            }
                                        }
                                    },
                                    onLaunchMonthlyReturnPdf = { resolved, fileName ->
                                        pendingMonthlyReturnPdf = resolved
                                        monthlyReturnPdfLauncher.launch(fileName)
                                    },
                                    onEmailMonthlyReturnPdf = { resolved, fileName ->
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("মাসিক রিটার্ন PDF", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "বিদ্যালয়ের মাসিক বিবরণী (রিটার্ন)",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ২ পৃষ্ঠা (Legal)"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                MonthlyReturnPdfGen.write(
                                                    ctx = ctx,
                                                    resolved = resolved,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    academicSessions = multiYearState.sessions,
                                    onLaunchChildSurveyPdf = { payload ->
                                        pendingChildSurveyPdf = payload
                                        childSurveyPdfLauncher.launch("Child_Survey_${payload.tables.surveyYear}.pdf")
                                    },
                                    onEmailChildSurveyPdf = { payload ->
                                        val yr = payload.tables.surveyYear
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = "Child_Survey_$yr.pdf",
                                                subject = PdfEmailHelper.buildPdfEmailSubject("বার্ষিক শিশু জরিপ PDF (${bn(yr.toString())})", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "বার্ষিক শিশু জরিপ সরকারি ছক (${bn(yr.toString())})",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(ChildSurveyPdfGen.pageCount(payload).toString())}টি"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                ChildSurveyPdfGen.write(
                                                    ctx = ctx,
                                                    payload = payload,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchChildSurveyRegisterPdf = { payload, fileName ->
                                        pendingChildSurveyRegisterPdf = payload
                                        childSurveyRegisterPdfLauncher.launch(fileName)
                                    },
                                    onEmailChildSurveyRegisterPdf = { payload, fileName ->
                                        val yr = payload.surveyYear
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("শিশু জরিপ তালিকা ফর্ম PDF (${bn(yr.toString())})", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "১৩ কলাম শিশু জরিপ ফর্ম (${bn(yr.toString())})",
                                                    detailLines = listOf("মোট পৃষ্ঠা: ${bn(ChildSurveyRegisterPdfGen.pageCount(payload).toString())}টি"),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                ChildSurveyRegisterPdfGen.write(
                                                    ctx = ctx,
                                                    payload = payload,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchChildSurveyHouseholdPdf = { payload, fileName ->
                                        pendingChildSurveyHouseholdPdf = payload
                                        childSurveyHouseholdPdfLauncher.launch(fileName)
                                    },
                                    onEmailChildSurveyHouseholdPdf = { payload, fileName ->
                                        val yr = payload.surveyYear
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("খানা-ভিত্তিক শিশু জরিপ ছক (${bn(yr.toString())})", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "খানা-ভিত্তিক শিশু জরিপ ছক — ${payload.layoutMode.labelBn} (${bn(yr.toString())})",
                                                    detailLines = listOf(
                                                        "মোট খানা: ${bn(payload.households.size.toString())}টি",
                                                        "মোট পৃষ্ঠা: ${bn(ChildSurveyHouseholdPdfGen.pageCount(payload).toString())}টি"
                                                    ),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                ChildSurveyHouseholdPdfGen.write(
                                                    ctx = ctx,
                                                    payload = payload,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchChildSurveyAgeReportPdf = { payload, fileName ->
                                        pendingChildSurveyAgeReportPdf = payload
                                        childSurveyAgeReportPdfLauncher.launch(fileName)
                                    },
                                    onEmailChildSurveyAgeReportPdf = { payload, fileName ->
                                        val r = payload.report
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("বয়সভিত্তিক জরিপ রিপোর্ট (${bn(r.surveyYear.toString())})", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "বয়সভিত্তিক শিশু জরিপ রিপোর্ট (${bn(r.surveyYear.toString())})",
                                                    detailLines = listOf(
                                                        "মোট খানা: ${bn(r.totalHouseholds.toString())}টি",
                                                        "মোট শিশু: ${bn(r.totalChildren.toString())} জন (ছেলে ${bn(r.totalBoys.toString())}, মেয়ে ${bn(r.totalGirls.toString())})",
                                                        "ঝরে পড়া: ${bn(r.dropoutTotal.toString())} জন"
                                                    ),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                ChildSurveyAgeReportPdfGen.write(
                                                    ctx = ctx,
                                                    payload = payload,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    onLaunchChildSurveyCsv = { fileName, csv ->
                                        pendingChildSurveyCsv = csv
                                        childSurveyCsvLauncher.launch(fileName)
                                    },
                                    onOpenChildSurveyBirthCertScanner = { onResult ->
                                        surveyBirthCertCallback = onResult
                                        vm.openBirthCertScannerForSurvey()
                                    },
                                    onLaunchAttendancePdf = { payload, fileName ->
                                        pendingAttendancePdf = payload
                                        attendancePdfLauncher.launch(fileName)
                                    },
                                    onEmailAttendancePdf = { payload, fileName ->
                                        val s = payload.summary
                                        workspaceScope.launch {
                                            PdfEmailHelper.exportAndEmailPdf(
                                                context = ctx,
                                                fileName = fileName,
                                                subject = PdfEmailHelper.buildPdfEmailSubject("মাসিক হাজিরা প্রতিবেদন (${s.monthTitleBn})", settings.school),
                                                body = PdfEmailHelper.buildPdfEmailBody(
                                                    titleBn = "মাসিক শিক্ষার্থী হাজিরা প্রতিবেদন — ${s.monthTitleBn}",
                                                    detailLines = listOf(
                                                        "কার্যদিবস: ${AttendanceEngine.formatCountBn(s.workingDays)} দিন",
                                                        "মোট শিক্ষার্থী: ${AttendanceEngine.formatCountBn(s.totalEnrolled.total)} জন",
                                                        "গড় উপস্থিতি: ${AttendanceEngine.formatDecimal1Bn(s.avgPresent.total)} জন (${AttendanceEngine.formatPercentBn(s.avgRatePct.totalPct)})"
                                                    ),
                                                    schoolName = settings.school
                                                ),
                                                onFeedback = vm::showMessage
                                            ) { out ->
                                                AttendancePdfGen.write(
                                                    ctx = ctx,
                                                    payload = payload,
                                                    out = out
                                                )
                                            }
                                        }
                                    },
                                    ageCalcNumeralMode = ageCalcNumeralMode
                                )

                                NavSection.ASSISTANT -> WorkspaceAssistantSection(
                                    vm = vm,
                                    students = students,
                                    cls = cls,
                                    permissions = permissions
                                )

                                NavSection.SETTINGS -> WorkspaceSettingsSection(
                                    vm = vm,
                                    students = students,
                                    settings = settings,
                                    activeSchool = activeSchool,
                                    permissions = permissions,
                                    joinRequests = joinRequests,
                                    backupStatus = backupStatus,
                                    appFontId = appFontId,
                                    appEnglishFontId = appEnglishFontId,
                                    appThemeMode = appThemeMode,
                                    onSelectAppFont = onSelectAppFont,
                                    onSelectAppEnglishFont = onSelectAppEnglishFont,
                                    onSelectAppThemeMode = onSelectAppThemeMode,
                                    onExportAllPdf = {
                                        val allowedCls = permissions.effectiveClasses().toSet()
                                        requestPdfWithOption(
                                            students.filter { it.cls in allowedCls }.sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll })),
                                            "সব-শ্রেণির-প্রতিবেদন.pdf"
                                        )
                                    },
                                    onEmailAllPdf = {
                                        val allowedCls = permissions.effectiveClasses().toSet()
                                        emailReportsByDesign(
                                            students.filter { it.cls in allowedCls }.sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll })),
                                            "সব-শ্রেণির-প্রতিবেদন.pdf",
                                            BatchPdfStepOptions()
                                        )
                                    },
                                    signatureVersion = signatureVersion,
                                    settingsFocusRequest = settingsFocusRequest,
                                    onSignOut = onSignOut
                                )
                            }
                        }

                        androidx.compose.animation.AnimatedVisibility(
                            visible = activeEdit != null,
                            enter = slideInHorizontally(tween(210)) { it / 10 } + fadeIn(tween(180)),
                            exit = slideOutHorizontally(tween(170)) { it / 10 } + fadeOut(tween(140)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            val editorStudent = activeEdit ?: lastEditingStudent
                            if (editorStudent != null) {
                                val effectiveEditorPermissions = remember(permissions, isYearEditLocked) {
                                    if (!isYearEditLocked) permissions
                                    else TeacherPermissions(
                                        allClasses = permissions.allClasses,
                                        allowedClasses = permissions.allowedClasses,
                                        allSubjects = false,
                                        allowedSubjects = emptyList(),
                                        canViewOtherSubjects = true,
                                        canManageStudents = false,
                                        canEditAttendance = false,
                                        canExportPdf = permissions.canExportPdf
                                    )
                                }
                                Surface(
                                    color = SlateBg,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    StudentEditorScreen(
                                        initialStudent = editorStudent,
                                        settings = settings,
                                        permissions = effectiveEditorPermissions,
                                        syncMeta = syncMeta[editorStudent.id],
                                        draftingRemarkTerm = draftingTerm,
                                        isGeminiConfigured = isGeminiConfigured,
                                        isNewStudent = students.none { it.id == editorStudent.id },
                                        allStudents = students,
                                        readOnlyLockBannerYear = if (isYearEditLocked) selectedAcademicYear else null,
                                        onRequestUnlock = if (isYearEditLocked) vm::requestUnlockArchivedYear else null,
                                        onAddCustomField = vm::addCustomField,
                                        onUpsertStudent = vm::upsertStudent,
                                        onDeleteStudent = vm::deleteStudent,
                                        onBack = vm::closeEditor,
                                        onPreview = { saved -> vm.openStudio(saved.id) },
                                        onPdf = { s -> requestPdfWithOption(listOf(s), "${s.name.ifBlank { "student" }}.pdf") },
                                        onEmailPdf = { s ->
                                            emailReportsByDesign(
                                                listOf(s),
                                                "${s.name.ifBlank { "student" }}.pdf",
                                                BatchPdfStepOptions()
                                            )
                                        },
                                        onDraftRemark = vm::draftRemark,
                                        onShowMessage = vm::showMessage
                                    )
                                }
                            }
                        }

                        if (rosterFabMenuExpanded && !isEditing && section == NavSection.ROSTER) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.22f))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { rosterFabMenuExpanded = false }
                            )
                        }
                    }
                }
            }
        }

        if (csvImportState.isOpen) {
            SmartCsvImportDialog(
                students = students,
                settings = settings,
                defaultCls = cls,
                initialText = csvImportState.initialText,
                sessionState = csvBridgeSession,
                onSessionStateChange = vm::updateCsvBridgeSession,
                onResolveRemoteTemplate = vm::resolveSheetTemplateRemote,
                onDismiss = vm::closeCsvImport,
                onImported = vm::applyCsvImport,
                onImportedGroup = vm::applyCsvImportGroup,
                onLogPreviewEdit = { rowCls, rowRoll, rowName, fType, fKey, fLabel, oldVal, newVal ->
                    vm.logPreviewFieldChange(
                        source = ChangeLogSource.CSV_PREVIEW,
                        cls = rowCls,
                        roll = rowRoll,
                        studentName = rowName,
                        fieldType = fType,
                        fieldKey = fKey,
                        fieldLabelBn = fLabel,
                        oldValue = oldVal,
                        newValue = newVal
                    )
                },
                onSaveRawImportText = { labelBn, rawCsv ->
                    vm.saveRawImportCopy(
                        source = com.kgps.result.backup.RawImportSource.SMART_CSV,
                        labelBn = labelBn,
                        rawText = rawCsv
                    )
                },
                onError = vm::showMessage
            )
        }

        if (basicStudentImportState.isOpen) {
            BasicStudentImportDialog(
                students = students,
                settings = settings,
                defaultCls = cls,
                initialText = basicStudentImportState.initialText,
                isAdmin = isAdmin,
                onDismiss = vm::closeBasicStudentImport,
                onImported = vm::applyCsvImport,
                onError = vm::showMessage
            )
        }

        if (batchEditOpen) {
            BatchStudentEditDialog(
                students = students,
                settings = settings,
                permissions = permissions,
                initialClassFilter = batchEditInitialClass,
                onDismiss = vm::closeBatchEdit,
                onApply = vm::batchUpdateStudents
            )
        }

        if (birthCertScanState.isOpen) {
            BirthCertScanDialog(
                state = birthCertScanState,
                students = students,
                settings = settings,
                permissions = permissions,
                isGeminiConfigured = isGeminiConfigured,
                onDismiss = {
                    surveyBirthCertCallback = null
                    vm.closeBirthCertScanner()
                },
                onOpenAiSettings = { vm.navigate(NavSection.SETTINGS) },
                onPickImageUri = { uri ->
                    vm.loadBirthCertImage(uri, autoScanAfterLoad = false, fromDocumentScanner = false)
                },
                onPickScannedUri = { uri ->
                    vm.loadBirthCertImage(uri, autoScanAfterLoad = false, fromDocumentScanner = true)
                },
                onSelectFilterMode = vm::setBirthCertFilterMode,
                onApplyQuadEdit = vm::applyBirthCertQuadEdit,
                onApplyInitialQuadEdit = vm::applyBirthCertInitialQuadEdit,
                onDismissInitialCrop = vm::dismissBirthCertInitialCrop,
                onRestoreOriginal = vm::restoreOriginalBirthCertImage,
                onRotateImage = vm::rotateBirthCertImage90,
                onClearImage = vm::clearBirthCertImage,
                onScanWithAi = vm::scanBirthCertWithAi,
                onParseOfflineText = vm::parseBirthCertTextOffline,
                onClearError = vm::clearBirthCertError,
                onSaveStudent = { edited, targetCls, targetRoll, targetRel, targetMob, existingId, extras ->
                    vm.saveBirthCertStudent(
                        edited = edited,
                        cls = targetCls,
                        roll = targetRoll,
                        religion = targetRel,
                        mobile = targetMob,
                        updateExistingStudentId = existingId,
                        extras = extras
                    )
                },
                surveyFillMode = birthCertSurveyFillMode,
                onApplyToSurvey = { edited, targetRel, targetMob, matchedStu ->
                    val cb = surveyBirthCertCallback
                    surveyBirthCertCallback = null
                    vm.closeBirthCertScanner()
                    cb?.invoke(edited, targetRel, targetMob, matchedStu)
                }
            )
        }
    }

    if (askSignOut) {
        AlertDialog(
            onDismissRequest = { askSignOut = false },
            title = { Text("সাইন আউট করবেন?") },
            text = { Text("আপনার সকল ডেটা ক্লাউডে নিরাপদ থাকবে। পুনরায় Google দিয়ে সাইন-ইন করলে সব ফিরে পাবেন।") },
            confirmButton = {
                Button(
                    onClick = {
                        askSignOut = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoseDanger),
                    modifier = Modifier.testTag("topbar_confirm_signout_btn")
                ) { Text("হ্যাঁ, সাইন আউট") }
            },
            dismissButton = {
                TextButton(onClick = { askSignOut = false }) { Text("বাতিল") }
            }
        )
    }

    pendingPdfOptionPrompt?.let { (targetList, targetFileName) ->
        val pagesPerStudent = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) 1 else 2
        AlertDialog(
            onDismissRequest = { pendingPdfOptionPrompt = null },
            title = { Text("রিপোর্ট PDF অপশন", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "${bn(targetList.size.toString())} জন শিক্ষার্থীর (${bn((targetList.size * pagesPerStudent).toString())} পৃষ্ঠা) PDF তৈরি হবে।",
                        fontSize = 13.sp,
                        color = SlateText
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("রিপোর্ট কার্ড ডিজাইন", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            ReportCardDesign.entries.forEach { design ->
                                val isSel = reportDesign == design
                                Surface(
                                    onClick = { vm.setReportDesign(design) },
                                    color = if (isSel) TealPrimary else SlateBg,
                                    border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("pdf_prompt_design_${design.id}")
                                ) {
                                    Text(
                                        text = design.shortBn,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSel) Color.White else SlateText,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                            Text("কোন প্রান্তিকের প্রতিবেদন?", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = SlateMuted)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                (1..3).forEach { termNum ->
                                    val isSel = singleTermReportTerm == termNum
                                    Surface(
                                        onClick = { vm.setSingleTermReportTerm(termNum) },
                                        color = if (isSel) TealSoft else SlateBg,
                                        border = BorderStroke(1.dp, if (isSel) TealPrimary else SlateOutline),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("pdf_prompt_term_$termNum")
                                    ) {
                                        Text(
                                            text = termNameBn(termNum),
                                            fontSize = 11.sp,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSel) TealDark else SlateText,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (reportDesign == ReportCardDesign.BOOKLET_4PAGE) {
                        Surface(
                            color = if (includeClassHighest) TealSoft else SlateBg,
                            border = BorderStroke(1.dp, if (includeClassHighest) TealPrimary.copy(alpha = 0.45f) else SlateMuted.copy(alpha = 0.25f)),
                            shape = RoundedCornerShape(9.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { vm.setIncludeClassHighestInReport(!includeClassHighest) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = includeClassHighest,
                                    onCheckedChange = vm::setIncludeClassHighestInReport,
                                    modifier = Modifier.testTag("pdf_prompt_class_highest_checkbox")
                                )
                                Column(Modifier.weight(1f).padding(end = 6.dp)) {
                                    Text(
                                        "৩য় পৃষ্ঠায় 'সর্বোচ্চ গড় নম্বর' কলাম যোগ করুন",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SlateText
                                    )
                                    Text(
                                        "চূড়ান্ত ফলাফলের অধীনে সর্বোচ্চ গড় নম্বর দেখাবে",
                                        fontSize = 11.sp,
                                        color = SlateMuted
                                    )
                                }
                            }
                        }

                        SummaryTableConfigCard(
                            includeSummaryTable = includeSummaryTable,
                            selectedColumns = summaryColumns,
                            onToggleInclude = vm::setIncludeSummaryTableInReport,
                            onUpdateColumns = vm::setSummaryTableColumns,
                            initiallyExpanded = true,
                            collapsibleWhenEnabled = true,
                            testTagPrefix = "pdf_prompt_summary"
                        )
                    }
                }
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            pendingPdfOptionPrompt = null
                            emailReportsByDesign(targetList, targetFileName, BatchPdfStepOptions())
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("pdf_prompt_email_btn")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ইমেইল")
                    }
                    Button(
                        onClick = {
                            pendingPdfOptionPrompt = null
                            makePdf(targetList, targetFileName, BatchPdfStepOptions())
                        },
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.heightIn(min = 44.dp).testTag("pdf_prompt_confirm_btn")
                    ) {
                        Text("PDF তৈরি")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingPdfOptionPrompt = null }) { Text("বাতিল") }
            }
        )
    }

    pdfExportingCount?.let { count ->
        val pagesPerStudent = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) 1 else 2
        val totalPages = if (pendingPdfStudents.isNotEmpty()) {
            if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) {
                pendingPdfStepOptions.singleTermPageCount(pendingPdfStudents)
            } else {
                pendingPdfStepOptions.bookletPageCount(pendingPdfStudents)
            }
        } else {
            count * pagesPerStudent
        }
        AlertDialog(
            onDismissRequest = {},
            title = { Text("PDF তৈরি হচ্ছে...", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp, color = TealPrimary)
                    Text(
                        "${bn(count.toString())} জন শিক্ষার্থীর (${bn(totalPages.toString())} পৃষ্ঠা) প্রতিবেদন প্রস্তুত করা হচ্ছে...",
                        fontSize = 13.sp,
                        color = SlateText
                    )
                }
            },
            confirmButton = {}
        )
    }

    pendingUnlockYearPrompt?.let { lockedYear ->
        TwoTierYearUnlockDialog(
            targetYear = lockedYear,
            onDismiss = vm::dismissUnlockArchivedYear,
            onUnlocked = vm::confirmUnlockArchivedYear
        )
    }

    if (promotionWizardOpen) {
        AcademicYearPromotionDialog(
            sourceYear = currentAcademicYear,
            students = students,
            settings = settings,
            onDismiss = vm::closePromotionWizard,
            onCommitPromotion = vm::commitPromotionToNewYear
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ResultMakerTopBar(
    settings: Settings,
    activeSchool: SchoolWorkspace,
    currentUserId: String,
    isLocalPreviewMode: Boolean,
    pendingRequestCount: Int,
    backupStatus: AutoBackupStatus,
    viewedYear: String,
    isViewingArchivedYear: Boolean,
    isYearEditLocked: Boolean,
    isArchivedYearUnlocked: Boolean,
    appThemeMode: AppThemeMode,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onRequestUnlockYear: () -> Unit,
    onRelockYear: () -> Unit,
    secondaryTitle: String?,
    secondaryBackTag: String,
    secondaryTrailingAction: (@Composable () -> Unit)? = null,
    onBackFromSecondary: () -> Unit,
    onBackupNow: () -> Unit,
    onSyncNow: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSchoolHub: () -> Unit,
    onRequestSignOut: () -> Unit
) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val hintPrefs = remember(ctx) { ctx.getSharedPreferences("kgps_ui_hints", Context.MODE_PRIVATE) }
    var menuOpen by remember { mutableStateOf(false) }
    var hintSeen by remember(hintPrefs) {
        mutableStateOf(hintPrefs.getBoolean("sync_backup_long_press_hint_seen", false))
    }
    var showSyncBackupHint by remember { mutableStateOf(false) }
    var backupTriggeredFlash by remember { mutableStateOf(false) }

    val markSyncBackupHintSeen = {
        if (!hintSeen) {
            hintSeen = true
            hintPrefs.edit().putBoolean("sync_backup_long_press_hint_seen", true).apply()
        }
        showSyncBackupHint = false
    }

    val isAdmin = activeSchool.isAdmin(currentUserId)
    val showCollaborationUi = !isLocalPreviewMode && activeSchool.joinCode != "LOCAL"
    val isSecondary = secondaryTitle != null

    LaunchedEffect(isSecondary, isLocalPreviewMode, hintSeen) {
        if (!isSecondary && !isLocalPreviewMode && !hintSeen) {
            delay(800L)
            if (!hintSeen) showSyncBackupHint = true
        } else {
            showSyncBackupHint = false
        }
    }
    LaunchedEffect(backupTriggeredFlash) {
        if (backupTriggeredFlash) {
            delay(2500L)
            backupTriggeredFlash = false
        }
    }

    val latestBackupMs = maxOf(
        backupStatus.lastLocalBackupMs,
        backupStatus.lastCsvBackupMs,
        backupStatus.lastDriveBackupMs
    )
    val tickerNowMs by produceState(initialValue = System.currentTimeMillis()) {
        while (true) {
            delay(30_000L)
            value = System.currentTimeMillis()
        }
    }
    val syncBadge = remember(backupStatus, tickerNowMs) {
        resolveTopSyncBadgeInfo(backupStatus, tickerNowMs)
    }

    val cardShape = RoundedCornerShape(18.dp)
    val cardSurfaceBrush = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surface,
            TealSoft.copy(alpha = 0.55f)
        )
    )
    val glowPrimary = TealPrimary.copy(alpha = 0.08f)
    val glowAccent = EmeraldGrade.copy(alpha = 0.07f)
    val bottomAccentBrush = Brush.horizontalGradient(
        colors = listOf(
            TealPrimary,
            EmeraldGrade,
            TealContainer
        )
    )

    val yrBg = when {
        isViewingArchivedYear && isYearEditLocked -> AmberBg
        isArchivedYearUnlocked -> RoseBg
        else -> TealSoft
    }
    val yrBorder = when {
        isViewingArchivedYear && isYearEditLocked -> AmberBorder
        isArchivedYearUnlocked -> RoseDanger.copy(alpha = 0.45f)
        else -> TealPrimary.copy(alpha = 0.28f)
    }
    val yrFg = when {
        isViewingArchivedYear && isYearEditLocked -> AmberNotice
        isArchivedYearUnlocked -> RoseDanger
        else -> TealDark
    }

    if (isSecondary) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = cardShape,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.90f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardSurfaceBrush)
                        .drawBehind {
                            drawCircle(
                                color = glowPrimary,
                                radius = size.height * 0.95f,
                                center = Offset(size.width * 0.94f, size.height * 0.15f)
                            )
                            drawCircle(
                                color = glowAccent,
                                radius = size.height * 0.55f,
                                center = Offset(size.width * 0.12f, size.height * 0.92f)
                            )
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onBackFromSecondary)
                                .testTag(secondaryBackTag)
                        ) {
                            Surface(
                                color = TealSoft,
                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.28f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "ফিরে যান",
                                        tint = TealDark,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.5.dp)
                        ) {
                            Text(
                                text = secondaryTitle ?: "",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                lineHeight = 17.sp,
                                letterSpacing = (-0.2).sp,
                                color = SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("top_bar_title")
                            )
                            Text(
                                text = "সেশন ${bn(viewedYear)}",
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = SlateMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (secondaryTrailingAction != null) {
                            secondaryTrailingAction()
                        } else {
                            Surface(
                                onClick = {
                                    if (isViewingArchivedYear) {
                                        if (isYearEditLocked) onRequestUnlockYear() else onRelockYear()
                                    }
                                },
                                enabled = isViewingArchivedYear,
                                color = yrBg,
                                border = BorderStroke(1.dp, yrBorder),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(24.dp)
                                    .testTag("top_bar_year_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    if (isViewingArchivedYear) {
                                        Icon(
                                            imageVector = if (isYearEditLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = if (isYearEditLocked) "লকড শিক্ষাবর্ষ" else "আনলক করা শিক্ষাবর্ষ",
                                            tint = yrFg,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isArchivedYearUnlocked) "${bn(viewedYear)} · লক" else bn(viewedYear),
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = yrFg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(bottomAccentBrush)
                    )
                }
            }
        }
        return
    }

    val statusDotColor = when {
        isLocalPreviewMode -> EmeraldGrade
        syncBadge.state == TopSyncBadgeState.SYNCED -> EmeraldGrade
        syncBadge.state == TopSyncBadgeState.SYNCING -> TealPrimary
        syncBadge.state == TopSyncBadgeState.PENDING || syncBadge.state == TopSyncBadgeState.NOT_SYNCED -> AmberNotice
        syncBadge.state == TopSyncBadgeState.ERROR -> RoseDanger
        else -> SlateMuted
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = cardShape,
            shadowElevation = 3.dp,
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.90f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardSurfaceBrush)
                    .drawBehind {
                        drawCircle(
                            color = glowPrimary,
                            radius = size.height * 0.95f,
                            center = Offset(size.width * 0.94f, size.height * 0.15f)
                        )
                        drawCircle(
                            color = glowAccent,
                            radius = size.height * 0.60f,
                            center = Offset(size.width * 0.06f, size.height * 0.95f)
                        )
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Box(modifier = Modifier.size(36.dp)) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Brush.linearGradient(colors = HeroTealGradientColors))
                                .border(
                                    width = 1.dp,
                                    color = Color.White.copy(alpha = 0.28f),
                                    shape = RoundedCornerShape(11.dp)
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(1.6.dp)
                                .clip(CircleShape)
                                .background(statusDotColor)
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Result Maker",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            lineHeight = 17.sp,
                            letterSpacing = (-0.3).sp,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.testTag("top_bar_title")
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Surface(
                                onClick = {
                                    if (isViewingArchivedYear) {
                                        if (isYearEditLocked) onRequestUnlockYear() else onRelockYear()
                                    }
                                },
                                enabled = isViewingArchivedYear,
                                color = yrBg,
                                border = BorderStroke(1.dp, yrBorder),
                                shape = RoundedCornerShape(7.dp),
                                modifier = Modifier
                                    .height(20.dp)
                                    .testTag("top_bar_year_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (isViewingArchivedYear) {
                                        Icon(
                                            imageVector = if (isYearEditLocked) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                            contentDescription = if (isYearEditLocked) "লকড শিক্ষাবর্ষ" else "আনলক করা শিক্ষাবর্ষ",
                                            tint = yrFg,
                                            modifier = Modifier.size(9.5.dp)
                                        )
                                    }
                                    Text(
                                        text = if (isArchivedYearUnlocked) "সেশন ${bn(viewedYear)} · লক" else "সেশন ${bn(viewedYear)}",
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = yrFg,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (isLocalPreviewMode) {
                                Surface(
                                    color = TealSoft,
                                    border = BorderStroke(1.dp, EmeraldGrade.copy(alpha = 0.35f)),
                                    shape = RoundedCornerShape(7.dp),
                                    modifier = Modifier
                                        .height(20.dp)
                                        .testTag("top_bar_last_sync_badge")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(EmeraldGrade)
                                        )
                                        Text(
                                            text = "প্রিভিউ",
                                            fontSize = 9.5.sp,
                                            lineHeight = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = EmeraldGrade,
                                            maxLines = 1
                                        )
                                    }
                                }
                            } else {
                                val badgeColors = if (backupTriggeredFlash) {
                                    Triple(TealSoft, TealPrimary.copy(alpha = 0.55f), TealDark)
                                } else when (syncBadge.state) {
                                    TopSyncBadgeState.SYNCING -> Triple(TealSoft, TealPrimary.copy(alpha = 0.45f), TealDark)
                                    TopSyncBadgeState.PENDING -> Triple(AmberBg, AmberBorder, AmberNotice)
                                    TopSyncBadgeState.SYNCED -> Triple(TealSoft, EmeraldGrade.copy(alpha = 0.38f), EmeraldGrade)
                                    TopSyncBadgeState.ERROR -> Triple(RoseBg, RoseDanger.copy(alpha = 0.4f), RoseDanger)
                                    TopSyncBadgeState.DISABLED -> Triple(SlateBg, SlateOutline, SlateMuted)
                                    TopSyncBadgeState.NOT_SYNCED -> Triple(AmberBg, AmberBorder, AmberNotice)
                                }
                                val badgeIcon = if (backupTriggeredFlash) {
                                    Icons.Rounded.Backup
                                } else when (syncBadge.state) {
                                    TopSyncBadgeState.SYNCING -> Icons.Rounded.Sync
                                    TopSyncBadgeState.PENDING -> Icons.Rounded.Schedule
                                    TopSyncBadgeState.SYNCED -> Icons.Rounded.CloudDone
                                    TopSyncBadgeState.ERROR -> Icons.Rounded.ErrorOutline
                                    TopSyncBadgeState.DISABLED -> Icons.Rounded.CloudOff
                                    TopSyncBadgeState.NOT_SYNCED -> Icons.Rounded.Sync
                                }
                                val badgeInteraction = remember { MutableInteractionSource() }
                                val isBadgePressed by badgeInteraction.collectIsPressedAsState()
                                val badgeScale by animateFloatAsState(
                                    targetValue = if (isBadgePressed) 0.93f else 1f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "sync_backup_badge_scale"
                                )
                                Box {
                                    Surface(
                                        color = badgeColors.first,
                                        border = BorderStroke(1.dp, badgeColors.second),
                                        shape = RoundedCornerShape(7.dp),
                                        modifier = Modifier
                                            .graphicsLayer {
                                                scaleX = badgeScale
                                                scaleY = badgeScale
                                            }
                                            .height(22.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .combinedClickable(
                                                interactionSource = badgeInteraction,
                                                indication = LocalIndication.current,
                                                onClickLabel = "দ্রুত ড্রাইভ সিঙ্ক",
                                                onLongClickLabel = "পূর্ণ ব্যাকআপ চালান",
                                                onClick = {
                                                    if (showSyncBackupHint) showSyncBackupHint = false
                                                    onSyncNow()
                                                },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    markSyncBackupHintSeen()
                                                    backupTriggeredFlash = true
                                                    onBackupNow()
                                                }
                                            )
                                            .testTag("top_bar_last_sync_badge")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            if (syncBadge.state == TopSyncBadgeState.SYNCING && !backupTriggeredFlash) {
                                                CircularProgressIndicator(
                                                    strokeWidth = 1.5.dp,
                                                    color = badgeColors.third,
                                                    modifier = Modifier.size(10.dp)
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = badgeIcon,
                                                    contentDescription = "সিঙ্ক (চেপে ধরুন: পূর্ণ ব্যাকআপ)",
                                                    tint = badgeColors.third,
                                                    modifier = Modifier.size(10.5.dp)
                                                )
                                            }
                                            Text(
                                                text = if (backupTriggeredFlash) "ব্যাকআপ…" else syncBadge.labelBn,
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = badgeColors.third,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(4.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (latestBackupMs > 0L) EmeraldGrade.copy(alpha = 0.8f)
                                                        else badgeColors.third.copy(alpha = 0.55f)
                                                    )
                                            )
                                        }
                                    }

                                    if (showSyncBackupHint) {
                                        Popup(
                                            alignment = Alignment.TopStart,
                                            offset = IntOffset(0, with(density) { 28.dp.roundToPx() }),
                                            properties = PopupProperties(
                                                focusable = false,
                                                dismissOnBackPress = false,
                                                dismissOnClickOutside = false
                                            )
                                        ) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.45f)),
                                                shape = RoundedCornerShape(10.dp),
                                                shadowElevation = 6.dp,
                                                modifier = Modifier
                                                    .clickable(onClick = markSyncBackupHintSeen)
                                                    .testTag("sync_backup_hint_tooltip")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Backup,
                                                        contentDescription = null,
                                                        tint = TealPrimary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = "ট্যাপ: সিঙ্ক · চেপে ধরুন: পূর্ণ ব্যাকআপ",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = SlateText,
                                                        maxLines = 1
                                                    )
                                                    Text(
                                                        text = "বুঝেছি",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = TealPrimary,
                                                        modifier = Modifier
                                                            .padding(start = 2.dp)
                                                            .testTag("sync_backup_hint_dismiss_btn")
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val isCurrentlyDark = AppThemeState.isDark
                    val quickNextMode = if (isCurrentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK

                    Surface(
                        color = SlateSurfaceVariant.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(13.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectAppThemeMode(quickNextMode)
                                },
                                color = if (isCurrentlyDark) AmberBg else TealSoft,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrentlyDark) AmberBorder else TealPrimary.copy(alpha = 0.32f)
                                ),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier
                                    .height(32.dp)
                                    .testTag("top_bar_theme_toggle_btn")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isCurrentlyDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (isCurrentlyDark) "ডে মোড চালু করুন" else "নাইট মোড চালু করুন",
                                        tint = if (isCurrentlyDark) AmberNotice else TealDark,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isCurrentlyDark) "ডে" else "নাইট",
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isCurrentlyDark) AmberNotice else TealDark,
                                        maxLines = 1
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(16.dp)
                                    .background(SlateOutline.copy(alpha = 0.85f))
                            )

                            Box {
                                IconButton(
                                    onClick = {
                                        if (showSyncBackupHint) showSyncBackupHint = false
                                        menuOpen = true
                                    },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .testTag("top_bar_menu_btn")
                                ) {
                                    Icon(
                                        Icons.Rounded.MoreVert,
                                        contentDescription = "মেনু",
                                        tint = SlateText,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                    val cycleNextMode = when (appThemeMode) {
                                        AppThemeMode.SYSTEM -> AppThemeMode.DARK
                                        AppThemeMode.DARK -> AppThemeMode.LIGHT
                                        AppThemeMode.LIGHT -> AppThemeMode.SYSTEM
                                    }
                                    DropdownMenuItem(
                                        text = {
                                            Text("থিম: ${appThemeMode.labelBn}")
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isCurrentlyDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                                contentDescription = null,
                                                tint = if (isCurrentlyDark) AmberNotice else TealPrimary
                                            )
                                        },
                                        trailingIcon = {
                                            Text(
                                                text = "পরিবর্তন",
                                                fontSize = 10.sp,
                                                color = SlateMuted
                                            )
                                        },
                                        onClick = {
                                            menuOpen = false
                                            onSelectAppThemeMode(cycleNextMode)
                                        },
                                        modifier = Modifier.testTag("menu_theme_mode_cycle_btn")
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                when {
                                                    showCollaborationUi && pendingRequestCount > 0 ->
                                                        "সেটিংস ও সদস্য (${bn(pendingRequestCount.toString())})"
                                                    showCollaborationUi -> "সেটিংস ও সদস্য"
                                                    else -> "সেটিংস ও ব্যাকআপ"
                                                }
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                Icons.Rounded.Settings,
                                                contentDescription = null,
                                                tint = TealPrimary
                                            )
                                        },
                                        onClick = { menuOpen = false; onOpenSettings() },
                                        modifier = Modifier.testTag("top_bar_settings_btn")
                                    )
                                    if (showCollaborationUi) {
                                        DropdownMenuItem(
                                            text = { Text("বিদ্যালয় পরিচিতি") },
                                            leadingIcon = {
                                                Icon(
                                                    Icons.Rounded.School,
                                                    contentDescription = null,
                                                    tint = SlateMuted
                                                )
                                            },
                                            onClick = { menuOpen = false; onOpenSchoolHub() },
                                            modifier = Modifier.testTag("menu_switch_school")
                                        )
                                    }
                                    HorizontalDivider()
                                    DropdownMenuItem(
                                        text = { Text("সাইন আউট", color = RoseDanger) },
                                        leadingIcon = {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Logout,
                                                contentDescription = null,
                                                tint = RoseDanger
                                            )
                                        },
                                        onClick = { menuOpen = false; onRequestSignOut() },
                                        modifier = Modifier.testTag("menu_sign_out")
                                    )
                                }
                            }
                        }
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(bottomAccentBrush)
                )
            }
        }
    }
}

@Composable
private fun RosterFabOptionItem(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 4.dp,
            shadowElevation = 4.dp,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, SlateOutline.copy(alpha = 0.7f))
        ) {
            Text(
                text = label,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = SlateText,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }
        SmallFloatingActionButton(
            onClick = onClick,
            containerColor = TealContainer,
            contentColor = TealDark
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun WorkspacePdfPermissionBlocked(
    title: String,
    body: String,
    onBack: () -> Unit
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Rounded.Lock, contentDescription = null, tint = AmberNotice, modifier = Modifier.size(36.dp))
        Text(
            text = title,
            fontWeight = FontWeight.Bold,
            fontSize = 15.sp,
            color = SlateText,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            text = body,
            fontSize = 12.sp,
            color = SlateMuted,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )
        Button(onClick = onBack) {
            Text("ফিরে যান")
        }
    }
}

@Composable
private fun WorkspaceSecondaryToolSection(
    section: NavSection,
    vm: ResultMakerViewModel,
    ctx: android.content.Context,
    students: List<Student>,
    settings: Settings,
    activeSchool: SchoolWorkspace?,
    permissions: TeacherPermissions,
    cls: Int,
    studioStudentId: String?,
    includeClassHighest: Boolean,
    includeSummaryTable: Boolean,
    summaryColumns: List<ReportSummaryColumn>,
    showCoverAddress: Boolean,
    reportDesign: ReportCardDesign,
    singleTermReportTerm: Int,
    singleTermEstablishedYear: String,
    singleTermShowHeadmasterSignature: Boolean,
    singleTermShowClassTeacherSignature: Boolean,
    singleTermWatermarkConfig: SingleTermWatermarkConfig,
    singleTermFontConfig: SingleTermFontConfig,
    bookletShowHeadmasterSignature: Boolean,
    bookletShowClassTeacherSignature: Boolean,
    tabulationLaunchOverride: TabulationLaunchOverride?,
    signatureVersion: Int,
    onPrintReportsByDesign: (List<Student>, String, BatchPdfStepOptions) -> Unit,
    onMakePdf: (List<Student>, String, BatchPdfStepOptions) -> Unit,
    onEmailReportsByDesign: (List<Student>, String, BatchPdfStepOptions) -> Unit = { _, _, _ -> },
    statusMessage: String? = null,
    onLaunchBlankPdf: (List<BlankSheetPageSpec>, BlankSheetOrientation, String) -> Unit,
    onEmailBlankPdf: (List<BlankSheetPageSpec>, BlankSheetOrientation, String) -> Unit = { _, _, _ -> },
    onLaunchSeatPlanPdf: (List<SeatPlanPageSpec>, String) -> Unit,
    onEmailSeatPlanPdf: (List<SeatPlanPageSpec>, String) -> Unit = { _, _ -> },
    onLaunchTabulationPdf: (List<TabulationPageSpec>, String) -> Unit,
    onEmailTabulationPdf: (List<TabulationPageSpec>, String) -> Unit = { _, _ -> },
    selectedAcademicYear: String = "",
    onLaunchResultSummaryPdf: (ResultSummaryDocumentSpec, String) -> Unit = { _, _ -> },
    onEmailResultSummaryPdf: (ResultSummaryDocumentSpec, String) -> Unit = { _, _ -> },
    onLaunchTemplateMakerPdf: (TemplateDocumentSpec, String) -> Unit = { _, _ -> },
    onEmailTemplateMakerPdf: (TemplateDocumentSpec, String) -> Unit = { _, _ -> },
    onLaunchAdmitPdf: (List<AdmitCardPageSpec>, Bitmap?, String) -> Unit,
    onEmailAdmitPdf: (List<AdmitCardPageSpec>, Bitmap?, String) -> Unit = { _, _, _ -> },
    onLaunchTestimonialPdf: (List<TestimonialPageSpec>, Bitmap?, TestimonialCustomAssets, String) -> Unit,
    onEmailTestimonialPdf: (List<TestimonialPageSpec>, Bitmap?, TestimonialCustomAssets, String) -> Unit = { _, _, _, _ -> },
    onLaunchMonthlyReturnPdf: (ResolvedMonthlyReturn, String) -> Unit,
    onEmailMonthlyReturnPdf: (ResolvedMonthlyReturn, String) -> Unit = { _, _ -> },
    academicSessions: List<AcademicYearSession> = emptyList(),
    onLaunchChildSurveyPdf: (ChildSurveyPdfPayload) -> Unit = {},
    onEmailChildSurveyPdf: (ChildSurveyPdfPayload) -> Unit = {},
    onLaunchChildSurveyRegisterPdf: (ChildSurveyRegisterPdfPayload, String) -> Unit = { _, _ -> },
    onEmailChildSurveyRegisterPdf: (ChildSurveyRegisterPdfPayload, String) -> Unit = { _, _ -> },
    onLaunchChildSurveyHouseholdPdf: (ChildSurveyHouseholdPdfPayload, String) -> Unit = { _, _ -> },
    onEmailChildSurveyHouseholdPdf: (ChildSurveyHouseholdPdfPayload, String) -> Unit = { _, _ -> },
    onLaunchChildSurveyAgeReportPdf: (ChildSurveyAgeReportPdfPayload, String) -> Unit = { _, _ -> },
    onEmailChildSurveyAgeReportPdf: (ChildSurveyAgeReportPdfPayload, String) -> Unit = { _, _ -> },
    onLaunchChildSurveyCsv: (String, String) -> Unit = { _, _ -> },
    onOpenChildSurveyBirthCertScanner: (((ExtractedBirthCertificate, String, String, Student?) -> Unit) -> Unit)? = null,
    onLaunchAttendancePdf: (AttendancePdfPayload, String) -> Unit = { _, _ -> },
    onEmailAttendancePdf: (AttendancePdfPayload, String) -> Unit = { _, _ -> },
    ageCalcNumeralMode: AgeCalcNumeralMode = AgeCalcNumeralMode.BENGALI,
    backupStatus: com.kgps.result.backup.AutoBackupStatus = com.kgps.result.backup.AutoBackupStatus()
) {
    when (section) {
        NavSection.STUDIO -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "রিপোর্ট কার্ড প্রিভিউ ও PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF ও রিপোর্ট কার্ড অনুমতি চালু করলে এখানে প্রিভিউ ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            val allowedCls = permissions.effectiveClasses().toSet()
            val allowedStudents = students.filter { it.cls in allowedCls }
            ReportStudioScreen(
                students = allowedStudents,
                allSchoolStudents = students,
                settings = settings,
                selectedId = studioStudentId,
                includeClassHighest = includeClassHighest,
                onToggleClassHighest = vm::setIncludeClassHighestInReport,
                includeSummaryTable = includeSummaryTable,
                summaryColumns = summaryColumns,
                onToggleSummaryTable = vm::setIncludeSummaryTableInReport,
                onUpdateSummaryColumns = vm::setSummaryTableColumns,
                showCoverAddress = showCoverAddress,
                onToggleCoverAddress = vm::setShowCoverAddressInReport,
                onSaveCoverAddress = vm::updateCoverAddress,
                reportDesign = reportDesign,
                onChangeReportDesign = vm::setReportDesign,
                singleTermReportTerm = singleTermReportTerm,
                onChangeSingleTermReportTerm = vm::setSingleTermReportTerm,
                singleTermEstablishedYear = singleTermEstablishedYear,
                onSaveSingleTermEstablishedYear = vm::setSingleTermEstablishedYear,
                singleTermShowHeadmasterSignature = singleTermShowHeadmasterSignature,
                onToggleSingleTermHeadmasterSignature = vm::setSingleTermShowHeadmasterSignature,
                singleTermShowClassTeacherSignature = singleTermShowClassTeacherSignature,
                onToggleSingleTermClassTeacherSignature = vm::setSingleTermShowClassTeacherSignature,
                singleTermWatermarkConfig = singleTermWatermarkConfig,
                onUpdateSingleTermWatermarkConfig = vm::setSingleTermWatermarkConfig,
                singleTermFontConfig = singleTermFontConfig,
                onUpdateSingleTermFontConfig = vm::setSingleTermFontConfig,
                bookletShowHeadmasterSignature = bookletShowHeadmasterSignature,
                onToggleBookletHeadmasterSignature = vm::setBookletShowHeadmasterSignature,
                bookletShowClassTeacherSignature = bookletShowClassTeacherSignature,
                onToggleBookletClassTeacherSignature = vm::setBookletShowClassTeacherSignature,
                signatureVersion = signatureVersion,
                onSignaturesChanged = vm::notifySignaturesChanged,
                onOpenSignatureHub = { clsId -> vm.openSignatureHubSettings(clsId) },
                onSelectId = vm::selectStudioStudent,
                onUpdateSettings = vm::updateSettings,
                onPrintStudent = { s ->
                    val termSuffix = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) "_${termNameBn(singleTermReportTerm)}" else ""
                    onPrintReportsByDesign(listOf(s), "${s.name.ifBlank { "Report" }}_${s.roll}$termSuffix", BatchPdfStepOptions())
                },
                onExportPdf = { s ->
                    val suffix = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) "-${termNameBn(singleTermReportTerm)}.pdf" else "-report.pdf"
                    onMakePdf(listOf(s), "${s.name.ifBlank { "student" }}$suffix", BatchPdfStepOptions())
                },
                onEmailStudent = { s ->
                    val suffix = if (reportDesign == ReportCardDesign.SINGLE_TERM_PORTRAIT) "-${termNameBn(singleTermReportTerm)}.pdf" else "-report.pdf"
                    onEmailReportsByDesign(listOf(s), "${s.name.ifBlank { "student" }}$suffix", BatchPdfStepOptions())
                },
                onPrintBatch = { batchList, jobName, stepOptions ->
                    if (batchList.isEmpty()) {
                        vm.showMessage("প্রিন্ট করার জন্য কোনো শিক্ষার্থী নির্বাচিত নেই")
                    } else {
                        onPrintReportsByDesign(batchList, jobName, stepOptions)
                    }
                },
                onExportBatchPdf = { batchList, fileName, stepOptions ->
                    onMakePdf(batchList, fileName, stepOptions)
                },
                onEmailBatchPdf = { batchList, fileName, stepOptions ->
                    onEmailReportsByDesign(batchList, fileName, stepOptions)
                },
                statusMessage = statusMessage,
                onBack = { vm.navigateBackFromTool() }
            )
        }

        NavSection.BLANK_SHEET -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "ফাঁকা ফর্ম / শিট PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে ফাঁকা ফর্ম / শিট PDF তৈরি করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            val savedCustomForms by vm.savedCustomForms.collectAsStateWithLifecycle()
            val allowedCls = permissions.effectiveClasses().toSet()
            val allowedStudents = students
                .filter { it.cls in allowedCls }
                .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 920.dp).fillMaxSize()) {
                    BlankSheetPdfScreen(
                        students = allowedStudents,
                        settings = settings,
                        permissions = permissions,
                        initialClass = cls,
                        onExportPdf = { pages, orientation, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("PDF তৈরির জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                vm.syncBlankSheetTemplates(pages)
                                onLaunchBlankPdf(pages, orientation, fileName)
                            }
                        },
                        onPrint = { pages, orientation, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("প্রিন্ট করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                vm.syncBlankSheetTemplates(pages)
                                BlankSheetPdfGen.print(
                                    ctx = ctx,
                                    pages = pages,
                                    settings = settings,
                                    orientation = orientation,
                                    jobName = jobName
                                )
                            }
                        },
                        onEmailPdf = { pages, orientation, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("ইমেইল করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                vm.syncBlankSheetTemplates(pages)
                                onEmailBlankPdf(pages, orientation, fileName)
                            }
                        },
                        onCacheTemplates = vm::cacheBlankSheetTemplatesLocally,
                        savedCustomForms = savedCustomForms,
                        onSyncCustomFormToResultCard = vm::syncCustomFormToResultCard,
                        onDeleteCustomForm = vm::deleteCustomFormRecord,
                        onBack = { vm.navigateBackFromTool() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.SEAT_PLAN -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "আসন বিন্যাস PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে পরীক্ষার আসন বিন্যাস তৈরি ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            val allowedCls = permissions.effectiveClasses().toSet()
            val allowedStudents = students
                .filter { it.cls in allowedCls }
                .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 920.dp).fillMaxSize()) {
                    SeatPlanPdfScreen(
                        students = allowedStudents,
                        settings = settings,
                        permissions = permissions,
                        initialClass = cls,
                        onExportPdf = { pages, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("PDF তৈরির জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onLaunchSeatPlanPdf(pages, fileName)
                            }
                        },
                        onPrint = { pages, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("প্রিন্ট করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                SeatPlanPdfGen.print(
                                    ctx = ctx,
                                    pages = pages,
                                    settings = settings,
                                    jobName = jobName
                                )
                            }
                        },
                        onEmailPdf = { pages, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("ইমেইল করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onEmailSeatPlanPdf(pages, fileName)
                            }
                        },
                        onBack = { vm.navigateBackFromTool() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.TABULATION -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "ফলাফল টেবিল PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে ট্যাবুলেশন শিট তৈরি ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            val allowedCls = permissions.effectiveClasses().toSet()
            val allowedStudents = students
                .filter { it.cls in allowedCls }
                .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 980.dp).fillMaxSize()) {
                    TabulationPdfScreen(
                        students = allowedStudents,
                        settings = settings,
                        permissions = permissions,
                        initialClass = cls,
                        onExportPdf = { pages, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("PDF তৈরির জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onLaunchTabulationPdf(pages, fileName)
                            }
                        },
                        onPrint = { pages, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("প্রিন্ট করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                TabulationPdfGen.print(
                                    ctx = ctx,
                                    pages = pages,
                                    settings = settings,
                                    jobName = jobName
                                )
                            }
                        },
                        onEmailPdf = { pages, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("ইমেইল করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onEmailTabulationPdf(pages, fileName)
                            }
                        },
                        onBack = { vm.navigateBackFromTool() },
                        launchOverride = tabulationLaunchOverride,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.RESULT_SUMMARY -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "ফলাফল সারসংক্ষেপ PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে ফলাফল সারসংক্ষেপ তৈরি ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 920.dp).fillMaxSize()) {
                    ResultSummaryPdfScreen(
                        students = students,
                        settings = settings,
                        academicSessions = academicSessions,
                        selectedAcademicYear = selectedAcademicYear.ifBlank { settings.year },
                        permissions = permissions,
                        signatureVersion = signatureVersion,
                        onExportPdf = { doc, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else {
                                onLaunchResultSummaryPdf(doc, fileName)
                            }
                        },
                        onPrint = { doc, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else {
                                ResultSummaryPdfGen.print(
                                    ctx = ctx,
                                    doc = doc,
                                    jobName = jobName
                                )
                            }
                        },
                        onEmailPdf = { doc, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else {
                                onEmailResultSummaryPdf(doc, fileName)
                            }
                        },
                        onOpenSignatureHub = { vm.openSignatureHubSettings() },
                        onShowMessage = vm::showMessage,
                        onBack = { vm.navigateBackFromTool() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.TEMPLATE_MAKER -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "টেমপ্লেট মেকার PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে নতুন টেমপ্লেট তৈরি ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 980.dp).fillMaxSize()) {
                    TemplateMakerScreen(
                        students = students,
                        settings = settings,
                        academicSessions = academicSessions,
                        selectedAcademicYear = selectedAcademicYear.ifBlank { settings.year },
                        permissions = permissions,
                        signatureVersion = signatureVersion,
                        onExportPdf = { doc, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else {
                                onLaunchTemplateMakerPdf(doc, fileName)
                            }
                        },
                        onPrint = { doc, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else {
                                TemplateMakerPdfGen.print(
                                    ctx = ctx,
                                    doc = doc,
                                    jobName = jobName
                                )
                            }
                        },
                        onEmailPdf = { doc, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else {
                                onEmailTemplateMakerPdf(doc, fileName)
                            }
                        },
                        onOpenSignatureHub = { vm.openSignatureHubSettings() },
                        onOpenAiSettings = { vm.openAiApiKeySettings() },
                        onShowMessage = vm::showMessage,
                        onBack = { vm.navigateBackFromTool() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.ADMIT_CARD -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "প্রবেশপত্র PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে প্রবেশপত্র তৈরি ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            val allowedCls = permissions.effectiveClasses().toSet()
            val allowedStudents = students
                .filter { it.cls in allowedCls }
                .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 920.dp).fillMaxSize()) {
                    AdmitCardPdfScreen(
                        students = allowedStudents,
                        settings = settings,
                        permissions = permissions,
                        initialClass = cls,
                        onExportPdf = { pages, sigBmp, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("PDF তৈরির জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onLaunchAdmitPdf(pages, sigBmp, fileName)
                            }
                        },
                        onPrint = { pages, sigBmp, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("প্রিন্ট করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                AdmitCardPdfGen.print(
                                    ctx = ctx,
                                    pages = pages,
                                    settings = settings,
                                    signatureBitmap = sigBmp,
                                    jobName = jobName
                                )
                            }
                        },
                        onEmailPdf = { pages, sigBmp, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("ইমেইল করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onEmailAdmitPdf(pages, sigBmp, fileName)
                            }
                        },
                        signatureVersion = signatureVersion,
                        onOpenSignatureHub = { clsId -> vm.openSignatureHubSettings(clsId) },
                        onBack = { vm.navigateBackFromTool() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.TESTIMONIAL -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "প্রশংসাপত্র PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে প্রশংসাপত্র তৈরি ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            val allowedCls = permissions.effectiveClasses().toSet()
            val allowedStudents = students
                .filter { it.cls in allowedCls }
                .sortedWith(compareBy({ classSortOrder(it.cls, settings) }, { it.roll }))
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 920.dp).fillMaxSize()) {
                    TestimonialPdfScreen(
                        students = allowedStudents,
                        settings = settings,
                        permissions = permissions,
                        initialClass = cls,
                        onExportPdf = { pages, sigBmp, customAssets, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("PDF তৈরির জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onLaunchTestimonialPdf(pages, sigBmp, customAssets, fileName)
                            }
                        },
                        onPrint = { pages, sigBmp, customAssets, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("প্রিন্ট করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                TestimonialPdfGen.print(
                                    ctx = ctx,
                                    pages = pages,
                                    settings = settings,
                                    students = allowedStudents,
                                    signatureBitmap = sigBmp,
                                    jobName = jobName,
                                    customAssets = customAssets
                                )
                            }
                        },
                        onEmailPdf = { pages, sigBmp, customAssets, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else if (pages.isEmpty()) {
                                vm.showMessage("ইমেইল করার জন্য কোনো পৃষ্ঠা নেই")
                            } else {
                                onEmailTestimonialPdf(pages, sigBmp, customAssets, fileName)
                            }
                        },
                        onSaveStudentProfiles = vm::saveTestimonialStudentProfiles,
                        isAdmin = activeSchool?.isAdmin(vm.currentUserId) ?: true,
                        onSaveClassTeacher = { clsId, teacherName ->
                            vm.updateSettings(
                                settings.copy(
                                    teachers = settings.teachers + (clsId to teacherName)
                                )
                            )
                            vm.showMessage("${classNameBn(clsId, settings)} শ্রেণির শিক্ষক সংরক্ষিত হয়েছে")
                        },
                        signatureVersion = signatureVersion,
                        onOpenSignatureHub = { clsId -> vm.openSignatureHubSettings(clsId) },
                        onBack = { vm.navigateBackFromTool() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.MONTHLY_RETURN -> if (!permissions.canExportPdf) {
            WorkspacePdfPermissionBlocked(
                title = "মাসিক রিটার্ন PDF তৈরির অনুমতি আপনার নেই",
                body = "অ্যাডমিন আপনার জন্য PDF অনুমতি চালু করলে এখান থেকে বিদ্যালয়ের মাসিক বিবরণী তৈরি ও প্রিন্ট করতে পারবেন।",
                onBack = { vm.navigateBackFromTool() }
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.widthIn(max = 960.dp).fillMaxSize()) {
                    MonthlyReturnScreen(
                        students = students,
                        settings = settings,
                        onExportPdf = { resolved, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                            } else {
                                onLaunchMonthlyReturnPdf(resolved, fileName)
                            }
                        },
                        onPrint = { resolved, jobName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                            } else {
                                MonthlyReturnPdfGen.print(
                                    ctx = ctx,
                                    resolved = resolved,
                                    jobName = jobName
                                )
                            }
                        },
                        onEmailPdf = { resolved, fileName ->
                            if (!permissions.canExportPdf) {
                                vm.showMessage("PDF ইমেইল করার অনুমতি আপনার নেই")
                            } else {
                                onEmailMonthlyReturnPdf(resolved, fileName)
                            }
                        },
                        onShowMessage = vm::showMessage,
                        onBack = { vm.navigateBackFromTool() },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        NavSection.CHILD_SURVEY -> Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.widthIn(max = 960.dp).fillMaxSize()) {
                ChildSurveyScreen(
                    students = students,
                    settings = settings,
                    academicSessions = academicSessions,
                    canExportPdf = permissions.canExportPdf,
                    onExportPdf = { payload ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                        } else {
                            onLaunchChildSurveyPdf(payload)
                        }
                    },
                    onExportRegisterPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                        } else {
                            onLaunchChildSurveyRegisterPdf(payload, fileName)
                        }
                    },
                    onExportHouseholdPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                        } else {
                            onLaunchChildSurveyHouseholdPdf(payload, fileName)
                        }
                    },
                    onExportAgeReportPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                        } else {
                            onLaunchChildSurveyAgeReportPdf(payload, fileName)
                        }
                    },
                    onEmailPdf = { payload ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF শেয়ার করার অনুমতি আপনার নেই")
                        } else {
                            onEmailChildSurveyPdf(payload)
                        }
                    },
                    onEmailRegisterPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF শেয়ার করার অনুমতি আপনার নেই")
                        } else {
                            onEmailChildSurveyRegisterPdf(payload, fileName)
                        }
                    },
                    onEmailHouseholdPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF শেয়ার করার অনুমতি আপনার নেই")
                        } else {
                            onEmailChildSurveyHouseholdPdf(payload, fileName)
                        }
                    },
                    onEmailAgeReportPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF শেয়ার করার অনুমতি আপনার নেই")
                        } else {
                            onEmailChildSurveyAgeReportPdf(payload, fileName)
                        }
                    },
                    onExportCsv = onLaunchChildSurveyCsv,
                    onOpenAiSettings = { vm.navigate(NavSection.SETTINGS) },
                    onOpenBirthCertScanner = onOpenChildSurveyBirthCertScanner,
                    onBack = vm::navigateBackFromTool
                )
            }
        }

        NavSection.ATTENDANCE -> Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.widthIn(max = 960.dp).fillMaxSize()) {
                AttendanceScreen(
                    students = students,
                    settings = settings,
                    onUpsertStudent = { st -> vm.upsertStudent(st) },
                    onExportPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF তৈরি করার অনুমতি আপনার নেই")
                        } else {
                            onLaunchAttendancePdf(payload, fileName)
                        }
                    },
                    onPrintPdf = { payload, jobName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("প্রিন্ট করার অনুমতি আপনার নেই")
                        } else {
                            AttendancePdfGen.print(ctx, payload, jobName)
                        }
                    },
                    onEmailPdf = { payload, fileName ->
                        if (!permissions.canExportPdf) {
                            vm.showMessage("PDF শেয়ার করার অনুমতি আপনার নেই")
                        } else {
                            onEmailAttendancePdf(payload, fileName)
                        }
                    },
                    onOpenMonthlyReturn = vm::openMonthlyReturnPdf,
                    backupStatus = backupStatus,
                    onSyncDriveNow = vm::syncDriveNow,
                    onRestoreDriveNow = vm::restoreAllFromDriveNow,
                    onBackupLocalNow = vm::backupLocalNow,
                    onBackupCsvNow = { vm.backupCsvNow(null) },
                    onShowMessage = vm::showMessage,
                    onBack = vm::navigateBackFromTool
                )
            }
        }

        NavSection.AGE_CALC -> Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(Modifier.widthIn(max = 920.dp).fillMaxSize()) {
                AgeDateCalculatorScreen(
                    students = students,
                    settings = settings,
                    allowedClassIds = permissions.effectiveClasses(activeClassIds(settings)),
                    numeralMode = ageCalcNumeralMode,
                    onShowMessage = vm::showMessage,
                    onBack = vm::navigateBackFromTool
                )
            }
        }

        NavSection.PERSONAL_LEDGER -> LedgerRootScreen(
            ownerId = vm.currentUserId.ifBlank { "local" },
            students = students,
            settings = settings,
            activeSchool = activeSchool,
            onShowMessage = vm::showMessage,
            onBack = vm::navigateBackFromTool
        )

        else -> Unit
    }
}

@Composable
private fun WorkspaceAssistantSection(
    vm: ResultMakerViewModel,
    students: List<Student>,
    cls: Int,
    permissions: TeacherPermissions
) {
    val aiState by vm.aiState.collectAsStateWithLifecycle()
    val isGeminiConfigured by vm.isGeminiConfigured.collectAsStateWithLifecycle()
    val geminiOrderedModels by vm.geminiOrderedModels.collectAsStateWithLifecycle()
    val geminiAvailableModels by vm.geminiAvailableModels.collectAsStateWithLifecycle()
    val geminiCustomModels by vm.geminiCustomModels.collectAsStateWithLifecycle()
    val geminiNewModelIds by vm.geminiNewModelIds.collectAsStateWithLifecycle()
    val geminiRefreshingModels by vm.geminiRefreshingModels.collectAsStateWithLifecycle()
    val geminiModelsError by vm.geminiModelsError.collectAsStateWithLifecycle()
    val geminiUsageByModel by vm.geminiUsageByModel.collectAsStateWithLifecycle()
    val geminiScanDelaySec by vm.geminiScanDelaySec.collectAsStateWithLifecycle()
    val savedCustomForms by vm.savedCustomForms.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()

    AiAssistantScreen(
        state = aiState,
        students = students,
        savedCustomForms = savedCustomForms,
        selectedClass = cls,
        permissions = permissions,
        isGeminiConfigured = isGeminiConfigured,
        settings = settings,
        orderedModels = geminiOrderedModels,
        availableModels = geminiAvailableModels,
        customModels = geminiCustomModels,
        newModelIds = geminiNewModelIds,
        refreshingModels = geminiRefreshingModels,
        modelsError = geminiModelsError,
        modelUsageById = geminiUsageByModel,
        scanDelaySec = geminiScanDelaySec,
        onSetScanDelaySec = vm::setGeminiScanDelaySeconds,
        onSetModelRpmLimit = vm::setGeminiModelRpmLimit,
        onToggleOrderedModel = vm::toggleOrderedGeminiModel,
        onRefreshModels = { vm.refreshGeminiModels(silent = false) },
        onSetOrderedModelSlot = vm::setOrderedGeminiModelSlot,
        onMoveOrderedModelSlot = vm::moveOrderedGeminiModel,
        onAddCustomModel = vm::addCustomGeminiModel,
        onRemoveCustomModel = vm::removeCustomGeminiModel,
        onOpenAiSettings = { vm.navigate(NavSection.SETTINGS) },
        onSetActiveTab = vm::setAiAssistantTab,
        onSetNumeralStyle = vm::setScannerNumeralStyle,
        onSetOnlyImportNewCells = vm::setOnlyImportNewCells,
        onSetModelMode = vm::setAiModelMode,
        onSetContextStudent = vm::setAiContextStudent,
        onClearChat = vm::clearAiChat,
        onSendChat = vm::sendChatMessage,
        onOpenCsvImport = { vm.openCsvImport("") },
        onPickMarksheetUri = vm::loadMarksheetImage,
        onPickMarksheetUris = vm::loadMarksheetImages,
        onPickScannedMarksheetUris = { uris -> vm.loadMarksheetImages(uris, fromDocumentScanner = true) },
        onFocusQueuedPage = vm::focusQueuedPage,
        onTogglePageConfirmed = vm::toggleQueuedPageConfirmed,
        onRemoveQueuedPage = vm::removeQueuedPage,
        onCancelScanQueue = vm::cancelMultiScanQueue,
        onClearImage = vm::clearMarksheetImage,
        onToggleDocumentEnhance = vm::setDocumentEnhanceMode,
        onSelectFilterMode = vm::setVisionFilterMode,
        onRotateImage = vm::rotateMarksheetImage90,
        onCropImage = vm::cropMarksheetImage,
        onApplyFullImageEdit = vm::applyMarksheetImageTransform,
        onApplyQuadImageEdit = vm::applyMarksheetImageQuadTransform,
        onApplyGalleryCropQuad = vm::applyGalleryCropQuad,
        onDismissGalleryCropQueue = vm::dismissGalleryCropQueue,
        onRestoreOriginalImage = vm::restoreOriginalMarksheetImage,
        onAnalyzeImage = vm::analyzeSelectedMarksheet,
        onApplyExtracted = { ext -> vm.applyExtractedMarksheet(ext) },
        onAnalyzeAutoSheet = { c, t, s, note, scope, kind ->
            vm.analyzeAutoSheet(c, t, s, note, scope, kind)
        },
        onAnalyzeClassSheet = { c, t, s, note, scope, kind ->
            vm.analyzeClassSheet(c, t, s, note, scope, kind)
        },
        onLoadSampleClassPreview = { c, t, s, scope, kind ->
            vm.loadSampleClassSheetPreview(c, t, s, scope, kind)
        },
        onUpdateClassSheetMeta = vm::updateClassSheetMeta,
        onUpdateClassSheetScope = vm::updateClassSheetScope,
        onUpdateClassSheetKind = vm::updateClassSheetKind,
        onUpdateClassSheetSharedWorkingDays = vm::updateClassSheetSharedWorkingDays,
        onUpdateClassSheetMonthWorkingDays = vm::updateClassSheetMonthWorkingDays,
        onToggleScannedRowSelected = vm::toggleScannedRowSelected,
        onSetAllScannedRowsSelected = vm::setAllScannedRowsSelected,
        onUpdateScannedRowField = vm::updateScannedRowField,
        onAddBlankScannedRow = vm::addBlankScannedRow,
        onRemoveScannedRow = vm::removeScannedRow,
        onMarkAllScannedIssuesVerified = vm::markAllScannedIssuesVerified,
        onDismissClassSheetPreview = vm::dismissClassSheetPreview,
        onSelectScannedGroup = vm::selectScannedGroup,
        onHideSavedGroupPreview = vm::hideSavedGroupPreview,
        onCommitClassSheet = vm::commitScannedClassSheet
    )
}

@Composable
private fun WorkspaceSettingsSection(
    vm: ResultMakerViewModel,
    students: List<Student>,
    settings: Settings,
    activeSchool: SchoolWorkspace?,
    permissions: TeacherPermissions,
    joinRequests: List<JoinRequestItem>,
    backupStatus: com.kgps.result.backup.AutoBackupStatus,
    appFontId: String,
    appEnglishFontId: String,
    appThemeMode: AppThemeMode,
    onSelectAppFont: (String) -> Unit,
    onSelectAppEnglishFont: (String) -> Unit,
    onSelectAppThemeMode: (AppThemeMode) -> Unit,
    onExportAllPdf: () -> Unit,
    onEmailAllPdf: () -> Unit = {},
    signatureVersion: Int,
    settingsFocusRequest: SettingsFocusRequest?,
    onSignOut: () -> Unit
) {
    val driveFiles by vm.driveFiles.collectAsStateWithLifecycle()
    val driveFilesLoading by vm.driveFilesLoading.collectAsStateWithLifecycle()
    val geminiApiKey by vm.geminiApiKey.collectAsStateWithLifecycle()
    val geminiOrderedModels by vm.geminiOrderedModels.collectAsStateWithLifecycle()
    val geminiAvailableModels by vm.geminiAvailableModels.collectAsStateWithLifecycle()
    val geminiCustomModels by vm.geminiCustomModels.collectAsStateWithLifecycle()
    val geminiNewModelIds by vm.geminiNewModelIds.collectAsStateWithLifecycle()
    val geminiRefreshingModels by vm.geminiRefreshingModels.collectAsStateWithLifecycle()
    val geminiModelsError by vm.geminiModelsError.collectAsStateWithLifecycle()
    val geminiTesting by vm.geminiTesting.collectAsStateWithLifecycle()
    val geminiTestStatus by vm.geminiTestStatus.collectAsStateWithLifecycle()
    val geminiTestSuccess by vm.geminiTestSuccess.collectAsStateWithLifecycle()
    val geminiUsageByModel by vm.geminiUsageByModel.collectAsStateWithLifecycle()
    val geminiScanDelaySec by vm.geminiScanDelaySec.collectAsStateWithLifecycle()
    val photoArchiveOpen by vm.photoArchiveOpen.collectAsStateWithLifecycle()
    val photoArchiveLoading by vm.photoArchiveLoading.collectAsStateWithLifecycle()
    val photoArchiveError by vm.photoArchiveError.collectAsStateWithLifecycle()
    val photoArchiveIndex by vm.photoArchiveIndex.collectAsStateWithLifecycle()
    val rawImportDriveStatus by vm.rawImportDriveStatus.collectAsStateWithLifecycle()
    val multiYearState by vm.multiYearState.collectAsStateWithLifecycle()
    val isViewingArchivedYear by vm.isViewingArchivedYear.collectAsStateWithLifecycle()
    val isYearEditLocked by vm.isYearEditLocked.collectAsStateWithLifecycle()

    SettingsScreen(
        students = students,
        settings = settings,
        currentUserId = vm.currentUserId,
        activeSchool = activeSchool,
        permissions = permissions,
        joinRequests = joinRequests,
        backupStatus = backupStatus,
        driveFiles = driveFiles,
        driveFilesLoading = driveFilesLoading,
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
        geminiScanDelaySec = geminiScanDelaySec,
        onSetGeminiScanDelaySec = vm::setGeminiScanDelaySeconds,
        appFontId = appFontId,
        appEnglishFontId = appEnglishFontId,
        appThemeMode = appThemeMode,
        onSelectAppFont = onSelectAppFont,
        onSelectAppEnglishFont = onSelectAppEnglishFont,
        onSelectAppThemeMode = onSelectAppThemeMode,
        onUpdateSettings = vm::updateSettings,
        onUpdateResultRules = vm::updateResultRules,
        multiYearState = multiYearState,
        isViewingArchivedYear = isViewingArchivedYear,
        isYearEditLocked = isYearEditLocked,
        onSelectAcademicYear = vm::selectAcademicYearForView,
        onSwitchOrCreateActiveYear = vm::switchOrCreateActiveYearFromSettings,
        onOpenPromotionWizard = vm::openPromotionWizard,
        onRequestUnlockYear = vm::requestUnlockArchivedYear,
        onRelockYear = vm::relockArchivedYears,
        onAddCustomField = vm::addCustomField,
        onRemoveCustomField = vm::removeCustomField,
        onRecoverOrphanToMother = vm::recoverOrphanKeyToMotherName,
        onRestoreOrphanCustomField = vm::restoreOrphanKeyAsCustomField,
        onAddCustomClass = vm::addCustomClass,
        onRemoveCustomClass = vm::removeCustomClass,
        onOpenCsvImport = { txt -> vm.openCsvImport(txt) },
        onOpenBasicImport = { vm.openBasicStudentImport("") },
        onRestoreBackupJson = vm::restoreBackupJson,
        onBuildBackupJson = vm::buildFullBackupJson,
        onExportAllPdf = onExportAllPdf,
        onEmailAllPdf = onEmailAllPdf,
        onResetSampleData = vm::resetSampleData,
        onClearAllStudents = vm::clearAllStudents,
        onExecuteDataReset = vm::executeDataReset,
        onRegenerateJoinCode = vm::regenerateJoinCode,
        onApproveJoinRequest = vm::approveJoinRequest,
        onRejectJoinRequest = vm::rejectJoinRequest,
        onUpdateMemberPermissions = vm::updateMemberPermissions,
        onUpdateMemberRole = vm::updateMemberRole,
        onRemoveMember = vm::removeMember,
        onLeaveSchool = vm::leaveActiveSchool,
        onToggleLocalAutoBackup = vm::toggleLocalAutoBackup,
        onSetLocalBackupFolder = vm::setLocalBackupFolder,
        onToggleDriveSync = vm::toggleDriveSync,
        onSelectDriveSyncIdleDelaySec = vm::setDriveSyncIdleDelaySec,
        onSyncDriveNow = vm::syncDriveNow,
        onRestoreAllFromDrive = vm::restoreAllFromDriveNow,
        photoArchiveOpen = photoArchiveOpen,
        photoArchiveLoading = photoArchiveLoading,
        photoArchiveError = photoArchiveError,
        photoArchiveIndex = photoArchiveIndex,
        onTogglePhotoSync = vm::togglePhotoSync,
        onSyncPhotosNow = { vm.syncPhotosNow(enableOnSuccess = true) },
        onImportPhotosFromDrive = vm::importPhotosFromDriveNow,
        onOpenPhotoArchive = vm::openPhotoArchive,
        rawImportDriveStatus = rawImportDriveStatus,
        onSelectRawImportRetentionDays = vm::setRawImportRetentionDays,
        onSyncRawImportBackup = { vm.syncRawImportBackupWithDrive(interactive = true) },
        onRefreshPhotoArchive = vm::refreshPhotoArchive,
        onClosePhotoArchive = vm::closePhotoArchive,
        onLoadPhotoArchiveThumbnail = vm::loadPhotoArchiveThumbnail,
        onLoadPhotoArchiveBytes = vm::loadPhotoArchiveBytes,
        onSaveArchivedPhotoToDevice = vm::saveArchivedPhotoToDevice,
        onDeletePhotoFromDrive = vm::deletePhotoFromDrive,
        onToggleDriveAutoBackup = vm::toggleDriveAutoBackup,
        onToggleSecondaryDriveBackup = vm::toggleSecondaryDriveBackup,
        onSelectSecondaryDriveAccount = vm::setSecondaryDriveAccount,
        onBackupSecondaryDriveNow = { vm.backupSecondaryDriveNow(enableOnSuccess = false) },
        onToggleCsvAutoBackup = vm::toggleCsvAutoBackup,
        onSetCsvBackupFolder = vm::setCsvBackupFolder,
        onSelectCsvHeaderStyle = vm::setCsvHeaderStyle,
        onSelectCsvBackupFormat = vm::setCsvBackupFormat,
        onUpdateBackupSchedule = vm::updateBackupSchedule,
        onUpdateBackupRetentionMode = vm::setBackupRetentionMode,
        onBackupNowAll = vm::backupNowAll,
        onBackupLocalNow = vm::backupLocalNow,
        onBackupDriveNow = vm::backupDriveNow,
        onBackupCsvNow = vm::backupCsvNow,
        onRestoreLocalSnapshot = vm::restoreLocalSnapshot,
        onLoadDriveBackups = vm::loadDriveBackupList,
        onRestoreFromDriveFile = vm::restoreFromDriveFile,
        onSaveGeminiConfig = { rawKey -> vm.saveGeminiConfig(rawKey) },
        onTestGeminiConnection = vm::testGeminiConnection,
        onRefreshGeminiModels = { rawKey -> vm.refreshGeminiModels(rawKey, silent = false) },
        onToggleOrderedGeminiModel = vm::toggleOrderedGeminiModel,
        onSetOrderedGeminiModelSlot = vm::setOrderedGeminiModelSlot,
        onMoveOrderedGeminiModel = vm::moveOrderedGeminiModel,
        onAddCustomGeminiModel = vm::addCustomGeminiModel,
        onRemoveCustomGeminiModel = vm::removeCustomGeminiModel,
        onClearGeminiApiKey = vm::clearGeminiApiKey,
        geminiUsageByModel = geminiUsageByModel,
        onSetGeminiModelRpmLimit = vm::setGeminiModelRpmLimit,
        onSignOut = onSignOut,
        onShowMessage = vm::showMessage,
        signatureVersion = signatureVersion,
        focusRequest = settingsFocusRequest,
        onConsumeFocusRequest = vm::consumeSettingsFocusRequest,
        onSignatureChanged = vm::notifySignaturesChanged,
        onBack = { vm.navigateBackFromTool() }
    )
}



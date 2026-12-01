package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.auth.switchGoogleAccount
import com.example.data.localization.AppLanguage
import com.example.data.localization.AppStrings
import com.example.data.localization.LedgerFormatter
import com.example.data.model.AppReleaseInfo
import com.example.data.model.AppThemeMode
import com.example.data.model.DashboardData
import com.example.data.model.PeriodMode
import com.example.data.model.PersonalTransaction
import com.example.data.model.TransactionCategory
import com.example.data.model.UiState
import com.example.data.model.YearlySummary
import com.example.data.repository.FirestoreLedgerDataSource
import com.example.data.repository.GuestLedgerDataSource
import com.example.data.repository.GuestToCloudSync
import com.example.data.repository.LedgerRepository
import com.example.notifications.NotificationHelper
import com.example.notifications.ReminderScheduler
import com.example.pdf.MonthlyPdfExporter
import com.example.ui.components.EntryMode
import com.example.ui.components.LedgerTopBar
import com.example.ui.components.QuickEntrySheet
import com.example.ui.components.SettingsSheet
import com.example.ui.components.SettleLoanDialog
import com.example.ui.components.SheetTarget
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.components.UpdateSourceDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MessScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.PdfReportScreen
import com.example.ui.screens.PersonalScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.theme.MessKhataTheme
import com.example.ui.viewmodel.LedgerViewModel
import com.example.update.AppUpdateChecker
import com.example.update.UpdateCheckResult
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlin.math.absoluteValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

private const val PREFS_NAME = "messkhata_prefs"
private const val KEY_LANG = "messkhata_lang"
private const val KEY_THEME_MODE = "messkhata_theme_mode"
private const val KEY_GUEST_MODE = "messkhata_guest_mode"
private const val KEY_ASKED_NOTIF_PERM = "asked_notif_perm_v1"

private enum class AppTab {
    OVERVIEW,
    MESS,
    PERSONAL,
    ROUTINE,
    PDF_REPORT
}

private sealed interface SessionMode {
    val sessionKey: String

    data class Authenticated(
        val uid: String,
        val displayName: String?,
        val email: String?
    ) : SessionMode {
        override val sessionKey: String = "auth_$uid"
    }

    data object Guest : SessionMode {
        override val sessionKey: String = "guest_local"
    }
}

class MainActivity : ComponentActivity() {
    private val pendingOpenTab = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        NotificationHelper.ensureChannels(this)
        pendingOpenTab.value = intent?.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)
        enableEdgeToEdge()
        setContent {
            val prefs = remember { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
            var themeMode by remember {
                mutableStateOf(
                    AppThemeMode.fromRaw(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.name))
                )
            }
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            MessKhataTheme(darkTheme = darkTheme) {
                val requestedTab by pendingOpenTab.collectAsStateWithLifecycle()
                AppNavigation(
                    requestedTab = requestedTab,
                    onConsumeRequestedTab = { pendingOpenTab.value = null },
                    onThemeModeChange = { next ->
                        themeMode = next
                        prefs.edit().putString(KEY_THEME_MODE, next.name).apply()
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingOpenTab.value = intent.getStringExtra(NotificationHelper.EXTRA_OPEN_TAB)
    }
}

@Composable
fun AppNavigation(
    requestedTab: String? = null,
    onConsumeRequestedTab: () -> Unit = {},
    onThemeModeChange: (AppThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var preAuthLanguage by remember {
        mutableStateOf(if (prefs.getString(KEY_LANG, "EN") == "BN") AppLanguage.BN else AppLanguage.EN)
    }
    var isGuestMode by remember {
        mutableStateOf(prefs.getBoolean(KEY_GUEST_MODE, false))
    }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                MainLedgerShell(
                    sessionMode = SessionMode.Authenticated(
                        uid = user.uid,
                        displayName = user.displayName,
                        email = user.email
                    ),
                    requestedTab = requestedTab,
                    onConsumeRequestedTab = onConsumeRequestedTab,
                    onThemeModeChange = onThemeModeChange,
                    onExitGuest = {},
                    onGoogleAuthCompleted = {
                        isGuestMode = false
                        prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                    }
                )
            }
        }

        isGuestMode -> {
            key(SessionMode.Guest.sessionKey) {
                MainLedgerShell(
                    sessionMode = SessionMode.Guest,
                    requestedTab = requestedTab,
                    onConsumeRequestedTab = onConsumeRequestedTab,
                    onThemeModeChange = onThemeModeChange,
                    onExitGuest = {
                        isGuestMode = false
                        prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                    },
                    onGoogleAuthCompleted = {
                        isGuestMode = false
                        prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                        currentUser = Firebase.auth.currentUser
                    }
                )
            }
        }

        else -> {
            AuthScreen(
                language = preAuthLanguage,
                onToggleLanguage = {
                    val next = if (preAuthLanguage == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
                    preAuthLanguage = next
                    prefs.edit().putString(KEY_LANG, next.name).apply()
                },
                onAuthSuccess = {
                    isGuestMode = false
                    prefs.edit().putBoolean(KEY_GUEST_MODE, false).apply()
                    currentUser = Firebase.auth.currentUser
                },
                onContinueAsGuest = {
                    isGuestMode = true
                    prefs.edit().putBoolean(KEY_GUEST_MODE, true).apply()
                }
            )
        }
    }
}

@Composable
private fun MainLedgerShell(
    sessionMode: SessionMode,
    requestedTab: String?,
    onConsumeRequestedTab: () -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onExitGuest: () -> Unit,
    onGoogleAuthCompleted: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val isGuestMode = sessionMode is SessionMode.Guest
    val authSession = sessionMode as? SessionMode.Authenticated

    val viewModel: LedgerViewModel = viewModel(
        key = sessionMode.sessionKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val prefs = app.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val dataSource = when (sessionMode) {
                    is SessionMode.Authenticated -> FirestoreLedgerDataSource(
                        repository = LedgerRepository(app),
                        userId = sessionMode.uid
                    )
                    SessionMode.Guest -> GuestLedgerDataSource(prefs)
                }
                LedgerViewModel(
                    dataSource = dataSource,
                    prefs = prefs
                )
            }
        }
    )

    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val routineAlertsEnabled by viewModel.routineAlertsEnabled.collectAsStateWithLifecycle()
    val routineLeadMinutes by viewModel.routineLeadMinutes.collectAsStateWithLifecycle()
    val strings = remember(language) { AppStrings(language) }

    LaunchedEffect(themeMode) {
        onThemeModeChange(themeMode)
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { AppTab.entries.size }
    )
    val activeTab = AppTab.entries[pagerState.currentPage]
    val scrollToTab: (AppTab) -> Unit = { targetTab ->
        scope.launch {
            pagerState.animateScrollToPage(
                page = targetTab.ordinal,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = 0.90f
                )
            )
        }
    }

    var periodMode by remember { mutableStateOf(PeriodMode.MONTHLY) }
    var sheetTarget by remember { mutableStateOf<SheetTarget?>(null) }
    var pendingSettleLoan by remember { mutableStateOf<PersonalTransaction?>(null) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showUpdateSourceDialog by remember { mutableStateOf(false) }
    var updateSourceConfig by remember {
        mutableStateOf(
            AppUpdateChecker.loadSourceConfig(
                context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            )
        )
    }
    var availableUpdate by remember { mutableStateOf<AppReleaseInfo?>(null) }
    var isCheckingUpdate by remember { mutableStateOf(false) }
    var pendingPdfData by remember { mutableStateOf<DashboardData?>(null) }
    var pendingPdfYearly by remember { mutableStateOf<YearlySummary?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var currentSoundTitle by remember(strings) {
        mutableStateOf(NotificationHelper.getNotificationSoundTitle(context, strings))
    }

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val data = result.data
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            NotificationHelper.setNotificationSoundUri(context, pickedUri)
            currentSoundTitle = NotificationHelper.getNotificationSoundTitle(context, strings)
            scope.launch {
                snackbarHostState.showSnackbar(strings.notifSoundUpdatedToast)
            }
        }
    }

    val triggerUpdateCheck: () -> Unit = {
        scope.launch {
            isCheckingUpdate = true
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val activeSource = AppUpdateChecker.loadSourceConfig(prefs)
            val result = AppUpdateChecker.checkForUpdate(
                repository = LedgerRepository(context.applicationContext),
                sourceConfig = activeSource
            )
            isCheckingUpdate = false
            when (result) {
                is UpdateCheckResult.UpdateAvailable -> {
                    showSettingsSheet = false
                    availableUpdate = result.release
                }
                is UpdateCheckResult.UpToDate -> {
                    snackbarHostState.showSnackbar(
                        "${strings.alreadyUpToDateToast} (v${result.currentVersionName})"
                    )
                }
                UpdateCheckResult.OfflineOrUnavailable -> {
                    snackbarHostState.showSnackbar(strings.updateOfflineToast)
                }
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (hasNotificationPermission) {
            NotificationHelper.ensureChannels(context)
            ReminderScheduler.scheduleNextClassAlarm(context)
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            hasNotificationPermission = true
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (!prefs.getBoolean(KEY_ASKED_NOTIF_PERM, false)) {
                prefs.edit().putBoolean(KEY_ASKED_NOTIF_PERM, true).apply()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(requestedTab) {
        when (requestedTab) {
            NotificationHelper.TAB_ROUTINE -> {
                scrollToTab(AppTab.ROUTINE)
                onConsumeRequestedTab()
            }
            NotificationHelper.TAB_PERSONAL -> {
                scrollToTab(AppTab.PERSONAL)
                onConsumeRequestedTab()
            }
        }
    }

    LaunchedEffect(routineAlertsEnabled, routineLeadMinutes) {
        NotificationHelper.ensureChannels(context)
        ReminderScheduler.scheduleNextClassAlarm(context)
    }

    LaunchedEffect(uiState) {
        (uiState as? UiState.Success)?.data?.let { d ->
            ReminderScheduler.syncLoanReminders(context, d.allPendingLoans)
        }
    }

    val accountLabel = when (sessionMode) {
        is SessionMode.Authenticated -> sessionMode.displayName ?: sessionMode.email ?: strings.defaultMeName
        SessionMode.Guest -> strings.guestProfileTitle
    }

    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val data = pendingPdfData
        val yearly = pendingPdfYearly
        pendingPdfData = null
        pendingPdfYearly = null
        if (uri != null && yearly != null) {
            val result = MonthlyPdfExporter.writeYearlyPdfToUri(
                context = context,
                uri = uri,
                yearly = yearly,
                strings = strings,
                accountLabel = accountLabel
            )
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) strings.yearlyPdfSavedMessage else strings.pdfErrorMessage
                )
            }
        } else if (uri != null && data != null) {
            val result = MonthlyPdfExporter.writePdfToUri(
                context = context,
                uri = uri,
                data = data,
                strings = strings,
                accountLabel = accountLabel
            )
            scope.launch {
                snackbarHostState.showSnackbar(
                    if (result.isSuccess) strings.pdfSavedMessage else strings.pdfErrorMessage
                )
            }
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(sessionMode) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val repository = LedgerRepository(context.applicationContext)
        if (sessionMode is SessionMode.Authenticated) {
            GuestToCloudSync.syncPendingGuestData(
                prefs = prefs,
                repository = repository,
                defaultMemberName = strings.defaultMeName
            )
            repository.forceSyncFromServer(sessionMode.uid)
            val remoteConfig = repository.fetchUpdateSourceConfig()
            val localConfig = AppUpdateChecker.loadSourceConfig(prefs)
            if (remoteConfig != null && (remoteConfig.first.isNotBlank() || remoteConfig.second.isNotBlank())) {
                val mergedRepo = remoteConfig.first.ifBlank { localConfig.githubRepo }
                val mergedUrl = remoteConfig.second.ifBlank { localConfig.jsonUrl }
                updateSourceConfig = AppUpdateChecker.saveSourceConfig(prefs, mergedRepo, mergedUrl)
            } else if (localConfig.githubRepo.isNotBlank() || localConfig.jsonUrl.isNotBlank()) {
                repository.saveUpdateSourceConfig(localConfig.githubRepo, localConfig.jsonUrl)
            }
        }
        val activeSource = AppUpdateChecker.loadSourceConfig(prefs)
        updateSourceConfig = activeSource
        val result = AppUpdateChecker.checkForUpdate(repository, activeSource)
        if (result is UpdateCheckResult.UpdateAvailable &&
            AppUpdateChecker.shouldAutoPrompt(prefs, result.release)
        ) {
            availableUpdate = result.release
        }
    }

    BackHandler(enabled = pagerState.currentPage != 0) {
        scrollToTab(AppTab.OVERVIEW)
    }

    val currentMonthKey = (uiState as? UiState.Success)?.data?.selectedMonthKey
        ?: LedgerFormatter.currentMonthKey()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                LedgerTopBar(
                    monthKey = currentMonthKey,
                    language = language,
                    strings = strings,
                    userEmail = authSession?.email,
                    isGuestMode = isGuestMode,
                    onPrevMonth = { viewModel.shiftMonth(-1) },
                    onNextMonth = { viewModel.shiftMonth(1) },
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onProfileClick = { showSettingsSheet = true }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { scrollToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab, strings)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab, strings),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (uiState is UiState.Success && activeTab != AppTab.PDF_REPORT && activeTab != AppTab.ROUTINE) {
                    FloatingActionButton(
                        onClick = {
                            val defaultMode = when (activeTab) {
                                AppTab.MESS -> EntryMode.DEPOSIT
                                AppTab.OVERVIEW, AppTab.PERSONAL, AppTab.ROUTINE, AppTab.PDF_REPORT -> EntryMode.EXPENSE
                            }
                            sheetTarget = SheetTarget.Create(defaultMode)
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_quick_add")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = strings.quickAddTitle)
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { scrollToTab(tab) },
                                icon = {
                                    Icon(
                                        imageVector = tabIcon(tab, selected),
                                        contentDescription = tabLabel(tab, strings)
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel(tab, strings),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.error
                                )
                                Spacer(Modifier.height(12.dp))
                                Button(onClick = { viewModel.selectToday() }) {
                                    Text(strings.retryLabel)
                                }
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            HorizontalPager(
                                state = pagerState,
                                beyondViewportPageCount = 1,
                                flingBehavior = PagerDefaults.flingBehavior(
                                    state = pagerState,
                                    snapPositionalThreshold = 0.25f
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .testTag("main_horizontal_pager")
                            ) { pageIndex ->
                                val tab = AppTab.entries[pageIndex]
                                val pageOffset = ((pagerState.currentPage - pageIndex) +
                                    pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                                val pageScale = lerp(0.985f, 1f, 1f - pageOffset)
                                val pageAlpha = lerp(0.92f, 1f, 1f - pageOffset)

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = pageScale
                                            scaleY = pageScale
                                            alpha = pageAlpha
                                        },
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    when (tab) {
                                        AppTab.OVERVIEW -> OverviewScreen(
                                            data = data,
                                            strings = strings,
                                            onOpenSheet = { sheetTarget = it },
                                            onDeletePersonal = { viewModel.deletePersonalTransaction(it) },
                                            onDeleteMess = { viewModel.deleteMessEntry(it) },
                                            onSettleLoan = { loanTx ->
                                                pendingSettleLoan = loanTx
                                            },
                                            onGoToMessMeals = { scrollToTab(AppTab.MESS) },
                                            onGoToPdfReport = { scrollToTab(AppTab.PDF_REPORT) },
                                            periodMode = periodMode,
                                            onPeriodModeChange = { periodMode = it },
                                            onShiftYear = { viewModel.shiftYear(it) },
                                            onSelectMonthKey = { viewModel.selectMonthKey(it) }
                                        )

                                        AppTab.MESS -> MessScreen(
                                            data = data,
                                            strings = strings,
                                            onShiftDate = { viewModel.shiftDate(it) },
                                            onSelectDate = { viewModel.selectDate(it) },
                                            onSelectToday = { viewModel.selectToday() },
                                            onAdjustMeal = { memberId, dateKey, meal, b, l, d ->
                                                viewModel.adjustMeal(memberId, dateKey, meal, b, l, d)
                                            },
                                            onSetCustomMealRate = { rate ->
                                                viewModel.setCustomMealRate(data.selectedMonthKey, rate)
                                            },
                                            onSetDailyMealRate = { dateKey, rate ->
                                                viewModel.setDailyMealRate(dateKey, rate)
                                            },
                                            onSaveMealCycle = { editingId, label, startKey, endKey, rate ->
                                                viewModel.saveMealCycle(editingId, label, startKey, endKey, rate)
                                            },
                                            onDeleteMealCycle = { cycleId ->
                                                viewModel.deleteMealCycle(cycleId)
                                            },
                                            onOpenSheet = { sheetTarget = it },
                                            onDeleteMessEntry = { viewModel.deleteMessEntry(it) }
                                        )

                                        AppTab.PERSONAL -> PersonalScreen(
                                            data = data,
                                            strings = strings,
                                            onOpenSheet = { sheetTarget = it },
                                            onDeletePersonal = { viewModel.deletePersonalTransaction(it) },
                                            onSettleLoan = { loanTx ->
                                                pendingSettleLoan = loanTx
                                            }
                                        )

                                        AppTab.ROUTINE -> RoutineScreen(
                                            strings = strings,
                                            routineAlertsEnabled = routineAlertsEnabled,
                                            routineLeadMinutes = routineLeadMinutes,
                                            hasNotificationPermission = hasNotificationPermission,
                                            onToggleAlerts = { viewModel.setRoutineAlertsEnabled(it) },
                                            onSelectLeadMinutes = { viewModel.setRoutineLeadMinutes(it) },
                                            onRequestNotificationPermission = requestNotificationPermission,
                                            onShowMessage = { msg ->
                                                scope.launch { snackbarHostState.showSnackbar(msg) }
                                            }
                                        )

                                        AppTab.PDF_REPORT -> PdfReportScreen(
                                            data = data,
                                            strings = strings,
                                            onSavePdf = {
                                                val yearly = data.yearlySummary
                                                if (periodMode == PeriodMode.YEARLY && yearly != null) {
                                                    pendingPdfYearly = yearly
                                                    pendingPdfData = null
                                                    createPdfLauncher.launch(
                                                        MonthlyPdfExporter.suggestedYearlyFileName(yearly.year)
                                                    )
                                                } else {
                                                    pendingPdfData = data
                                                    pendingPdfYearly = null
                                                    createPdfLauncher.launch(
                                                        MonthlyPdfExporter.suggestedFileName(data.selectedMonthKey)
                                                    )
                                                }
                                            },
                                            onSharePdf = {
                                                val yearly = data.yearlySummary
                                                val uriResult = if (periodMode == PeriodMode.YEARLY && yearly != null) {
                                                    MonthlyPdfExporter.createShareableYearlyPdfUri(
                                                        context = context,
                                                        yearly = yearly,
                                                        strings = strings,
                                                        accountLabel = accountLabel
                                                    )
                                                } else {
                                                    MonthlyPdfExporter.createShareablePdfUri(
                                                        context = context,
                                                        data = data,
                                                        strings = strings,
                                                        accountLabel = accountLabel
                                                    )
                                                }
                                                val subjectSuffix = if (periodMode == PeriodMode.YEARLY && yearly != null) {
                                                    yearly.year
                                                } else {
                                                    data.selectedMonthKey
                                                }
                                                uriResult.onSuccess { uri ->
                                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                        type = "application/pdf"
                                                        putExtra(Intent.EXTRA_STREAM, uri)
                                                        putExtra(
                                                            Intent.EXTRA_SUBJECT,
                                                            "${strings.appTitle} - $subjectSuffix"
                                                        )
                                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                    }
                                                    context.startActivity(
                                                        Intent.createChooser(shareIntent, strings.sharePdfLabel)
                                                    )
                                                }.onFailure {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar(strings.pdfErrorMessage)
                                                    }
                                                }
                                            },
                                            onOpenSheet = { sheetTarget = it },
                                            onDeletePersonal = { viewModel.deletePersonalTransaction(it) },
                                            onDeleteMess = { viewModel.deleteMessEntry(it) },
                                            onSettleLoan = { loanTx ->
                                                pendingSettleLoan = loanTx
                                            },
                                            periodMode = periodMode,
                                            onPeriodModeChange = { periodMode = it },
                                            onShiftYear = { viewModel.shiftYear(it) }
                                        )
                                    }
                                }
                            }

                            val activeSheet = sheetTarget
                            if (activeSheet != null) {
                                QuickEntrySheet(
                                    target = activeSheet,
                                    selectedMonthKey = data.selectedMonthKey,
                                    members = data.members,
                                    strings = strings,
                                    onDismiss = { sheetTarget = null },
                                    onSavePersonal = { id, type, cat, amt, note, dateMillis, wallet, dueDateMillis, loanSettled, settledDateMillis ->
                                        viewModel.savePersonalTransaction(
                                            editingId = id,
                                            type = type,
                                            category = cat,
                                            amount = amt,
                                            note = note,
                                            dateMillis = dateMillis,
                                            wallet = wallet,
                                            dueDateMillis = dueDateMillis,
                                            loanSettled = loanSettled,
                                            settledDateMillis = settledDateMillis
                                        )
                                    },
                                    onSaveMess = { id, entryType, title, memberId, amt, dateMillis, wallet ->
                                        viewModel.saveMessEntry(
                                            editingId = id,
                                            entryType = entryType,
                                            title = title,
                                            memberId = memberId,
                                            amount = amt,
                                            dateMillis = dateMillis,
                                            wallet = wallet
                                        )
                                    },
                                    onDeletePersonal = { viewModel.deletePersonalTransaction(it) },
                                    onDeleteMess = { viewModel.deleteMessEntry(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        val configuredSummary = updateSourceConfig.githubRepo.ifBlank { updateSourceConfig.jsonUrl }.ifBlank { null }
        SettingsSheet(
            isGuestMode = isGuestMode,
            displayName = authSession?.displayName,
            email = authSession?.email,
            themeMode = themeMode,
            language = language,
            currentSoundTitle = currentSoundTitle,
            currentVersionLabel = "v${BuildConfig.VERSION_NAME}",
            isCheckingUpdate = isCheckingUpdate,
            updateSourceSummary = configuredSummary,
            strings = strings,
            onDismiss = { showSettingsSheet = false },
            onGoogleSignIn = {
                showSettingsSheet = false
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = onGoogleAuthCompleted,
                    onAuthError = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    scope = scope,
                    onAuthCancelled = {}
                )
            },
            onSwitchGoogleAccount = {
                showSettingsSheet = false
                switchGoogleAccount(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = onGoogleAuthCompleted,
                    onAuthError = { msg ->
                        scope.launch { snackbarHostState.showSnackbar(msg) }
                    },
                    scope = scope,
                    onAuthCancelled = {}
                )
            },
            onSyncFromGoogle = if (!isGuestMode) {
                {
                    showSettingsSheet = false
                    scope.launch {
                        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        GuestToCloudSync.syncPendingGuestData(
                            prefs = prefs,
                            repository = LedgerRepository(context.applicationContext),
                            defaultMemberName = strings.defaultMeName
                        )
                        viewModel.syncWithGoogleCloud(
                            successMessage = strings.syncSuccessMessage,
                            offlineMessage = strings.syncOfflineQueuedHint
                        )
                    }
                }
            } else null,
            onSignOutOrExitGuest = {
                showSettingsSheet = false
                if (isGuestMode) {
                    onExitGuest()
                } else {
                    signOutUser(credentialManager, scope)
                }
            },
            onSelectThemeMode = { nextTheme ->
                viewModel.setThemeMode(nextTheme)
                onThemeModeChange(nextTheme)
            },
            onSelectLanguage = { nextLang ->
                viewModel.setLanguage(nextLang)
            },
            onPickNotificationSound = {
                val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                    putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                    putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                    NotificationHelper.getSavedNotificationSoundUri(context)?.let { existing ->
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                    }
                }
                runCatching { ringtonePickerLauncher.launch(intent) }.onFailure {
                    scope.launch { snackbarHostState.showSnackbar(strings.notifSoundChangeLabel) }
                }
            },
            onTestNotificationSound = {
                NotificationHelper.playTestNotificationSound(context)
            },
            onResetNotificationSound = {
                NotificationHelper.resetToDefaultNotificationSound(context)
                currentSoundTitle = NotificationHelper.getNotificationSoundTitle(context, strings)
                scope.launch { snackbarHostState.showSnackbar(strings.notifSoundUpdatedToast) }
            },
            onCheckForUpdate = { triggerUpdateCheck() },
            onConfigureUpdateSource = {
                showSettingsSheet = false
                showUpdateSourceDialog = true
            }
        )
    }

    if (showUpdateSourceDialog) {
        UpdateSourceDialog(
            initialGithubRepo = updateSourceConfig.githubRepo,
            initialJsonUrl = updateSourceConfig.jsonUrl,
            strings = strings,
            onSave = { repoInput, urlInput ->
                val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val saved = AppUpdateChecker.saveSourceConfig(prefs, repoInput, urlInput)
                updateSourceConfig = saved
                showUpdateSourceDialog = false
                scope.launch {
                    val repository = LedgerRepository(context.applicationContext)
                    if (sessionMode is SessionMode.Authenticated) {
                        repository.saveUpdateSourceConfig(saved.githubRepo, saved.jsonUrl)
                    }
                    snackbarHostState.showSnackbar(strings.updateSourceSavedToast)
                    if (saved.githubRepo.isNotBlank() || saved.jsonUrl.isNotBlank()) {
                        isCheckingUpdate = true
                        val result = AppUpdateChecker.checkForUpdate(repository, saved)
                        isCheckingUpdate = false
                        if (result is UpdateCheckResult.UpdateAvailable) {
                            availableUpdate = result.release
                        }
                    }
                }
            },
            onDismiss = { showUpdateSourceDialog = false }
        )
    }

    val updateRelease = availableUpdate
    if (updateRelease != null) {
        UpdateAvailableDialog(
            release = updateRelease,
            currentVersionName = BuildConfig.VERSION_NAME,
            strings = strings,
            onUpdateNow = {
                val opened = AppUpdateChecker.openUpdateLink(context, updateRelease.updateUrl)
                if (!opened) {
                    scope.launch {
                        snackbarHostState.showSnackbar(strings.updateOpenBrowserFailedToast)
                    }
                } else if (!updateRelease.mandatory) {
                    availableUpdate = null
                }
            },
            onDismiss = {
                val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                AppUpdateChecker.markDismissed(prefs, updateRelease)
                availableUpdate = null
            }
        )
    }

    val loanToSettle = pendingSettleLoan
    if (loanToSettle != null) {
        SettleLoanDialog(
            loan = loanToSettle,
            strings = strings,
            onConfirm = { wallet, settledAtMillis ->
                val toast = if (loanToSettle.transactionCategory == TransactionCategory.LOAN_TAKEN) {
                    strings.loanRepaidToast
                } else {
                    strings.loanMarkedSettledToast
                }
                viewModel.markLoanSettledAndRecordReturn(
                    loanTx = loanToSettle,
                    settledToast = toast,
                    wallet = wallet,
                    settledAtMillis = settledAtMillis
                )
                pendingSettleLoan = null
            },
            onDismiss = { pendingSettleLoan = null }
        )
    }
}

private fun tabLabel(tab: AppTab, strings: AppStrings): String = when (tab) {
    AppTab.OVERVIEW -> strings.navOverview
    AppTab.MESS -> strings.navMess
    AppTab.PERSONAL -> strings.navPersonal
    AppTab.ROUTINE -> strings.navRoutine
    AppTab.PDF_REPORT -> strings.navPdfReport
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.OVERVIEW -> if (selected) Icons.Rounded.Dashboard else Icons.Outlined.Dashboard
    AppTab.MESS -> if (selected) Icons.Rounded.Restaurant else Icons.Outlined.Restaurant
    AppTab.PERSONAL -> if (selected) Icons.Rounded.AccountBalanceWallet else Icons.Outlined.AccountBalanceWallet
    AppTab.ROUTINE -> if (selected) Icons.Rounded.Schedule else Icons.Outlined.Schedule
    AppTab.PDF_REPORT -> if (selected) Icons.Rounded.PictureAsPdf else Icons.Outlined.PictureAsPdf
}

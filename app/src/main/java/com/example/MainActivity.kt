package com.example

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.billing.PlayBillingUiState
import com.example.data.remote.AuthResult
import com.example.data.remote.configureAppCheck
import com.example.di.AppContainer
import com.example.domain.model.AiTool
import com.example.domain.model.AppThemeMode
import com.example.domain.model.UserProfile
import com.example.domain.model.WalletAccount
import com.example.domain.model.WalletTransaction
import com.example.service.ActivityTrackingService
import com.example.service.IsabiNotificationHelper
import com.example.ui.components.AppUpdateAvailableDialog
import com.example.ui.components.AppUpdateStatusBanner
import com.example.ui.components.EmergencyAssistanceDialog
import com.example.ui.components.AutoTrackingPromptHost
import com.example.ui.components.FacilityDetailBottomSheet
import com.example.ui.components.FacilitySubmissionBottomSheet
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.components.IsabiCareBottomBar
import com.example.ui.components.IsabiCareTopAppBar
import com.example.ui.components.IsabiModalDialog
import com.example.ui.components.IsabiSnackbarHost
import com.example.ui.components.MainTab
import com.example.ui.components.OfflineModeBanner
import com.example.ui.components.SubScreenTopBar
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.stringsFor
import com.example.domain.model.LoginActivityEntry
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AccountInfoScreen
import com.example.ui.screens.ActivitiesScreen
import com.example.ui.screens.ActivityHistoryScreen
import com.example.ui.screens.ActivityReviewScreen
import com.example.ui.screens.AiActivityCoachScreen
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AutoActivityTrackingScreen
import com.example.ui.screens.ContactSupportScreen
import com.example.ui.screens.ContributeScreen
import com.example.ui.screens.DeleteAccountScreen
import com.example.ui.screens.DonationScreen
import com.example.ui.screens.EmergencySetupScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.HomeMapScreen
import com.example.ui.screens.LegalPageType
import com.example.ui.screens.LegalScreen
import com.example.ui.screens.LoginActivityScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SosScreen
import com.example.ui.screens.SubscriptionScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.YouDashboardScreen
import com.example.ui.screens.YouTabLoggedOutScreen
import com.example.ui.screens.launchRateOnGooglePlay
import com.example.ui.theme.EmergencyRed
import com.example.ui.theme.IsabiCareTheme
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.ActivitiesViewModel
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.AuthProfileViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.TopSearchMode
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WalletUiControls
import com.example.ui.viewmodel.WalletViewModel
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

object SubRoutes {
    const val AUTO_ACTIVITY_TRACKING = "auto_activity_tracking"
    const val ACTIVITY_REVIEW = "activity_review"
    const val ACTIVITY_HISTORY = "activity_history"
    const val AI_ACTIVITY_COACH = "ai_activity_coach"
    const val WALLET = "wallet"
    const val ACCOUNT_INFO = "account_info"
    const val EMERGENCY_SETUP = "emergency_setup"
    const val SOS = "sos"
    const val SUBSCRIPTION = "subscription"
    const val DONATE = "donate"
    const val CONTRIBUTE = "contribute"
    const val SETTINGS = "settings"
    const val LOGIN_ACTIVITY = "login_activity"
    const val CONTACT_SUPPORT = "contact_support"
    const val DELETE_ACCOUNT = "delete_account"
    const val ABOUT = "about"
    const val LEGAL_PATTERN = "legal/{type}"
    fun legal(type: LegalPageType): String = "legal/${type.routeKey}"
    fun legal(isPrivacy: Boolean): String = if (isPrivacy) "legal/privacy" else "legal/terms"
}

data class PendingWalletDepositCallback(
    val status: String,
    val txRef: String?,
    val transactionId: String?
)

class MainActivity : FragmentActivity() {

    private lateinit var container: AppContainer
    private lateinit var mwaActivityResultSender: ActivityResultSender
    private val _walletDeepLink = MutableStateFlow<PendingWalletDepositCallback?>(null)
    private val _pendingNotificationRoute = MutableStateFlow<String?>(null)

    private val inAppUpdateLauncher: ActivityResultLauncher<IntentSenderRequest> =
        registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            if (::container.isInitialized) {
                container.appUpdateManager.onActivityUpdateFlowResult(result.resultCode)
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Initialize Firebase App Check BEFORE enableEdgeToEdge or any ViewModels/UI
        configureAppCheck(this, intent)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        IsabiNotificationHelper.createAllChannels(this)
        container = AppContainer(applicationContext)
        mwaActivityResultSender = ActivityResultSender(this)
        parseWalletDeepLink(intent)
        parseNotificationRoute(intent)

        container.appUpdateManager.checkForUpdates(userInitiated = false)
        container.pushNotificationManager.refreshFcmToken(userInitiated = false)

        setContent {
            val pendingDeposit by _walletDeepLink.asStateFlow().collectAsStateWithLifecycle()
            val pendingNotifRoute by _pendingNotificationRoute.asStateFlow().collectAsStateWithLifecycle()
            IsabiCareApp(
                activity = this,
                container = container,
                mwaActivityResultSender = mwaActivityResultSender,
                pendingDepositCallback = pendingDeposit,
                onConsumeDepositCallback = { _walletDeepLink.value = null },
                pendingNotificationRoute = pendingNotifRoute,
                onConsumeNotificationRoute = { _pendingNotificationRoute.value = null },
                onStartInAppUpdate = {
                    val launched = container.appUpdateManager.startInAppUpdate(inAppUpdateLauncher)
                    if (!launched) {
                        container.appUpdateManager.openPlayStoreListing(this)
                    }
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (::container.isInitialized) {
            container.playBillingManager.refreshPurchases(userInitiated = false)
            container.appUpdateManager.checkResumeState(inAppUpdateLauncher)
            container.pushNotificationManager.refreshPermissionStatus()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::container.isInitialized) {
            container.appUpdateManager.unregisterListener()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseWalletDeepLink(intent)
        parseNotificationRoute(intent)
    }

    private fun parseNotificationRoute(intent: Intent?) {
        val explicitRoute = intent?.getStringExtra(IsabiNotificationHelper.EXTRA_NAV_ROUTE)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val fromTracking = intent?.getStringExtra(ActivityTrackingService.EXTRA_FROM_TRACKING_NOTIFICATION)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
        val route = explicitRoute ?: if (fromTracking != null) "activities" else null
        if (route != null) {
            _pendingNotificationRoute.value = route
        }
    }

    private fun parseWalletDeepLink(intent: Intent?) {
        val data: Uri = intent?.data ?: return
        if (data.scheme == "isabicare" && data.host == "wallet") {
            val status = data.getQueryParameter("status")?.trim()?.lowercase().orEmpty()
            val txRef = com.example.data.remote.FlutterwaveConfig.sanitizeTxRef(
                data.getQueryParameter("tx_ref") ?: data.getQueryParameter("reference")
            )
            val transactionId = com.example.data.remote.FlutterwaveConfig.sanitizeTransactionId(
                data.getQueryParameter("transaction_id")
            )
            if (txRef != null || transactionId != null || status == "cancelled" || status == "failed") {
                _walletDeepLink.value = PendingWalletDepositCallback(
                    status = status,
                    txRef = txRef,
                    transactionId = transactionId
                )
            }
        }
    }
}

@Composable
private fun IsabiCareApp(
    activity: FragmentActivity,
    container: AppContainer,
    mwaActivityResultSender: ActivityResultSender,
    pendingDepositCallback: PendingWalletDepositCallback?,
    onConsumeDepositCallback: () -> Unit,
    pendingNotificationRoute: String? = null,
    onConsumeNotificationRoute: () -> Unit = {},
    onStartInAppUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val mainViewModel: MainViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    facilityRepository = container.facilityRepository,
                    aiRepository = container.aiRepository,
                    activityRepository = container.activityRepository,
                    preferencesManager = container.preferencesManager,
                    networkMonitor = container.networkMonitor,
                    pendingSyncDao = container.database.pendingSyncDao()
                )
            }
        }
    )
    val aiViewModel: AiViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AiViewModel(
                    aiRepository = container.aiRepository,
                    preferencesManager = container.preferencesManager,
                    authRepository = container.authRepository,
                    networkMonitor = container.networkMonitor
                )
            }
        }
    )
    val activitiesViewModel: ActivitiesViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ActivitiesViewModel(
                    activityRepository = container.activityRepository,
                    aiRepository = container.aiRepository,
                    authRepository = container.authRepository,
                    preferencesManager = container.preferencesManager,
                    networkMonitor = container.networkMonitor
                )
            }
        }
    )

    val mainUiState by mainViewModel.state.collectAsStateWithLifecycle()
    val allFacilities by mainViewModel.allFacilities.collectAsStateWithLifecycle()
    val filteredFacilities by mainViewModel.filteredFacilities.collectAsStateWithLifecycle()

    val aiUiState by aiViewModel.uiState.collectAsStateWithLifecycle()
    val aiMessages by aiViewModel.messages.collectAsStateWithLifecycle()

    val activitySummary by activitiesViewModel.summary.collectAsStateWithLifecycle()
    val activityLogs by activitiesViewModel.dailyLogs.collectAsStateWithLifecycle()
    val activitiesUiState by activitiesViewModel.uiState.collectAsStateWithLifecycle()
    val autoTrackingLive by activitiesViewModel.autoTrackingLive.collectAsStateWithLifecycle()
    val recordedActivitySessions by activitiesViewModel.recordedSessions.collectAsStateWithLifecycle()
    val unconfirmedActivitySessions by activitiesViewModel.unconfirmedSessions.collectAsStateWithLifecycle()

    val currentUser by container.authRepository.authStateFlow().collectAsStateWithLifecycle(
        initialValue = container.authRepository.currentUser
    )
    val signedInUid = currentUser?.uid
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val appUpdateState by container.appUpdateManager.state.collectAsStateWithLifecycle()
    val pushNotificationState by container.pushNotificationManager.state.collectAsStateWithLifecycle()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        container.pushNotificationManager.refreshPermissionStatus()
        if (granted) {
            container.pushNotificationManager.refreshFcmToken(userInitiated = false)
            mainViewModel.showMessage("Push notifications enabled.")
        } else {
            mainViewModel.showMessage("Notification permission denied. Enable anytime in System Settings.")
        }
    }

    val requestNotificationPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !IsabiNotificationHelper.isRuntimePermissionGranted(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else if (!IsabiNotificationHelper.hasNotificationPermission(context)) {
            IsabiNotificationHelper.openSystemNotificationSettings(context)
        } else {
            container.pushNotificationManager.refreshPermissionStatus()
        }
    }

    // Silent sign-in once on launch, refresh offline tile stats, sync auto activity monitor, and request Android 13+ notification permission once
    LaunchedEffect(Unit) {
        mainViewModel.refreshCachedTileCount(context)
        activitiesViewModel.syncAutoMonitorOnLaunch(context)
        container.authRepository.attemptAutoSignIn(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            pushNotificationState.masterEnabled &&
            !IsabiNotificationHelper.isRuntimePermissionGranted(context)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    LaunchedEffect(pushNotificationState.tokenStatusMessage) {
        val msg = pushNotificationState.tokenStatusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            container.pushNotificationManager.clearTokenStatusMessage()
        }
    }

    // Surface snackbar messages from MainViewModel & ActivitiesViewModel
    LaunchedEffect(mainUiState.snackbarMessage) {
        val msg = mainUiState.snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearSnackbar()
        }
    }
    LaunchedEffect(activitiesUiState.transientMessage) {
        val msg = activitiesUiState.transientMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            activitiesViewModel.clearMessages()
        }
    }

    // Scope AuthProfileViewModel & WalletViewModel strictly to authenticated user's UID
    // while keeping a SINGLE NavHost below so auth changes never reset navigation state.
    val authProfileVm: AuthProfileViewModel? = if (signedInUid != null) {
        key(signedInUid) {
            viewModel(
                key = "profile_$signedInUid",
                factory = viewModelFactory {
                    initializer {
                        AuthProfileViewModel(
                            userRepository = container.userRepository,
                            authRepository = container.authRepository,
                            playBillingManager = container.playBillingManager,
                            currentUserId = signedInUid,
                            displayName = currentUser?.displayName,
                            email = currentUser?.email
                        )
                    }
                }
            )
        }
    } else null

    val walletVm: WalletViewModel? = if (signedInUid != null) {
        key(signedInUid) {
            viewModel(
                key = "wallet_$signedInUid",
                factory = viewModelFactory {
                    initializer {
                        WalletViewModel(
                            walletRepository = container.walletRepository,
                            preferencesManager = container.preferencesManager,
                            mwaCoordinator = container.solanaMwaCoordinator,
                            currentUserId = signedInUid,
                            displayName = currentUser?.displayName,
                            email = currentUser?.email
                        )
                    }
                }
            )
        }
    } else null

    val profileState: UiState<UserProfile?> = if (authProfileVm != null) {
        authProfileVm.profileState.collectAsStateWithLifecycle().value
    } else UiState.Loading

    val profileStatus: String? = if (authProfileVm != null) {
        authProfileVm.statusMessage.collectAsStateWithLifecycle().value
    } else null

    val isProfileSaving: Boolean = if (authProfileVm != null) {
        authProfileVm.isSaving.collectAsStateWithLifecycle().value
    } else false

    val billingState: PlayBillingUiState = if (authProfileVm != null) {
        authProfileVm.billingState.collectAsStateWithLifecycle().value
    } else PlayBillingUiState()

    val loginActivityState: UiState<List<LoginActivityEntry>> = if (authProfileVm != null) {
        authProfileVm.loginActivityState.collectAsStateWithLifecycle().value
    } else UiState.Loading

    val isClearingLoginHistory: Boolean = if (authProfileVm != null) {
        authProfileVm.isClearingLoginHistory.collectAsStateWithLifecycle().value
    } else false

    val isDeletingAccount: Boolean = if (authProfileVm != null) {
        authProfileVm.isDeletingAccount.collectAsStateWithLifecycle().value
    } else false

    val deleteAccountError: String? = if (authProfileVm != null) {
        authProfileVm.deleteAccountError.collectAsStateWithLifecycle().value
    } else null

    val walletState: UiState<WalletAccount?> = if (walletVm != null) {
        walletVm.walletState.collectAsStateWithLifecycle().value
    } else UiState.Loading

    val transactionsState: UiState<List<WalletTransaction>> = if (walletVm != null) {
        walletVm.transactionsState.collectAsStateWithLifecycle().value
    } else UiState.Loading

    val walletControls: WalletUiControls = if (walletVm != null) {
        walletVm.controls.collectAsStateWithLifecycle().value
    } else WalletUiControls()

    val userProfile = (profileState as? UiState.Success)?.data
    val walletAccount = (walletState as? UiState.Success)?.data

    LaunchedEffect(profileStatus) {
        if (!profileStatus.isNullOrBlank()) {
            snackbarHostState.showSnackbar(profileStatus)
            authProfileVm?.clearStatusMessage()
        }
    }
    LaunchedEffect(billingState.statusMessage) {
        val msg = billingState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            authProfileVm?.clearBillingStatusMessage()
        }
    }
    LaunchedEffect(walletControls.actionMessage) {
        val msg = walletControls.actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Long
            )
            val lower = msg.lowercase()
            if (lower.contains("credited") || lower.contains("confirmed") ||
                lower.contains("withdrawal") || lower.contains("transfer") ||
                lower.contains("sent ") || lower.contains("refunded")
            ) {
                container.pushNotificationManager.notifyWalletEvent(
                    title = "IsabiCare Wallet",
                    body = msg
                )
            }
            walletVm?.clearActionMessage()
        }
    }

    val darkTheme = when (mainUiState.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val showGlobalChrome = MainTab.entries.any { it.route == currentRoute }

    fun navigateToMainTab(tab: MainTab) {
        navController.navigate(tab.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingNotificationRoute) {
        val target = pendingNotificationRoute ?: return@LaunchedEffect
        when (target.lowercase()) {
            "wallet" -> navController.navigate(SubRoutes.WALLET) { launchSingleTop = true }
            "sos" -> navController.navigate(SubRoutes.SOS) { launchSingleTop = true }
            "settings" -> navController.navigate(SubRoutes.SETTINGS) { launchSingleTop = true }
            "auto_tracking" -> navController.navigate(SubRoutes.AUTO_ACTIVITY_TRACKING) { launchSingleTop = true }
            "activity_review" -> navController.navigate(SubRoutes.ACTIVITY_REVIEW) { launchSingleTop = true }
            "ai" -> navigateToMainTab(MainTab.AI)
            "explore" -> navigateToMainTab(MainTab.EXPLORE)
            "activities" -> navigateToMainTab(MainTab.ACTIVITIES)
            else -> navigateToMainTab(MainTab.HOME)
        }
        onConsumeNotificationRoute()
    }

    val triggerGoogleSignIn: () -> Unit = {
        if (mainUiState.isOfflineMode) {
            mainViewModel.showMessage("Connect to the internet and turn off Offline Mode to sign in with Google.")
        } else if (!isSigningIn) {
            scope.launch {
                isSigningIn = true
                authError = null
                when (val res = container.authRepository.signInWithGoogle(activity)) {
                    is AuthResult.Success -> Unit
                    AuthResult.Cancelled -> Unit
                    is AuthResult.Error -> authError = res.message
                }
                isSigningIn = false
            }
        }
    }

    val verifyGoogleForPinReset: ((Boolean, String?) -> Unit) -> Unit = { callback ->
        scope.launch {
            when (val res = container.authRepository.reauthenticateWithGoogle(activity)) {
                is AuthResult.Success -> {
                    walletVm?.setPinResetVerified(true)
                    callback(true, null)
                }
                AuthResult.Cancelled -> {
                    callback(false, "Google verification cancelled.")
                }
                is AuthResult.Error -> {
                    callback(false, res.message)
                }
            }
        }
    }

    val localizedStrings = remember(mainUiState.language) { stringsFor(mainUiState.language) }
    @OptIn(ExperimentalLayoutApi::class)
    val isImeVisible = WindowInsets.isImeVisible
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    val canPromptExitApp = currentRoute == MainTab.HOME.route &&
        !mainUiState.showEmergencyDialog &&
        !mainUiState.showFacilitySubmissionSheet &&
        mainUiState.selectedFacility == null &&
        pendingDepositCallback == null

    BackHandler(enabled = canPromptExitApp) {
        showExitConfirmDialog = true
    }

    CompositionLocalProvider(LocalAppStrings provides localizedStrings) {
        IsabiCareTheme(darkTheme = darkTheme) {
            Scaffold(
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    IsabiSnackbarHost(
                        hostState = snackbarHostState,
                        bottomBarVisible = showGlobalChrome && !isImeVisible
                    )
                },
                topBar = {
                    if (showGlobalChrome) {
                        Column {
                            IsabiCareTopAppBar(
                                searchMode = mainUiState.topSearchMode,
                                searchQuery = mainUiState.topSearchQuery,
                                language = mainUiState.language,
                                onSearchModeChange = { mainViewModel.setTopSearchMode(it) },
                                onSearchQueryChange = { mainViewModel.updateTopSearchQuery(it) },
                                onSearchSubmit = { query ->
                                    when (mainUiState.topSearchMode) {
                                        TopSearchMode.FACILITIES -> {
                                            mainViewModel.applyExploreQuery(query)
                                            navigateToMainTab(MainTab.EXPLORE)
                                        }
                                        TopSearchMode.AI -> {
                                            navigateToMainTab(MainTab.AI)
                                            if (query.isNotBlank()) {
                                                aiViewModel.sendQuery(overrideQuery = query)
                                                mainViewModel.updateTopSearchQuery("")
                                            }
                                        }
                                    }
                                },
                                onBrandClick = { navigateToMainTab(MainTab.HOME) },
                                onEmergencyClick = { mainViewModel.openEmergencyDialog() },
                                onVoiceUnavailable = {
                                    mainViewModel.showMessage("Voice input unavailable on this device.")
                                }
                            )
                            OfflineModeBanner(
                                isOfflineMode = mainUiState.isOfflineMode,
                                isNetworkConnected = mainUiState.isNetworkConnected,
                                manualOfflineMode = mainUiState.manualOfflineMode,
                                pendingSyncCount = mainUiState.pendingSyncCount,
                                isSyncing = mainUiState.isSyncingOfflineData,
                                onDisableManualOffline = { mainViewModel.setManualOfflineMode(false) },
                                onSyncNow = { mainViewModel.syncOfflineDataNow(silent = false) }
                            )
                            AppUpdateStatusBanner(
                                updateState = appUpdateState,
                                onRestartToInstall = { container.appUpdateManager.completeFlexibleUpdate() }
                            )
                        }
                    }
                },
            bottomBar = {
                if (showGlobalChrome && !isImeVisible) {
                    IsabiCareBottomBar(
                        currentRoute = currentRoute,
                        onSelectTab = { navigateToMainTab(it) }
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = MainTab.HOME.route
                ) {
                    composable(MainTab.HOME.route) {
                        HomeMapScreen(
                            uiState = mainUiState,
                            facilities = allFacilities,
                            onLocationPermissionResult = { granted ->
                                mainViewModel.onLocationPermissionResult(granted, context)
                            },
                            onMarkAutoLocationRequested = { mainViewModel.markAutoLocationRequested() },
                            onRecenterGps = { mainViewModel.acquireLocation(context) },
                            onCycleMapMode = { mainViewModel.cycleMapMode() },
                            onClearDirections = { mainViewModel.setRouteDestination(null) },
                            onSelectFacility = { mainViewModel.selectFacility(it) }
                        )
                    }

                    composable(MainTab.EXPLORE.route) {
                        ExploreScreen(
                            uiState = mainUiState,
                            facilities = filteredFacilities,
                            onQueryChange = { mainViewModel.applyExploreQuery(it) },
                            onSelectType = { mainViewModel.selectFacilityTypeFilter(it) },
                            onToggleNearMe = { mainViewModel.toggleNearMeFilter() },
                            onClearFilters = { mainViewModel.clearAllExploreFilters() },
                            onOpenSubmissionSheet = { mainViewModel.setShowFacilitySubmissionSheet(true) },
                            onOpenDetails = { mainViewModel.selectFacility(it) },
                            onDrawDirections = {
                                mainViewModel.setRouteDestination(it)
                                navigateToMainTab(MainTab.HOME)
                            }
                        )
                    }

                    composable(MainTab.AI.route) {
                        AiAssistantScreen(
                            uiState = aiUiState,
                            messages = aiMessages,
                            onSelectTool = { aiViewModel.selectTool(it) },
                            onInputChange = { aiViewModel.updateInput(it) },
                            onAttachFile = { aiViewModel.attachFile(it) },
                            onSend = { aiViewModel.sendQuery() },
                            onQuickPrompt = { prompt -> aiViewModel.sendQuery(overrideQuery = prompt) },
                            onClearChat = { aiViewModel.clearChat() },
                            onDismissError = { aiViewModel.dismissError() },
                            onVoiceUnavailable = {
                                mainViewModel.showMessage("Voice input unavailable on this device.")
                            },
                            onCopiedMessage = {
                                mainViewModel.showMessage("Response copied to clipboard.")
                            },
                            onBrowseFacilities = {
                                navigateToMainTab(MainTab.EXPLORE)
                            }
                        )
                    }

                    composable(MainTab.ACTIVITIES.route) {
                        ActivitiesScreen(
                            summary = activitySummary,
                            uiState = activitiesUiState,
                            autoTrackingLive = autoTrackingLive,
                            unconfirmedCount = unconfirmedActivitySessions.size,
                            onToggleActivity = { type -> activitiesViewModel.toggleActivity(context, type) },
                            onOpenAutoTracking = { navController.navigate(SubRoutes.AUTO_ACTIVITY_TRACKING) },
                            onOpenActivityReview = {
                                navController.navigate(SubRoutes.ACTIVITY_REVIEW) {
                                    launchSingleTop = true
                                }
                            },
                            onPauseActivity = { activitiesViewModel.pauseActiveActivity(context) },
                            onContinueActivity = { activitiesViewModel.continueActiveActivity(context) },
                            onEndActivity = { activitiesViewModel.endActiveActivity(context) },
                            onOpenCoach = { navController.navigate(SubRoutes.AI_ACTIVITY_COACH) },
                            onOpenHistory = { navController.navigate(SubRoutes.ACTIVITY_HISTORY) },
                            onResetAll = { activitiesViewModel.resetAll(context) },
                            onPermissionDenied = { msg -> activitiesViewModel.showMessage(msg) }
                        )
                    }

                    composable(MainTab.YOU.route) {
                        if (signedInUid != null) {
                            YouDashboardScreen(
                                displayName = currentUser?.displayName.orEmpty(),
                                email = currentUser?.email.orEmpty(),
                                photoUrl = currentUser?.photoUrl?.toString(),
                                profile = userProfile,
                                onOpenWallet = { navController.navigate(SubRoutes.WALLET) },
                                onOpenAccountInfo = { navController.navigate(SubRoutes.ACCOUNT_INFO) },
                                onOpenEmergencySetup = { navController.navigate(SubRoutes.EMERGENCY_SETUP) },
                                onOpenSosCenter = { navController.navigate(SubRoutes.SOS) },
                                onOpenSubscription = { navController.navigate(SubRoutes.SUBSCRIPTION) },
                                onOpenDonate = { navController.navigate(SubRoutes.DONATE) },
                                onOpenContribute = { navController.navigate(SubRoutes.CONTRIBUTE) },
                                onOpenSettings = { navController.navigate(SubRoutes.SETTINGS) },
                                onOpenLoginActivity = { navController.navigate(SubRoutes.LOGIN_ACTIVITY) },
                                onOpenContactSupport = { navController.navigate(SubRoutes.CONTACT_SUPPORT) },
                                onRateOnGooglePlay = {
                                    launchRateOnGooglePlay(context) { msg -> mainViewModel.showMessage(msg) }
                                },
                                onOpenDeleteAccount = { navController.navigate(SubRoutes.DELETE_ACCOUNT) },
                                onOpenAbout = { navController.navigate(SubRoutes.ABOUT) },
                                onSignOut = {
                                    ActivityTrackingService.stop(context)
                                    scope.launch {
                                        container.preferencesManager.setAutoActivityTrackingEnabled(false)
                                        container.authRepository.signOut(context)
                                    }
                                }
                            )
                        } else {
                            YouTabLoggedOutScreen(
                                isSigningIn = isSigningIn,
                                authError = authError,
                                onGoogleSignIn = triggerGoogleSignIn,
                                onOpenAbout = { navController.navigate(SubRoutes.ABOUT) },
                                onOpenTerms = { navController.navigate(SubRoutes.legal(isPrivacy = false)) },
                                onOpenPrivacy = { navController.navigate(SubRoutes.legal(isPrivacy = true)) }
                            )
                        }
                    }

                    composable(SubRoutes.AUTO_ACTIVITY_TRACKING) {
                        AutoActivityTrackingScreen(
                            summary = activitySummary,
                            uiState = activitiesUiState,
                            autoTrackingLive = autoTrackingLive,
                            recordedSessions = recordedActivitySessions,
                            unconfirmedCount = unconfirmedActivitySessions.size,
                            onBack = { navController.popBackStack() },
                            onToggleAutoTracking = { enabled -> activitiesViewModel.setAutoTrackingEnabled(context, enabled) },
                            onToggleAutoSleep = { enabled -> activitiesViewModel.setAutoSleepDetectionEnabled(enabled) },
                            onToggleAutoMovement = { enabled -> activitiesViewModel.setAutoMovementDetectionEnabled(enabled) },
                            onUpdateSleepAlarmDelay = { secs -> activitiesViewModel.setSleepAlarmDelaySeconds(secs) },
                            onUpdateStationaryAutoEnd = { secs -> activitiesViewModel.setStationaryAutoEndSeconds(secs) },
                            onToggleSleepAlarmSound = { enabled -> activitiesViewModel.setSleepAlarmSoundEnabled(enabled) },
                            onToggleRecordGpsRoutes = { enabled -> activitiesViewModel.setRecordGpsRoutesEnabled(enabled) },
                            onToggleCloudSync = { enabled -> activitiesViewModel.setCloudActivitySyncEnabled(enabled) },
                            onToggleBatterySaver = { enabled -> activitiesViewModel.setBatterySaverTrackingEnabled(enabled) },
                            onClearGpsRoutes = { activitiesViewModel.clearStoredGpsRoutes() },
                            onClearUnconfirmedSessions = { activitiesViewModel.clearUnconfirmedSessions() },
                            onConfirmActiveSession = { type ->
                                if (type == com.example.domain.model.ActivityType.SLEEPING) {
                                    activitiesViewModel.confirmActiveSleep(context)
                                } else {
                                    activitiesViewModel.classifyActiveMovement(context, type)
                                }
                            },
                            onPauseActivity = { activitiesViewModel.pauseActiveActivity(context) },
                            onContinueActivity = { activitiesViewModel.continueActiveActivity(context) },
                            onEndActivity = { activitiesViewModel.endActiveActivity(context) },
                            onOpenActivityReview = {
                                navController.navigate(SubRoutes.ACTIVITY_REVIEW) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenHistory = {
                                navController.navigate(SubRoutes.ACTIVITY_HISTORY) {
                                    launchSingleTop = true
                                }
                            },
                            onPermissionDenied = { msg -> activitiesViewModel.showMessage(msg) }
                        )
                    }

                    composable(SubRoutes.ACTIVITY_REVIEW) {
                        ActivityReviewScreen(
                            sessions = recordedActivitySessions,
                            isSyncing = activitiesUiState.isSyncingSessions,
                            cloudSyncEnabled = activitiesUiState.cloudActivitySyncEnabled,
                            onBack = { navController.popBackStack() },
                            onConfirmOrReclassify = { sessionId, type ->
                                activitiesViewModel.confirmOrReclassifySession(sessionId, type)
                            },
                            onDiscardSession = { sessionId ->
                                activitiesViewModel.discardRecordedSession(sessionId)
                            },
                            onSyncNow = { activitiesViewModel.syncActivitiesNow() }
                        )
                    }

                    composable(SubRoutes.ACTIVITY_HISTORY) {
                        ActivityHistoryScreen(
                            summary = activitySummary,
                            dailyLogs = activityLogs,
                            uiState = activitiesUiState,
                            recordedSessions = recordedActivitySessions,
                            unconfirmedCount = unconfirmedActivitySessions.size,
                            onBack = { navController.popBackStack() },
                            onAnalyzeWeekly = { activitiesViewModel.analyzeWeeklyActivity() },
                            onOpenCoach = { navController.navigate(SubRoutes.AI_ACTIVITY_COACH) },
                            onOpenActivityReview = {
                                navController.navigate(SubRoutes.ACTIVITY_REVIEW) {
                                    launchSingleTop = true
                                }
                            },
                            onStartActivityCta = {
                                navController.popBackStack()
                                navigateToMainTab(MainTab.ACTIVITIES)
                            }
                        )
                    }

                    composable(SubRoutes.AI_ACTIVITY_COACH) {
                        AiActivityCoachScreen(
                            summary = activitySummary,
                            dailyLogs = activityLogs,
                            uiState = activitiesUiState,
                            onBack = { navController.popBackStack() },
                            onAnalyzeWeekly = { activitiesViewModel.analyzeWeeklyActivity() },
                            onOpenHistory = {
                                navController.navigate(SubRoutes.ACTIVITY_HISTORY) {
                                    launchSingleTop = true
                                }
                            },
                            onAskCustomPlan = {
                                aiViewModel.selectTool(AiTool.ACTIVITY_RECOMMENDATION)
                                navController.popBackStack(navController.graph.findStartDestination().id, inclusive = false)
                                navigateToMainTab(MainTab.AI)
                            }
                        )
                    }

                    composable(SubRoutes.WALLET) {
                        val activeWalletVm = walletVm
                        if (signedInUid != null && activeWalletVm != null) {
                            WalletScreen(
                                walletState = walletState,
                                transactionsState = transactionsState,
                                controls = walletControls,
                                userFullName = userProfile?.fullName?.takeIf { it.isNotBlank() }
                                    ?: currentUser?.displayName.orEmpty(),
                                userPhone = userProfile?.phone.orEmpty(),
                                biometricEnabled = userProfile?.biometricUnlockEnabled ?: false,
                                onBack = { navController.popBackStack() },
                                onSelectSegment = { activeWalletVm.selectSegment(it) },
                                onCreateInitialPin = { pin, confirm -> activeWalletVm.createInitialPin(pin, confirm) },
                                onUnlockWithPin = { activeWalletVm.unlockWithPin(it) },
                                onUnlockWithBiometric = { activeWalletVm.unlockWithBiometric() },
                                onLockWallet = { activeWalletVm.lockWallet() },
                                onVerifyGoogleForPinReset = verifyGoogleForPinReset,
                                onResetPinAfterReauth = { newP, conf -> activeWalletVm.resetPinAfterReauth(newP, conf) },
                                onStartFlutterwaveDeposit = { amt -> activeWalletVm.startFlutterwaveDeposit(amt) },
                                onConsumePendingCheckoutUrl = { activeWalletVm.consumePendingCheckoutUrl() },
                                onVerifyFlutterwaveDeposit = { txId, txRef ->
                                    activeWalletVm.verifyFlutterwaveDeposit(txId, txRef)
                                },
                                onSetShowCreateVirtualAccountDialog = {
                                    activeWalletVm.setShowCreateVirtualAccountDialog(it)
                                },
                                onCreateVirtualAccount = { firstName, lastName, phone, isPermanent, bvn, amountNgn ->
                                    activeWalletVm.createFlutterwaveVirtualAccount(
                                        firstName = firstName,
                                        lastName = lastName,
                                        phoneNumber = phone,
                                        isPermanent = isPermanent,
                                        bvn = bvn,
                                        amountNgn = amountNgn
                                    )
                                },
                                onSyncVirtualAccountDeposits = {
                                    activeWalletVm.syncVirtualAccountDeposits(notifyWhenNoneFound = true)
                                },
                                onExpireDynamicAccount = {
                                    activeWalletVm.expireDynamicVirtualAccount(notifyUser = true)
                                },
                                onEnsureBanksLoaded = {
                                    activeWalletVm.loadFlutterwaveBanks()
                                },
                                onResolveBankAccount = { bankCode, acctNum ->
                                    activeWalletVm.resolveWithdrawalAccount(bankCode, acctNum)
                                },
                                onClearResolvedAccount = { activeWalletVm.clearResolvedAccount() },
                                onVerifyPin = { pin -> activeWalletVm.verifyWalletPin(pin) },
                                onWithdrawToBank = { bankCode, bankName, acct, amt, pin, bioApproved, acctName ->
                                    activeWalletVm.withdrawToBank(bankCode, bankName, acct, amt, pin, bioApproved, acctName)
                                },
                                onSendP2p = { rec, amt, note, pin, bioApproved ->
                                    activeWalletVm.sendP2pTransfer(rec, amt, note, pin, bioApproved)
                                },
                                onSendCrypto = { curr, addr, amt, pin, bioApproved ->
                                    activeWalletVm.sendLiveSolanaAsset(curr, addr, amt, pin, mwaActivityResultSender, bioApproved)
                                },
                                onSetShowCryptoConnectSheet = { activeWalletVm.setShowCryptoConnectSheet(it) },
                                onConnectWithMwa = { activeWalletVm.connectWithMwa(mwaActivityResultSender) },
                                onCreateNewSolanaKeypair = { activeWalletVm.createNewSolanaKeypairWallet() },
                                onImportSolanaSecretKey = { activeWalletVm.importSolanaSecretKey(it) },
                                onConnectWatchSolanaAddress = { activeWalletVm.connectWatchSolanaAddress(it) },
                                onDisconnectCryptoWallet = { activeWalletVm.disconnectCryptoWallet() },
                                onGetEncryptedSecretKeyBackup = { activeWalletVm.getEncryptedSecretKeyBackup() },
                                onGetPrivateKeyFailedAttempts = { activeWalletVm.getPrivateKeyFailedAttempts() },
                                onGetPrivateKeyLockoutUntilMs = { activeWalletVm.getPrivateKeyLockoutUntilMs() },
                                onRecordPrivateKeyFailedAttempt = { activeWalletVm.recordPrivateKeyFailedAttempt() },
                                onResetPrivateKeyLockout = { activeWalletVm.resetPrivateKeyLockout() },
                                onRefreshWallet = { activeWalletVm.refreshWallet() },
                                onSyncSolanaSilent = { activeWalletVm.syncSolanaMainnet(notifyOnSuccess = false) },
                                onSetShowResetDialog = { activeWalletVm.setShowPinResetDialog(it) },
                                onNotify = { mainViewModel.showMessage(it) },
                                isOfflineMode = mainUiState.isOfflineMode
                            )
                        } else {
                            SignedOutProtectedScreen(
                                title = localizedStrings.emergencyWalletTitle,
                                description = "Sign in with Google to access your PIN-protected NGN and Solana Emergency Wallet.",
                                onSignIn = triggerGoogleSignIn,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(SubRoutes.ACCOUNT_INFO) {
                        val activeProfileVm = authProfileVm
                        val activeWalletVm = walletVm
                        if (signedInUid != null && activeProfileVm != null && activeWalletVm != null) {
                            AccountInfoScreen(
                                profile = userProfile,
                                wallet = walletAccount,
                                photoUrl = currentUser?.photoUrl?.toString(),
                                isSaving = isProfileSaving,
                                pinError = walletControls.pinError,
                                isWalletProcessing = walletControls.isProcessing,
                                pinResetVerified = walletControls.pinResetVerified,
                                onBack = { navController.popBackStack() },
                                onSaveProfile = { update ->
                                    activeProfileVm.saveAccountInfo(update)
                                },
                                onCreatePin = { pin, confirm, onSuccess ->
                                    activeWalletVm.createInitialPin(pin, confirm, onSuccess)
                                },
                                onChangePin = { cur, newP, conf, onSuccess ->
                                    activeWalletVm.changePin(cur, newP, conf, onSuccess)
                                },
                                onVerifyGoogleForPinReset = verifyGoogleForPinReset,
                                onSetPinResetVerified = { activeWalletVm.setPinResetVerified(it) },
                                onResetPinAfterReauth = { newP, conf, onSuccess ->
                                    activeWalletVm.resetPinAfterReauth(newP, conf, onSuccess)
                                },
                                onClearPinError = { activeWalletVm.clearPinError() },
                                onOpenLoginActivity = { navController.navigate(SubRoutes.LOGIN_ACTIVITY) },
                                onOpenDeleteAccount = { navController.navigate(SubRoutes.DELETE_ACCOUNT) }
                            )
                        } else {
                            SignedOutProtectedScreen(
                                title = localizedStrings.accountInfoTitle,
                                description = "Sign in with Google to manage your Medical ID and Wallet PIN.",
                                onSignIn = triggerGoogleSignIn,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(SubRoutes.EMERGENCY_SETUP) {
                        val activeProfileVm = authProfileVm
                        if (signedInUid != null && activeProfileVm != null) {
                            EmergencySetupScreen(
                                profile = userProfile,
                                isSaving = isProfileSaving,
                                onBack = { navController.popBackStack() },
                                onSave = { name, phone, rel, share, docContact, hospName, hospNum ->
                                    activeProfileVm.saveEmergencySetup(
                                        contactName = name,
                                        contactPhone = phone,
                                        contactRelation = rel,
                                        shareLocationInSos = share,
                                        primaryDoctorContact = docContact,
                                        primaryHospitalName = hospName,
                                        primaryHospitalNumber = hospNum
                                    )
                                },
                                onOpenSosCenter = { navController.navigate(SubRoutes.SOS) }
                            )
                        } else {
                            SignedOutProtectedScreen(
                                title = localizedStrings.emergencySetupTitle,
                                description = "Sign in with Google to configure your trusted SOS emergency contact.",
                                onSignIn = triggerGoogleSignIn,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(SubRoutes.SOS) {
                        SosScreen(
                            uiState = mainUiState,
                            profile = userProfile,
                            fallbackDisplayName = currentUser?.displayName.orEmpty(),
                            isSignedIn = signedInUid != null,
                            onBack = { navController.popBackStack() },
                            onLocationPermissionResult = { granted ->
                                mainViewModel.onLocationPermissionResult(granted, context)
                            },
                            onRefreshGpsAndNearest = { category ->
                                mainViewModel.triggerEmergencyCategoryTriage(category, context)
                            },
                            onDrawRouteAndNavigate = { facility ->
                                mainViewModel.setRouteDestination(facility)
                                navController.popBackStack(navController.graph.findStartDestination().id, inclusive = false)
                                navigateToMainTab(MainTab.HOME)
                            },
                            onOpenEmergencySetup = { navController.navigate(SubRoutes.EMERGENCY_SETUP) },
                            onOpenAccountInfo = { navController.navigate(SubRoutes.ACCOUNT_INFO) },
                            onSignInRequested = triggerGoogleSignIn,
                            onNotify = { msg -> mainViewModel.showMessage(msg) }
                        )
                    }

                    composable(SubRoutes.SUBSCRIPTION) {
                        val activeProfileVm = authProfileVm
                        if (signedInUid != null && activeProfileVm != null) {
                            SubscriptionScreen(
                                currentTierId = userProfile?.subscriptionTier,
                                billingState = billingState,
                                isSaving = isProfileSaving,
                                onBack = { navController.popBackStack() },
                                onPurchaseTier = { tier -> activeProfileVm.purchaseSubscription(activity, tier) },
                                onRestorePurchases = { activeProfileVm.restorePurchases() },
                                onManageInGooglePlay = {
                                    container.playBillingManager.openPlaySubscriptionsManagement(
                                        context = context,
                                        productId = billingState.activePlayProductId
                                    )
                                }
                            )
                        } else {
                            SignedOutProtectedScreen(
                                title = localizedStrings.manageSubscriptionTitle,
                                description = "Sign in with Google to manage your IsabiCare plan.",
                                onSignIn = triggerGoogleSignIn,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(SubRoutes.DONATE) {
                        DonationScreen(
                            flutterwaveClient = container.flutterwaveClient,
                            defaultName = userProfile?.fullName?.ifBlank { currentUser?.displayName.orEmpty() }
                                ?: currentUser?.displayName.orEmpty(),
                            defaultEmail = userProfile?.email?.ifBlank { currentUser?.email.orEmpty() }
                                ?: currentUser?.email.orEmpty(),
                            defaultPhone = userProfile?.phone.orEmpty(),
                            onBack = { navController.popBackStack() },
                            onNotify = { msg -> mainViewModel.showMessage(msg) }
                        )
                    }

                    composable(SubRoutes.CONTRIBUTE) {
                        ContributeScreen(
                            onBack = { navController.popBackStack() },
                            onOpenFacilitySubmission = { mainViewModel.setShowFacilitySubmissionSheet(true) },
                            onOpenWallet = { navController.navigate(SubRoutes.WALLET) },
                            onOpenDonate = { navController.navigate(SubRoutes.DONATE) },
                            onSubmitFeedback = {
                                mainViewModel.showMessage("Feedback ready to send to care@isabi.cloud.")
                            }
                        )
                    }

                    composable(SubRoutes.SETTINGS) {
                        SettingsScreen(
                            uiState = mainUiState,
                            biometricEnabled = userProfile?.biometricUnlockEnabled ?: false,
                            cachedFacilityCount = allFacilities.size,
                            pushState = pushNotificationState,
                            updateState = appUpdateState,
                            onBack = { navController.popBackStack() },
                            onThemeChange = { mainViewModel.setThemeMode(it) },
                            onLanguageChange = { mainViewModel.setLanguage(it) },
                            onNotificationsChange = { enabled ->
                                container.pushNotificationManager.setMasterEnabled(enabled)
                                if (enabled && !IsabiNotificationHelper.hasNotificationPermission(context)) {
                                    requestNotificationPermission()
                                }
                            },
                            onPushEmergencyChange = { container.pushNotificationManager.setEmergencyAlertsEnabled(it) },
                            onPushWalletChange = { container.pushNotificationManager.setWalletAlertsEnabled(it) },
                            onPushHealthChange = { container.pushNotificationManager.setHealthTipsEnabled(it) },
                            onPushUpdatesChange = { container.pushNotificationManager.setAppUpdatesAlertsEnabled(it) },
                            onRequestNotificationPermission = requestNotificationPermission,
                            onOpenSystemNotificationSettings = {
                                IsabiNotificationHelper.openSystemNotificationSettings(context)
                            },
                            onRefreshPushToken = {
                                container.pushNotificationManager.refreshFcmToken(userInitiated = true)
                            },
                            onSendTestNotification = {
                                val sent = container.pushNotificationManager.sendTestNotification()
                                if (sent) {
                                    mainViewModel.showMessage("Test notification sent!")
                                } else {
                                    requestNotificationPermission()
                                }
                            },
                            onCheckForUpdates = {
                                container.appUpdateManager.checkForUpdates(userInitiated = true)
                            },
                            onStartInAppUpdate = onStartInAppUpdate,
                            onRestartToInstallUpdate = {
                                container.appUpdateManager.completeFlexibleUpdate()
                            },
                            onOpenPlayStore = {
                                container.appUpdateManager.openPlayStoreListing(context)
                            },
                            onNotify = { msg -> mainViewModel.showMessage(msg) },
                            onOfflineCacheChange = { mainViewModel.setOfflineCacheEnabled(it, context) },
                            onManualOfflineChange = { mainViewModel.setManualOfflineMode(it) },
                            onDownloadOfflineMapPack = { mainViewModel.downloadOfflineMapPack(context) },
                            onSyncOfflineNow = { mainViewModel.syncOfflineDataNow(silent = false) },
                            onBiometricChange = { enabled ->
                                if (authProfileVm != null) {
                                    authProfileVm.setBiometricUnlock(enabled)
                                } else {
                                    mainViewModel.showMessage("Sign in with Google to configure biometric wallet unlock.")
                                }
                            },
                            onClearLocalCache = {
                                mainViewModel.clearLocalCache(context) {
                                    container.authRepository.signOut(context)
                                }
                            },
                            isSignedIn = signedInUid != null,
                            onOpenLoginActivity = { navController.navigate(SubRoutes.LOGIN_ACTIVITY) },
                            onOpenContactSupport = { navController.navigate(SubRoutes.CONTACT_SUPPORT) },
                            onRateOnGooglePlay = {
                                launchRateOnGooglePlay(context) { msg -> mainViewModel.showMessage(msg) }
                            },
                            onOpenDeleteAccount = { navController.navigate(SubRoutes.DELETE_ACCOUNT) },
                            onOpenAbout = { navController.navigate(SubRoutes.ABOUT) },
                            onOpenTerms = { navController.navigate(SubRoutes.legal(LegalPageType.TERMS)) },
                            onOpenPrivacy = { navController.navigate(SubRoutes.legal(LegalPageType.PRIVACY)) },
                            onOpenDisclaimer = { navController.navigate(SubRoutes.legal(LegalPageType.DISCLAIMER)) },
                            onOpenCookies = { navController.navigate(SubRoutes.legal(LegalPageType.COOKIES)) }
                        )
                    }

                    composable(SubRoutes.LOGIN_ACTIVITY) {
                        val activeProfileVm = authProfileVm
                        if (signedInUid != null && activeProfileVm != null) {
                            LoginActivityScreen(
                                loginActivityState = loginActivityState,
                                userEmail = currentUser?.email.orEmpty(),
                                isClearing = isClearingLoginHistory,
                                onBack = { navController.popBackStack() },
                                onClearHistory = { activeProfileVm.clearLoginHistory() },
                                onOpenContactSupport = { navController.navigate(SubRoutes.CONTACT_SUPPORT) }
                            )
                        } else {
                            SignedOutProtectedScreen(
                                title = "Login Activity",
                                description = "Sign in with Google to view your recent device sign-in history.",
                                onSignIn = triggerGoogleSignIn,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(SubRoutes.CONTACT_SUPPORT) {
                        ContactSupportScreen(
                            userEmail = currentUser?.email,
                            onBack = { navController.popBackStack() },
                            onRateOnGooglePlay = {
                                launchRateOnGooglePlay(context) { msg -> mainViewModel.showMessage(msg) }
                            },
                            onNotify = { msg -> mainViewModel.showMessage(msg) }
                        )
                    }

                    composable(SubRoutes.DELETE_ACCOUNT) {
                        val activeProfileVm = authProfileVm
                        if (signedInUid != null && activeProfileVm != null) {
                            DeleteAccountScreen(
                                userEmail = currentUser?.email.orEmpty(),
                                wallet = walletAccount,
                                isDeleting = isDeletingAccount,
                                errorMessage = deleteAccountError,
                                onBack = { navController.popBackStack() },
                                onOpenWallet = { navController.navigate(SubRoutes.WALLET) },
                                onClearError = { activeProfileVm.clearDeleteAccountError() },
                                onConfirmDeleteAccount = {
                                    if (mainUiState.isOfflineMode) {
                                        mainViewModel.showMessage("Connect to the internet and turn off Offline Mode to delete your account.")
                                    } else {
                                        activeProfileVm.deleteAccount(
                                            activity = activity,
                                            walletHandle = walletAccount?.handle,
                                            onClearLocalData = {
                                                mainViewModel.clearAllLocalDataForDeletion(context)
                                            },
                                            onAccountDeleted = {
                                                navController.popBackStack(
                                                    navController.graph.findStartDestination().id,
                                                    inclusive = false
                                                )
                                                navigateToMainTab(MainTab.YOU)
                                                mainViewModel.showMessage("Your IsabiCare AI account and data have been permanently deleted.")
                                            }
                                        )
                                    }
                                }
                            )
                        } else {
                            SignedOutProtectedScreen(
                                title = "Delete Account",
                                description = "Sign in with Google to manage or delete your IsabiCare account.",
                                onSignIn = triggerGoogleSignIn,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    composable(SubRoutes.ABOUT) {
                        AboutScreen(
                            onBack = { navController.popBackStack() },
                            onOpenTerms = { navController.navigate(SubRoutes.legal(LegalPageType.TERMS)) },
                            onOpenPrivacy = { navController.navigate(SubRoutes.legal(LegalPageType.PRIVACY)) },
                            onOpenDisclaimer = { navController.navigate(SubRoutes.legal(LegalPageType.DISCLAIMER)) },
                            onOpenCookies = { navController.navigate(SubRoutes.legal(LegalPageType.COOKIES)) },
                            onOpenContactSupport = { navController.navigate(SubRoutes.CONTACT_SUPPORT) },
                            onRateOnGooglePlay = {
                                launchRateOnGooglePlay(context) { msg -> mainViewModel.showMessage(msg) }
                            }
                        )
                    }

                    composable(
                        route = SubRoutes.LEGAL_PATTERN,
                        arguments = listOf(navArgument("type") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val pageType = LegalPageType.fromRouteKey(backStackEntry.arguments?.getString("type"))
                        LegalScreen(
                            initialType = pageType,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }

        // Verify Flutterwave deep-link callback via Flutterwave v3 API before crediting wallet
        pendingDepositCallback?.let { cb ->
            val wasCancelled = cb.status == "cancelled" || cb.status == "failed"
            val refDisplay = cb.txRef ?: cb.transactionId ?: "Flutterwave checkout"
            val dialogBody = when {
                wasCancelled -> "Your Flutterwave payment ($refDisplay) was ${cb.status}. No funds were credited."
                signedInUid != null && walletVm != null ->
                    "We received a return callback from Flutterwave (Ref: $refDisplay). Verify the payment status to credit your Emergency Wallet."
                else ->
                    "Sign in with Google to verify your Flutterwave payment (Ref: $refDisplay) and credit your Emergency Wallet."
            }
            IsabiModalDialog(
                onDismissRequest = onConsumeDepositCallback,
                title = if (wasCancelled) "Payment Not Completed" else "Verify Deposit",
                icon = if (wasCancelled) Icons.Rounded.ErrorOutline else Icons.Rounded.AccountBalanceWallet,
                accentColor = if (wasCancelled) EmergencyRed else SuccessGreen,
                body = dialogBody,
                confirmText = if (!wasCancelled) {
                    if (signedInUid != null) "Verify & Credit" else "Sign In"
                } else null,
                onConfirm = if (!wasCancelled) {
                    {
                        val activeWalletVm = walletVm
                        if (signedInUid != null && activeWalletVm != null) {
                            activeWalletVm.verifyFlutterwaveDeposit(
                                transactionId = cb.transactionId,
                                txRef = cb.txRef
                            )
                            onConsumeDepositCallback()
                            navController.navigate(SubRoutes.WALLET) { launchSingleTop = true }
                        } else {
                            onConsumeDepositCallback()
                            triggerGoogleSignIn()
                        }
                    }
                } else null,
                dismissText = if (wasCancelled) "Close" else "Dismiss",
                onDismissAction = onConsumeDepositCallback
            )
        }

        // Global Automatic Activity Tracking Prompts (Immediate Background Recording Confirmation & Review)
        AutoTrackingPromptHost(
            liveState = autoTrackingLive,
            onConfirmActiveSleep = { activitiesViewModel.confirmActiveSleep(context) },
            onClassifyActiveMovement = { confirmedType -> activitiesViewModel.classifyActiveMovement(context, confirmedType) },
            onDiscardActiveSession = { activitiesViewModel.discardActiveSession(context) },
            onKeepUnconfirmed = { activitiesViewModel.keepRecordingUnconfirmed(context) },
            onConfirmReviewedSession = { sessionId, confirmedType ->
                activitiesViewModel.confirmOrReclassifySession(sessionId, confirmedType)
            },
            onDiscardReviewedSession = { sessionId ->
                activitiesViewModel.discardRecordedSession(sessionId)
            },
            onOpenActivityReview = {
                activitiesViewModel.dismissPromptSilently(context)
                navController.navigate(SubRoutes.ACTIVITY_REVIEW) { launchSingleTop = true }
            }
        )

        // Global Facility Detail Bottom Sheet
        mainUiState.selectedFacility?.let { facility ->
            FacilityDetailBottomSheet(
                facility = facility,
                onDismiss = { mainViewModel.selectFacility(null) },
                onDrawDirections = { dest ->
                    mainViewModel.setRouteDestination(dest)
                    navigateToMainTab(MainTab.HOME)
                }
            )
        }

        // Global Facility Submission Bottom Sheet
        if (mainUiState.showFacilitySubmissionSheet) {
            FacilitySubmissionBottomSheet(
                onDismiss = { mainViewModel.setShowFacilitySubmissionSheet(false) },
                onSubmit = { input ->
                    mainViewModel.submitFacility(input) {}
                }
            )
        }

        // Global Emergency Assistance Modal
        if (mainUiState.showEmergencyDialog) {
            EmergencyAssistanceDialog(
                selectedCategory = mainUiState.emergencyStepResultCategory,
                isSearching = mainUiState.isEmergencySearching,
                nearestFacility = mainUiState.nearestEmergencyFacility,
                locationError = mainUiState.locationError,
                profile = userProfile,
                userLat = mainUiState.userLat,
                userLng = mainUiState.userLng,
                onDismiss = { mainViewModel.closeEmergencyDialog() },
                onLocationPermissionGranted = {
                    mainViewModel.onLocationPermissionResult(true, context)
                },
                onSelectCategoryForNearest = { category ->
                    mainViewModel.triggerEmergencyCategoryTriage(category, context)
                },
                onViewNearbyInExplore = { category ->
                    mainViewModel.filterExploreForEmergency(category)
                    navigateToMainTab(MainTab.EXPLORE)
                },
                onDrawRouteAndNavigate = { facility ->
                    mainViewModel.setRouteDestination(facility)
                    navigateToMainTab(MainTab.HOME)
                },
                onOpenSosCenter = { navController.navigate(SubRoutes.SOS) }
            )
        }

        // Global Google Play In-App Update Prompt
        if (appUpdateState.shouldShowGlobalPrompt) {
            AppUpdateAvailableDialog(
                updateState = appUpdateState,
                onStartUpdate = onStartInAppUpdate,
                onDismissLater = { container.appUpdateManager.dismissPromptForSession() },
                onOpenPlayStore = { container.appUpdateManager.openPlayStoreListing(context) }
            )
        }

        // Close App Confirmation Dialog (on root Home back press)
        if (showExitConfirmDialog) {
            IsabiModalDialog(
                onDismissRequest = { showExitConfirmDialog = false },
                title = localizedStrings.exitAppDialogTitle(),
                icon = Icons.AutoMirrored.Rounded.ExitToApp,
                accentColor = MaterialTheme.colorScheme.primary,
                body = localizedStrings.exitAppDialogBody(),
                confirmText = localizedStrings.exitAppConfirmLabel(),
                onConfirm = {
                    showExitConfirmDialog = false
                    activity.finish()
                },
                dismissText = localizedStrings.exitAppStayLabel(),
                onDismissAction = { showExitConfirmDialog = false },
                dialogTag = "exit_app_confirm_dialog",
                confirmTag = "exit_app_confirm_button",
                dismissTag = "exit_app_cancel_button"
            )
        }
        }
    }
}

@Composable
private fun SignedOutProtectedScreen(
    title: String,
    description: String,
    onSignIn: () -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    Scaffold(
        topBar = { SubScreenTopBar(title = title, onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp)
        ) {
            Text(
                text = description,
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onSignIn,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GoogleLogoIcon(badgeSize = 24.dp, withWhiteBadge = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = strings.signInWithGoogle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

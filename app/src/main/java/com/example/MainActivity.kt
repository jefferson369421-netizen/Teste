package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.core.di.AppContainer
import com.example.ui.controllers.ConferenceEvent
import com.example.ui.controllers.ConferenceViewModel
import com.example.ui.controllers.HistoryViewModel
import com.example.ui.controllers.ImportItemsViewModel
import com.example.ui.controllers.MainViewModel
import com.example.ui.routes.AppRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AppearanceSettingsScreen
import com.example.ui.screens.AuditLogsScreen
import com.example.ui.screens.ConferenceScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.ImportItemsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.SoundSettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TransferReadOnlyScreen
import com.example.ui.theme.TransferenciasTheme
import com.example.ui.widgets.AdaptiveAppScaffold
import com.example.ui.widgets.TwoStepGuardDialog
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val appContainer by lazy { AppContainer(applicationContext) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = viewModel(
                factory = MainViewModel.Factory(
                    settingsRepository = appContainer.settingsRepository,
                    transferRepository = appContainer.transferRepository,
                    historyRepository = appContainer.historyRepository,
                    catalogRepository = appContainer.catalogRepository,
                    auditRepository = appContainer.auditRepository,
                    feedbackService = appContainer.feedbackService,
                ),
            )
            val conferenceViewModel: ConferenceViewModel = viewModel(
                factory = ConferenceViewModel.Factory(
                    transferRepository = appContainer.transferRepository,
                    catalogRepository = appContainer.catalogRepository,
                    historyRepository = appContainer.historyRepository,
                    auditRepository = appContainer.auditRepository,
                    settingsRepository = appContainer.settingsRepository,
                    feedbackService = appContainer.feedbackService,
                    variationDetector = appContainer.variationDetectorService,
                ),
            )

            val importItemsViewModel: ImportItemsViewModel = viewModel(
                factory = ImportItemsViewModel.Factory(
                    transferRepository = appContainer.transferRepository,
                    historyRepository = appContainer.historyRepository,
                    auditRepository = appContainer.auditRepository,
                    importParser = appContainer.importParserService,
                    feedbackService = appContainer.feedbackService,
                ),
            )

            val historyViewModel: HistoryViewModel = viewModel(
                factory = HistoryViewModel.Factory(
                    transferRepository = appContainer.transferRepository,
                    historyRepository = appContainer.historyRepository,
                    auditRepository = appContainer.auditRepository,
                    feedbackService = appContainer.feedbackService,
                ),
            )

            val uiState by mainViewModel.uiState.collectAsStateWithLifecycle()
            val conferenceState by conferenceViewModel.uiState.collectAsStateWithLifecycle()
            val importState by importItemsViewModel.uiState.collectAsStateWithLifecycle()
            val historyState by historyViewModel.uiState.collectAsStateWithLifecycle()
            val readOnlyState by historyViewModel.readOnlyState.collectAsStateWithLifecycle()
            val auditLogs by mainViewModel.auditLogs.collectAsStateWithLifecycle()
            val variationAlerts by mainViewModel.variationAlerts.collectAsStateWithLifecycle()
            val activeBackups by mainViewModel.activeBackups.collectAsStateWithLifecycle()

            val navController = rememberNavController()
            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentDestination = navBackStackEntry?.destination
            val snackbarHostState = remember { SnackbarHostState() }
            val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
            val coroutineScope = rememberCoroutineScope()
            var showClearListGuard by remember { mutableStateOf(false) }

            LaunchedEffect(conferenceViewModel) {
                conferenceViewModel.events.collectLatest { event ->
                    when (event) {
                        is ConferenceEvent.ShowMessage -> {
                            val result = snackbarHostState.showSnackbar(
                                message = event.message,
                                actionLabel = if (event.allowUndo) "Desfazer" else null,
                                duration = SnackbarDuration.Short,
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                conferenceViewModel.undoLastAction()
                            }
                        }
                    }
                }
            }

            val currentTopRoute: AppRoute? = when {
                currentDestination?.hasRoute<AppRoute.Dashboard>() == true -> AppRoute.Dashboard
                currentDestination?.hasRoute<AppRoute.Conference>() == true -> AppRoute.Conference
                currentDestination?.hasRoute<AppRoute.History>() == true -> AppRoute.History
                currentDestination?.hasRoute<AppRoute.Reports>() == true -> AppRoute.Reports
                currentDestination?.hasRoute<AppRoute.Settings>() == true -> AppRoute.Settings
                else -> null
            }

            val showNavigation = currentTopRoute != null

            fun navigateClean(destination: AppRoute) {
                val isTopLevel = destination == AppRoute.Dashboard ||
                    destination == AppRoute.Conference ||
                    destination == AppRoute.History ||
                    destination == AppRoute.Reports ||
                    destination == AppRoute.Settings
                if (isTopLevel) {
                    navController.navigate(destination) {
                        popUpTo<AppRoute.Dashboard> { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                } else {
                    navController.navigate(destination) {
                        launchSingleTop = true
                    }
                }
            }

            TransferenciasTheme(
                themeMode = uiState.settings.themeMode,
                palette = uiState.settings.palette,
                fontScale = uiState.settings.fontScale,
            ) {
                if (showClearListGuard) {
                    TwoStepGuardDialog(
                        title = "Limpar Lista Atual",
                        warningMessage = "Todos os ${uiState.activeItemCount} itens da transferência atual serão removidos (um backup será salvo para Desfazer).",
                        confirmActionLabel = "Limpar Lista",
                        validatePassword = mainViewModel::verifyGuardPasswordSync,
                        onChangePassword = mainViewModel::changeGuardPasswordSync,
                        onConfirmed = {
                            showClearListGuard = false
                            mainViewModel.clearActiveListWithBackup { msg ->
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = msg,
                                        actionLabel = "Desfazer",
                                        duration = SnackbarDuration.Short,
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        conferenceViewModel.undoLastAction()
                                    }
                                }
                            }
                        },
                        onDismiss = { showClearListGuard = false },
                    )
                }

                AdaptiveAppScaffold(
                    currentRoute = currentTopRoute,
                    showNavigation = showNavigation,
                    drawerState = drawerState,
                    activeRoomName = uiState.activeSession?.roomName,
                    itemCount = uiState.activeItemCount,
                    backupCount = uiState.backupCount,
                    snackbarHostState = snackbarHostState,
                    onOpenDrawer = { coroutineScope.launch { drawerState.open() } },
                    onCloseDrawer = { coroutineScope.launch { drawerState.close() } },
                    onOpenImport = { navigateClean(AppRoute.ImportItems) },
                    onRequestClearList = { showClearListGuard = true },
                    onExitToOnboarding = {
                        navController.navigate(AppRoute.Onboarding) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onNavigate = ::navigateClean,
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = AppRoute.Splash,
                    ) {
                        composable<AppRoute.Splash> {
                            SplashScreen(
                                onFinished = {
                                    if (navController.currentBackStackEntry?.destination?.hasRoute<AppRoute.Splash>() == true) {
                                        val nextRoute = if (uiState.hasCompletedOnboarding) {
                                            AppRoute.Dashboard
                                        } else {
                                            AppRoute.Onboarding
                                        }
                                        navController.navigate(nextRoute) {
                                            popUpTo<AppRoute.Splash> { inclusive = true }
                                        }
                                    }
                                },
                            )
                        }
                        composable<AppRoute.Onboarding> {
                            OnboardingScreen(
                                onContinue = {
                                    mainViewModel.markOnboardingCompleted()
                                    if (navController.currentBackStackEntry?.destination?.hasRoute<AppRoute.Onboarding>() == true) {
                                        navController.navigate(AppRoute.Dashboard) {
                                            popUpTo<AppRoute.Onboarding> { inclusive = true }
                                        }
                                    }
                                },
                            )
                        }
                        composable<AppRoute.Dashboard> {
                            DashboardScreen(
                                uiState = uiState,
                                onOpenConference = { navigateClean(AppRoute.Conference) },
                                onOpenImport = { navigateClean(AppRoute.ImportItems) },
                                onOpenHistory = { navigateClean(AppRoute.History) },
                                onOpenReports = { navigateClean(AppRoute.Reports) },
                                onOpenAuditLogs = { navigateClean(AppRoute.AuditLogs) },
                                onOpenAbout = { navigateClean(AppRoute.About) },
                                contentPadding = innerPadding,
                            )
                        }
                        composable<AppRoute.ImportItems> {
                            ImportItemsScreen(
                                uiState = importState,
                                onPastedTextChange = importItemsViewModel::updatePastedText,
                                onAnalyzePastedText = importItemsViewModel::analyzePastedText,
                                onFilePicked = importItemsViewModel::importFileFromUri,
                                onSelectImportMode = importItemsViewModel::setImportMode,
                                onClearPreview = importItemsViewModel::clearPreview,
                                onConfirmImport = {
                                    importItemsViewModel.confirmImport { message ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(message)
                                        }
                                        navigateClean(AppRoute.Conference)
                                    }
                                },
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable<AppRoute.About> {
                            AboutScreen(onNavigateBack = { navController.popBackStack() })
                        }
                        composable<AppRoute.AuditLogs> {
                            AuditLogsScreen(
                                logs = auditLogs,
                                variationAlerts = variationAlerts,
                                backups = activeBackups,
                                validatePassword = mainViewModel::verifyGuardPasswordSync,
                                onChangePassword = mainViewModel::changeGuardPasswordSync,
                                onUndoLastBackup = {
                                    mainViewModel.undoLastSnapshot { message ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(message)
                                        }
                                    }
                                },
                                onRestoreSnapshotById = { backupId ->
                                    mainViewModel.restoreSnapshotById(backupId) { message ->
                                        coroutineScope.launch {
                                            snackbarHostState.showSnackbar(message)
                                        }
                                    }
                                },
                                onClearLogs = mainViewModel::clearAuditLogs,
                                onClearAlerts = mainViewModel::clearVariationAlerts,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable<AppRoute.Conference> {
                            ConferenceScreen(
                                uiState = conferenceState,
                                contentPadding = innerPadding,
                                onSelectTab = conferenceViewModel::selectTab,
                                onKpiClick = conferenceViewModel::onKpiClicked,
                                onSearchQueryChange = conferenceViewModel::updateSearchQuery,
                                onSearchSubmit = conferenceViewModel::handleScannerSearchSubmit,
                                onSelectSuggestion = conferenceViewModel::focusItemFromSuggestion,
                                onSelectFilter = conferenceViewModel::setFilterMode,
                                onSelectSort = conferenceViewModel::setSortMode,
                                onAdjustQty = conferenceViewModel::adjustItemQty,
                                onSetQty = conferenceViewModel::setItemQty,
                                onUpdateUnlockedDesc = conferenceViewModel::updateUnlockedDescription,
                                onRequestSaveItem = conferenceViewModel::requestSaveItem,
                                onUnlockDoneItem = conferenceViewModel::unlockDoneItem,
                                onCancelUnlockItem = conferenceViewModel::cancelUnlockDoneItem,
                                onRequestMoveBackPending = conferenceViewModel::requestMoveBackToPending,
                                onConfirmVariation = conferenceViewModel::confirmVariationAndProceed,
                                onConfirmSaveItem = conferenceViewModel::confirmSaveItem,
                                onConfirmMoveBackPending = conferenceViewModel::confirmMoveBackToPending,
                                onConfirmUnlockExpiredSession = conferenceViewModel::confirmUnlockExpiredSession,
                                onRequestUnlockExpiredSession = conferenceViewModel::requestUnlockExpiredSession,
                                verifyGuardPassword = conferenceViewModel::verifyGuardPasswordSync,
                                changeGuardPassword = conferenceViewModel::changeGuardPasswordSync,
                                onDismissDialog = conferenceViewModel::dismissDialog,
                                onUndoLastAction = conferenceViewModel::undoLastAction,
                                onDismissTopAlertBanner = conferenceViewModel::dismissTopAlertBanner,
                                onOpenVariationAlerts = { navigateClean(AppRoute.AuditLogs) },
                                onOpenHistoryScreen = { navigateClean(AppRoute.History) },
                                onOpenImportScreen = { navigateClean(AppRoute.ImportItems) },
                                onUpdateRoomName = conferenceViewModel::updateRoomName,
                                onOpenNewTransferModal = conferenceViewModel::openNewTransferModal,
                                onCloseNewTransferModal = conferenceViewModel::closeNewTransferModal,
                                onSaveTransferForm = conferenceViewModel::saveTransferForm,
                                onOpenManualItemModal = conferenceViewModel::openManualItemModal,
                                onCloseManualItemModal = conferenceViewModel::closeManualItemModal,
                                onLookupBarcode = conferenceViewModel::lookupBarcodeForManualItem,
                                onAssociateBarcodeToItem = conferenceViewModel::associateBarcodeToExistingItem,
                                onAddManualItem = conferenceViewModel::addManualItem,
                                onOpenCameraScanner = conferenceViewModel::openCameraScanner,
                                onCloseCameraScanner = conferenceViewModel::closeCameraScanner,
                                onCameraBarcodeDetected = conferenceViewModel::onCameraBarcodeDetected,
                                onRegisterUnknownScannedBarcode = conferenceViewModel::openManualItemWithBarcode,
                            )
                        }
                        composable<AppRoute.History> {
                            HistoryScreen(
                                uiState = historyState,
                                contentPadding = innerPadding,
                                onSearchQueryChange = historyViewModel::updateSearchQuery,
                                onSelectPeriod = historyViewModel::setPeriodFilter,
                                onSelectDestination = historyViewModel::setDestinationFilter,
                                onSelectResponsible = historyViewModel::setResponsibleFilter,
                                onClearFilters = historyViewModel::clearFilters,
                                onArchiveActiveSnapshot = {
                                    historyViewModel.archiveActiveSnapshotNow { msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                                onOpenReadOnly = { transferId ->
                                    navigateClean(AppRoute.TransferReadOnly(transferId))
                                },
                                onDeleteSession = { transferId ->
                                    historyViewModel.deleteHistorySession(transferId) { msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                    }
                                },
                            )
                        }
                        composable<AppRoute.TransferReadOnly> { backStackEntry ->
                            val route = backStackEntry.toRoute<AppRoute.TransferReadOnly>()
                            LaunchedEffect(route.transferId) {
                                historyViewModel.loadSessionForReadOnly(route.transferId)
                            }
                            TransferReadOnlyScreen(
                                state = readOnlyState,
                                onCloneToEditable = {
                                    historyViewModel.cloneSessionToActiveEditable(route.transferId) { msg ->
                                        coroutineScope.launch { snackbarHostState.showSnackbar(msg) }
                                        navigateClean(AppRoute.Conference)
                                    }
                                },
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                        composable<AppRoute.Reports> {
                            ReportsScreen(
                                uiState = uiState,
                                contentPadding = innerPadding,
                            )
                        }
                        composable<AppRoute.Settings> {
                            AppearanceSettingsScreen(
                                settings = uiState.settings,
                                onSelectThemeMode = mainViewModel::setThemeMode,
                                onSelectPalette = mainViewModel::setPalette,
                                onAdjustFontScale = mainViewModel::adjustFontScale,
                                onResetFontScale = mainViewModel::resetFontScale,
                                onSelectSaveButtonSize = mainViewModel::setSaveButtonSize,
                                onSelectSaveButtonPosition = mainViewModel::setSaveButtonPosition,
                                onSelectSaveButtonVerticalPosition = mainViewModel::setSaveButtonVerticalPosition,
                                onSelectActionButtonColor = mainViewModel::setActionButtonColor,
                                onSetApplyButtonColorToStepper = mainViewModel::setApplyButtonColorToStepper,
                                onSetSoundEnabled = mainViewModel::setSoundEnabled,
                                onSetVibrationEnabled = mainViewModel::setVibrationEnabled,
                                onTestFeedback = { tone, message ->
                                    mainViewModel.playFeedback(tone)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(message)
                                    }
                                },
                                onOpenSoundSettings = { navigateClean(AppRoute.SoundSettings) },
                                onReplayOnboarding = {
                                    navController.navigate(AppRoute.Splash) {
                                        popUpTo(0) { inclusive = true }
                                    }
                                },
                                contentPadding = innerPadding,
                            )
                        }
                        composable<AppRoute.SoundSettings> {
                            SoundSettingsScreen(
                                settings = uiState.settings,
                                onSelectBeepProfile = mainViewModel::setBeepSoundProfile,
                                onPreviewBeepProfile = mainViewModel::previewBeepProfile,
                                onSelectHardwareBeepMode = mainViewModel::setHardwareScannerBeepMode,
                                onSetSoundEnabled = mainViewModel::setSoundEnabled,
                                onSetVibrationEnabled = mainViewModel::setVibrationEnabled,
                                onTestTone = mainViewModel::playFeedback,
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.AudioPreferences
import com.example.data.model.BarBlockMode
import com.example.data.model.CustomRoutineModel
import com.example.data.model.RoutineType
import com.example.data.model.VariantLevel
import com.example.service.WorkoutTimerService
import com.example.ui.components.AppUpdateDialog
import com.example.ui.screens.ActiveTimerScreen
import com.example.ui.screens.CustomRoutineEditorScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.RoutineDetailScreen
import com.example.ui.screens.RpeLogScreen
import com.example.ui.screens.WeeklyCalendarScreen
import com.example.ui.state.AppScreen
import com.example.ui.state.AppUiState
import com.example.ui.state.MainTab
import com.example.ui.state.MainViewModel
import com.example.ui.theme.PulsoTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val app = application as PulsoApplication
        MainViewModel.Factory(
            repository = app.repository,
            timerEngine = app.timerEngine,
            audioHapticEngine = app.audioHapticEngine,
            appUpdateManager = app.appUpdateManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            PulsoTheme {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val snackbarHostState = remember { SnackbarHostState() }

                val keepScreenOn = uiState.timer.isActive && !uiState.timer.isCompleted
                DisposableEffect(keepScreenOn) {
                    if (keepScreenOn) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                    onDispose {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                    }
                }

                LaunchedEffect(uiState.timer.isActive, uiState.timer.isCompleted) {
                    if (uiState.timer.isActive && !uiState.timer.isCompleted) {
                        WorkoutTimerService.start(context)
                    } else {
                        WorkoutTimerService.stop(context)
                    }
                }

                val notificationPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { /* Timer works seamlessly in-app even if notifications denied */ }

                LaunchedEffect(uiState.transientMessage, uiState.transientError) {
                    val msg = uiState.transientError ?: uiState.transientMessage
                    if (!msg.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(msg)
                        viewModel.clearTransientAlerts()
                    }
                }

                val requestNotificationIfNeeded = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PulsoRootContent(
                        uiState = uiState,
                        snackbarHostState = snackbarHostState,
                        onSelectTab = viewModel::selectTab,
                        onOpenRoutineDetail = viewModel::openRoutineDetail,
                        onOpenCustomRoutineDetail = viewModel::openCustomRoutineDetail,
                        onOpenCustomRoutineEditor = viewModel::openCustomRoutineEditor,
                        onSaveCustomRoutine = viewModel::saveCustomRoutine,
                        onDeleteCustomRoutine = viewModel::deleteCustomRoutine,
                        onResumeActiveTimer = viewModel::resumeActiveTimerScreen,
                        onDismissAudioWarning = viewModel::dismissAudioWarning,
                        onSelectVariant = viewModel::selectVariant,
                        onSelectBarMode = viewModel::selectBarBlockMode,
                        onMachineResistanceChange = viewModel::updateMachineResistance,
                        onUpdateAudioPreferences = viewModel::updateAudioPreferences,
                        onTestVoice = viewModel::testTtsVoice,
                        onCheckUpdates = viewModel::checkUpdatesManually,
                        onStartRoutine = { type ->
                            requestNotificationIfNeeded()
                            viewModel.startRoutine(type)
                        },
                        onStartCustomRoutine = { custom ->
                            requestNotificationIfNeeded()
                            viewModel.startCustomRoutine(custom)
                        },
                        onBack = viewModel::navigateBack,
                        onTogglePause = viewModel::togglePauseResume,
                        onSkipPrevious = viewModel::skipPrevious,
                        onSkipNext = viewModel::skipNext,
                        onCompleteReps = viewModel::completeRepBasedStep,
                        onPendingRepsChange = viewModel::updatePendingReps,
                        onPendingWeightChange = viewModel::updatePendingWeightKg,
                        onAcknowledgeHardware = viewModel::acknowledgeHardwareAlert,
                        onRequestAudioResume = viewModel::requestAudioResume,
                        onFinishToRpe = viewModel::finishEarlyToRpe,
                        onDiscardSession = viewModel::discardActiveOrPendingSession,
                        onRpeChange = viewModel::updateRpeScore,
                        onRpeNotesChange = viewModel::updateRpeNotes,
                        onSaveRpe = viewModel::savePendingRpeSession,
                        onDeleteSession = viewModel::deleteSession,
                        onRetryHistory = viewModel::retryLoadHistory
                    )

                    AppUpdateDialog(
                        state = uiState.update,
                        onUpdateNow = viewModel::downloadAndInstallUpdate,
                        onRemindLater = viewModel::snoozeUpdate,
                        onIgnoreVersion = viewModel::ignoreCurrentUpdate,
                        onDismiss = viewModel::dismissUpdateDialog
                    )
                }
            }
        }
    }
}

private data class NavItem(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@Composable
private fun PulsoRootContent(
    uiState: AppUiState,
    snackbarHostState: SnackbarHostState,
    onSelectTab: (MainTab) -> Unit,
    onOpenRoutineDetail: (RoutineType) -> Unit,
    onOpenCustomRoutineDetail: (Long) -> Unit,
    onOpenCustomRoutineEditor: (CustomRoutineModel?) -> Unit,
    onSaveCustomRoutine: (CustomRoutineModel) -> Unit,
    onDeleteCustomRoutine: (Long) -> Unit,
    onResumeActiveTimer: () -> Unit,
    onDismissAudioWarning: () -> Unit,
    onSelectVariant: (String, VariantLevel) -> Unit,
    onSelectBarMode: (BarBlockMode) -> Unit,
    onMachineResistanceChange: (String) -> Unit,
    onUpdateAudioPreferences: ((AudioPreferences) -> AudioPreferences) -> Unit,
    onTestVoice: () -> Unit,
    onCheckUpdates: () -> Unit,
    onStartRoutine: (RoutineType) -> Unit,
    onStartCustomRoutine: (CustomRoutineModel) -> Unit,
    onBack: () -> Unit,
    onTogglePause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onCompleteReps: () -> Unit,
    onPendingRepsChange: (Int) -> Unit,
    onPendingWeightChange: (String) -> Unit,
    onAcknowledgeHardware: () -> Unit,
    onRequestAudioResume: () -> Unit,
    onFinishToRpe: () -> Unit,
    onDiscardSession: () -> Unit,
    onRpeChange: (Int) -> Unit,
    onRpeNotesChange: (String) -> Unit,
    onSaveRpe: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onRetryHistory: () -> Unit
) {
    val navItems = remember {
        listOf(
            NavItem(MainTab.ROUTINES, R.string.nav_routines, Icons.Rounded.Timer, Icons.Outlined.Timer),
            NavItem(MainTab.HISTORY, R.string.nav_history, Icons.Rounded.History, Icons.Outlined.History),
            NavItem(MainTab.CALENDAR, R.string.nav_calendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth)
        )
    }

    when (val screen = uiState.currentScreen) {
        is AppScreen.RoutineDetail -> {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                RoutineDetailScreen(
                    routineType = screen.routineType,
                    variants = uiState.variants,
                    barBlockMode = uiState.barBlockMode,
                    machineResistance = uiState.machineResistance,
                    audioPreferences = uiState.audioPreferences,
                    availableSpanishVoices = uiState.availableSpanishVoices,
                    suggestGoogleVoiceUpdate = uiState.suggestGoogleVoiceUpdate,
                    isCheckingUpdates = uiState.update.isChecking,
                    onSelectVariant = onSelectVariant,
                    onSelectBarMode = onSelectBarMode,
                    onMachineResistanceChange = onMachineResistanceChange,
                    onUpdateAudioPreferences = onUpdateAudioPreferences,
                    onTestVoice = onTestVoice,
                    onCheckUpdates = onCheckUpdates,
                    onStartRoutine = { onStartRoutine(screen.routineType) },
                    onBack = onBack
                )
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                ) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        is AppScreen.CustomRoutineDetail -> {
            val custom = uiState.customRoutines.firstOrNull { it.id == screen.routineId }
            if (custom != null) {
                Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    RoutineDetailScreen(
                        routineType = RoutineType.CUSTOM,
                        customRoutine = custom,
                        variants = uiState.variants,
                        barBlockMode = uiState.barBlockMode,
                        machineResistance = uiState.machineResistance,
                        audioPreferences = uiState.audioPreferences,
                        availableSpanishVoices = uiState.availableSpanishVoices,
                        suggestGoogleVoiceUpdate = uiState.suggestGoogleVoiceUpdate,
                        isCheckingUpdates = uiState.update.isChecking,
                        onSelectVariant = onSelectVariant,
                        onSelectBarMode = onSelectBarMode,
                        onMachineResistanceChange = onMachineResistanceChange,
                        onUpdateAudioPreferences = onUpdateAudioPreferences,
                        onTestVoice = onTestVoice,
                        onCheckUpdates = onCheckUpdates,
                        onEditCustomRoutine = { onOpenCustomRoutineEditor(custom) },
                        onDeleteCustomRoutine = { onDeleteCustomRoutine(custom.id) },
                        onStartRoutine = { onStartCustomRoutine(custom) },
                        onBack = onBack
                    )
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp)
                    ) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else {
                LaunchedEffect(Unit) { onBack() }
            }
        }
        is AppScreen.CustomRoutineEditor -> {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                CustomRoutineEditorScreen(
                    initialRoutine = screen.editingRoutine,
                    isSaving = uiState.isSavingCustomRoutine,
                    errorMessage = uiState.customEditorError,
                    onSave = onSaveCustomRoutine,
                    onBack = onBack
                )
            }
        }
        AppScreen.ActiveTimer -> {
            Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                ActiveTimerScreen(
                    snapshot = uiState.timer,
                    audioFocusLost = uiState.audioFocusLost,
                    audioWarning = uiState.audioWarning,
                    onTogglePause = onTogglePause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onCompleteReps = onCompleteReps,
                    onPendingRepsChange = onPendingRepsChange,
                    onPendingWeightChange = onPendingWeightChange,
                    onAcknowledgeHardware = onAcknowledgeHardware,
                    onRequestAudioResume = onRequestAudioResume,
                    onFinishToRpe = onFinishToRpe,
                    onDiscardAndExit = onDiscardSession,
                    onBackToTabs = onBack
                )
            }
        }
        AppScreen.RpeLog -> {
            val pending = uiState.pendingRpe
            if (pending != null) {
                Box(modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                    RpeLogScreen(
                        pending = pending,
                        errorMessage = uiState.transientError,
                        onRpeChange = onRpeChange,
                        onNotesChange = onRpeNotesChange,
                        onSave = onSaveRpe,
                        onDiscard = onDiscardSession
                    )
                }
            } else {
                LaunchedEffect(Unit) { onBack() }
            }
        }
        AppScreen.MainTabs -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                navItems.forEach { item ->
                                    val selected = uiState.currentTab == item.tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { onSelectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(item.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                            indicatorColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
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
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                navItems.forEach { item ->
                                    val selected = uiState.currentTab == item.tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { onSelectTab(item.tab) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                                contentDescription = stringResource(item.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(item.labelRes)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedTextColor = MaterialTheme.colorScheme.onBackground,
                                            indicatorColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (uiState.currentTab) {
                                MainTab.ROUTINES -> HomeScreen(
                                    activeTimer = uiState.timer,
                                    customRoutines = uiState.customRoutines,
                                    sessionsCount = uiState.history.sessions.size,
                                    audioWarning = uiState.audioWarning,
                                    onSelectRoutine = onOpenRoutineDetail,
                                    onSelectCustomRoutine = onOpenCustomRoutineDetail,
                                    onCreateCustomRoutine = { onOpenCustomRoutineEditor(null) },
                                    onEditCustomRoutine = { onOpenCustomRoutineEditor(it) },
                                    onDeleteCustomRoutine = onDeleteCustomRoutine,
                                    onResumeActiveTimer = onResumeActiveTimer,
                                    onDismissAudioWarning = onDismissAudioWarning
                                )
                                MainTab.HISTORY -> HistoryScreen(
                                    state = uiState.history,
                                    onDeleteSession = onDeleteSession,
                                    onRetry = onRetryHistory
                                )
                                MainTab.CALENDAR -> WeeklyCalendarScreen(
                                    sessions = uiState.history.sessions
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

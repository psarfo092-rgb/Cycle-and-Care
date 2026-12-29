package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.core.IsoDate
import com.example.core.SecurityManager
import com.example.data.db.UserSettingKeys
import com.example.ui.components.BundledArtwork
import com.example.ui.components.PinEntryScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.CycleCalendarScreen
import com.example.ui.screens.DailyCheckInScreen
import com.example.ui.screens.EmergencyScreen
import com.example.ui.screens.HealthCentreScreen
import com.example.ui.screens.HealthLibraryScreen
import com.example.ui.screens.MyFirstPeriodScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.WellnessScreen
import com.example.ui.screens.TodayDashboardScreen
import com.example.ui.theme.CycleCareTheme
import kotlinx.coroutines.delay

object Routes {
    const val TODAY = "today"
    const val CYCLE = "cycle"
    const val WELLNESS = "wellness"
    const val HEALTH = "health"
    const val PROFILE = "profile"

    const val CHECK_IN = "check_in"
    const val FIRST_PERIOD = "first_period"
    const val LIBRARY = "library"
    const val REPORTS = "reports"
    const val EMERGENCY = "emergency"
    const val ADMIN = "admin"
}

private data class TopTabItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val TOP_TABS = listOf(
    TopTabItem(Routes.TODAY, "Today", Icons.Filled.Today, Icons.Outlined.Today, "nav_today"),
    TopTabItem(Routes.CYCLE, "Cycle", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_cycle"),
    TopTabItem(Routes.WELLNESS, "Wellness", Icons.Filled.SelfImprovement, Icons.Outlined.SelfImprovement, "nav_wellness"),
    TopTabItem(Routes.HEALTH, "Health", Icons.Filled.LocalHospital, Icons.Outlined.LocalHospital, "nav_health"),
    TopTabItem(Routes.PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
)

@Composable
fun CycleCareApp(viewModel: CycleCareViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isLocked by viewModel.isAppLocked.collectAsStateWithLifecycle()
    val isAdminUnlocked by viewModel.isAdminUnlocked.collectAsStateWithLifecycle()
    val duplicatePrompt by viewModel.duplicatePrompt.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestorePreview.collectAsStateWithLifecycle()

    var showSplash by rememberSaveable { mutableStateOf(true) }
    var lockError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        delay(950)
        showSplash = false
    }

    val darkTheme = when (state.darkModeSetting) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    CycleCareTheme(darkTheme = darkTheme) {
        Crossfade(targetState = Triple(showSplash || !state.isReady, isLocked, Unit), label = "app_root") { (splash, locked, _) ->
            when {
                splash -> BrandSplashScreen()
                locked -> PinEntryScreen(
                    title = "Cycle & Care Locked",
                    subtitle = "Enter your personal PIN to view your private health records.",
                    errorMessage = lockError,
                    primaryButtonLabel = "Unlock App",
                    showLogo = true,
                    onSubmitPin = { pin ->
                        when (val res = viewModel.verifyAppPin(pin)) {
                            is SecurityManager.PinVerifyResult.Success -> lockError = null
                            is SecurityManager.PinVerifyResult.Invalid ->
                                lockError = "Incorrect PIN. ${res.remainingAttempts} attempt(s) remaining."
                            is SecurityManager.PinVerifyResult.LockedOut ->
                                lockError = "Too many attempts. Try again in ${res.secondsRemaining}s."
                            SecurityManager.PinVerifyResult.NotConfigured -> lockError = null
                        }
                    }
                )
                else -> MainAppScaffold(
                    state = state,
                    viewModel = viewModel,
                    isAdminUnlocked = isAdminUnlocked,
                    duplicatePrompt = duplicatePrompt,
                    pendingRestore = pendingRestore
                )
            }
        }
    }
}

@Composable
private fun BrandSplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            BundledArtwork(
                drawableResId = R.drawable.ic_cycle_care_emblem,
                contentDescription = "Cycle & Care Logo",
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(28.dp))
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Cycle & Care",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Understand Your Cycle. Care for You.",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Offline • Private • Made for You",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MainAppScaffold(
    state: MainUiState,
    viewModel: CycleCareViewModel,
    isAdminUnlocked: Boolean,
    duplicatePrompt: DuplicateCheckInPrompt?,
    pendingRestore: Pair<android.net.Uri, com.example.core.BackupSummaryInfo>?
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.TODAY

    var pendingOpenAddPeriod by rememberSaveable { mutableStateOf(false) }
    var checkInInitialDateIso by rememberSaveable { mutableStateOf(IsoDate.today().toIsoString()) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    fun navigateTopTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showBottomBar = currentRoute in TOP_TABS.map { it.route }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    TOP_TABS.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = { navigateTopTab(tab.route) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label
                                )
                            },
                            label = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            ),
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.TODAY,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Routes.TODAY) {
                TodayDashboardScreen(
                    state = state,
                    onRecordPeriod = {
                        pendingOpenAddPeriod = true
                        navigateTopTab(Routes.CYCLE)
                    },
                    onOpenCheckIn = {
                        checkInInitialDateIso = IsoDate.today().toIsoString()
                        navController.navigate(Routes.CHECK_IN)
                    },
                    onOpenCalendar = { navigateTopTab(Routes.CYCLE) },
                    onOpenHealthCentre = { navigateTopTab(Routes.HEALTH) },
                    onOpenFirstPeriod = { navController.navigate(Routes.FIRST_PERIOD) },
                    onOpenWellness = { navigateTopTab(Routes.WELLNESS) },
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                    onOpenEmergency = { navController.navigate(Routes.EMERGENCY) },
                    onOpenLibrary = { navController.navigate(Routes.LIBRARY) }
                )
            }

            composable(Routes.CYCLE) {
                CycleCalendarScreen(
                    state = state,
                    openAddDialogInitially = pendingOpenAddPeriod,
                    onConsumeInitialAdd = { pendingOpenAddPeriod = false },
                    onAddPeriod = { sd, ed, flow, notes -> viewModel.addPeriod(sd, ed, flow, notes) },
                    onUpdatePeriod = { rec, sd, ed, flow, notes -> viewModel.updatePeriod(rec, sd, ed, flow, notes) },
                    onDeletePeriod = { id -> viewModel.deletePeriod(id) },
                    onOpenCheckInForDate = { date ->
                        checkInInitialDateIso = date.toIsoString()
                        navController.navigate(Routes.CHECK_IN)
                    }
                )
            }

            composable(Routes.WELLNESS) {
                WellnessScreen(state = state)
            }

            composable(Routes.HEALTH) {
                HealthCentreScreen(
                    state = state,
                    onOpenFirstPeriod = { navController.navigate(Routes.FIRST_PERIOD) },
                    onOpenLibrary = { navController.navigate(Routes.LIBRARY) },
                    onOpenEmergency = { navController.navigate(Routes.EMERGENCY) }
                )
            }

            composable(Routes.PROFILE) {
                ProfileScreen(
                    state = state,
                    pendingRestore = pendingRestore,
                    onSetDisplayName = { viewModel.setUserSetting(UserSettingKeys.DISPLAY_NAME, it) },
                    onSetDarkMode = { viewModel.setUserSetting(UserSettingKeys.DARK_MODE, it) },
                    onSetAutoLockMinutes = { viewModel.setUserSetting(UserSettingKeys.AUTO_LOCK_MINUTES, it.toString()) },
                    onSetAppPin = { viewModel.setAppPin(it) },
                    onDisableAppPin = { viewModel.disableAppPin(it) },
                    onLockNow = { viewModel.lockNow() },
                    onSaveReminder = { viewModel.saveReminder(it) },
                    onExportBackup = { viewModel.exportBackup(it) },
                    onInspectRestore = { viewModel.inspectBackupForRestore(it) },
                    onConfirmRestore = { viewModel.confirmRestoreBackup() },
                    onCancelRestore = { viewModel.cancelRestorePreview() },
                    onErasePersonalRecords = { viewModel.erasePersonalRecords() },
                    onOpenEmergency = { navController.navigate(Routes.EMERGENCY) },
                    onOpenAdmin = { navController.navigate(Routes.ADMIN) },
                    onOpenReports = { navController.navigate(Routes.REPORTS) },
                    onEmitMessage = { viewModel.emitMessage(it) }
                )
            }

            composable(Routes.CHECK_IN) {
                BackHandler { navController.popBackStack() }
                DailyCheckInScreen(
                    state = state,
                    initialDate = IsoDate.parse(checkInInitialDateIso) ?: IsoDate.today(),
                    duplicatePrompt = duplicatePrompt,
                    onBack = { navController.popBackStack() },
                    onSave = { id, date, mood, energy, wellbeing, syms, discomfort, sleep, obs, notes ->
                        viewModel.saveCheckIn(id, date, mood, energy, wellbeing, syms, discomfort, sleep, obs, notes)
                    },
                    onConfirmOverwrite = { viewModel.confirmOverwriteDuplicateCheckIn() },
                    onDismissOverwrite = { viewModel.dismissDuplicatePrompt() },
                    onDelete = { viewModel.deleteCheckIn(it) }
                )
            }

            composable(Routes.FIRST_PERIOD) {
                BackHandler { navController.popBackStack() }
                MyFirstPeriodScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onRecordFirstPeriod = {
                        pendingOpenAddPeriod = true
                        navigateTopTab(Routes.CYCLE)
                    }
                )
            }

            composable(Routes.LIBRARY) {
                BackHandler { navController.popBackStack() }
                HealthLibraryScreen(
                    state = state,
                    onOpenDocumentIntent = { viewModel.openDocumentIntent(it) },
                    onReadTextPreview = { viewModel.readDocumentTextPreview(it) },
                    onEmitMessage = { viewModel.emitMessage(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.REPORTS) {
                BackHandler { navController.popBackStack() }
                ReportsScreen(
                    state = state,
                    onExportReport = { viewModel.exportReport(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.EMERGENCY) {
                BackHandler { navController.popBackStack() }
                EmergencyScreen(
                    state = state,
                    onSaveContact = { viewModel.saveEmergencyContact(it) },
                    onDeleteContact = { viewModel.deleteEmergencyContact(it) },
                    onEmitMessage = { viewModel.emitMessage(it) },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Routes.ADMIN) {
                BackHandler {
                    viewModel.lockAdmin()
                    navController.popBackStack()
                }
                AdminDashboardScreen(
                    state = state,
                    isAdminUnlocked = isAdminUnlocked,
                    onSetupAdminPin = { viewModel.setupOrChangeAdminPin(it) },
                    onVerifyAdminPin = { viewModel.verifyAdminPin(it) },
                    onLockAdmin = { viewModel.lockAdmin() },
                    onSaveArticle = { viewModel.saveArticle(it) },
                    onUpdateReviewStatus = { id, status, reviewer -> viewModel.updateArticleStatus(id, status, reviewer) },
                    onDeleteArticle = { viewModel.deleteArticle(it) },
                    onResetArticles = { viewModel.resetDefaultArticles() },
                    onImportDocument = { uri, title, cat, desc -> viewModel.importDocument(uri, title, cat, desc) },
                    onUpdateDocument = { doc, title, cat, desc -> viewModel.updateDocument(doc, title, cat, desc) },
                    onDeleteDocument = { viewModel.deleteDocument(it) },
                    onUpdateEmergency = { num, country, note -> viewModel.updateDefaultEmergency(num, country, note) },
                    onSetAdminSetting = { k, v -> viewModel.setAdminSetting(k, v) },
                    onResetAllData = { viewModel.eraseAllAppData() },
                    onBack = {
                        viewModel.lockAdmin()
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}

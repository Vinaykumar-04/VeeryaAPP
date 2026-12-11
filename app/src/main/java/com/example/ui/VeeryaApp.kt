package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DateUtils
import com.example.data.ModuleName
import com.example.data.TrainingIntelligence
import com.example.ui.components.AacharyaComingSoonSheet
import com.example.ui.components.AmbientBackground
import com.example.ui.components.ExploreHubSheet
import com.example.ui.components.ForceUpdateBlockingDialog
import com.example.ui.components.GlossyGlassOpticalOverlay
import com.example.monetization.VeeryaRewardedAdManager
import com.example.ui.components.PostWorkoutSummaryModal
import com.example.ui.components.SmartLimitRewardSheet
import com.example.ui.components.TargetCelebrationOverlay
import com.example.ui.components.rememberActiveDateKey
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.screens.CharyaScreen
import com.example.ui.screens.GrowScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.NutritionScreen
import com.example.ui.screens.ProfileHubScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StepsScreen
import com.example.ui.screens.TrainScreen
import com.example.ui.screens.TutorialScreen
import com.example.ui.screens.VeeryaProPaywallScreen
import com.example.ui.screens.WellnessScreen
import com.example.ui.screens.findActivity
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import com.example.viewmodel.VeeryaViewModel
import kotlinx.coroutines.launch

private enum class LumaDockTab(
    val label: String,
    val icon: ImageVector,
    val module: ModuleName
) {
    Home("Home", Icons.Filled.Home, ModuleName.Home),
    Charya("Charya", Icons.Filled.LocalFireDepartment, ModuleName.Charya),
    Train("Train", Icons.Filled.FitnessCenter, ModuleName.Train),
    Fuel("Fuel", Icons.Filled.Restaurant, ModuleName.Nutrition),
    Wellness("Wellness", Icons.Filled.Favorite, ModuleName.Wellness)
}

private val secondaryModules = setOf(
    ModuleName.Steps,
    ModuleName.Grow,
    ModuleName.Insights,
    ModuleName.Settings
)

@Composable
fun VeeryaApp(
    viewModel: VeeryaViewModel,
    widthSizeClass: WindowWidthSizeClass,
    pendingDeepLinkModule: ModuleName? = null,
    onConsumeDeepLink: () -> Unit = {},
    onReplayBrandReveal: () -> Unit = {},
    onSignOut: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalVeeryaHaptics.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val activeDateKey = rememberActiveDateKey()
    val isWideLayout = widthSizeClass != WindowWidthSizeClass.Compact
    var showProfileHub by remember { mutableStateOf(false) }
    var showExploreSheet by remember { mutableStateOf(false) }
    var showAacharyaSheet by remember { mutableStateOf(false) }
    var lastOriginLabel by remember { mutableStateOf("Profile") }
    var hideBottomDock by remember { mutableStateOf(false) }

    val showUndoDeleteSnackbar: (String, () -> Unit) -> Unit = { message, onUndo ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = "UNDO",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                haptics.select()
                onUndo()
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncStepsFromWidgetIfNewer()
                viewModel.syncChecklistFromWidgetIfChanged()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(pendingDeepLinkModule) {
        if (pendingDeepLinkModule != null) {
            showProfileHub = false
            lastOriginLabel = "Home"
            viewModel.navigateTo(pendingDeepLinkModule)
            onConsumeDeepLink()
        }
    }

    if (uiState.showTutorialOverlay) {
        TutorialScreen(
            primaryFinishLabel = "Start Using Veerya",
            onBack = viewModel::completeTutorial,
            onComplete = viewModel::completeTutorial,
            onJumpToModule = { target ->
                viewModel.completeTutorial()
                showProfileHub = false
                viewModel.navigateTo(target)
            }
        )
        return
    }

    LaunchedEffect(uiState.statusBanner) {
        val msg = uiState.statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val backupText = viewModel.buildBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(backupText.toByteArray(Charsets.UTF_8))
                }
                viewModel.showStatus("Backup exported successfully.")
            } catch (_: Exception) {
                viewModel.showStatus("Failed to export backup file.")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (raw != null) {
                    viewModel.importBackupJson(raw)
                } else {
                    viewModel.showStatus("Unable to read selected file.")
                }
            } catch (_: Exception) {
                viewModel.showStatus("Invalid backup file.")
            }
        }
    }

    val triggerExport: () -> Unit = {
        val fileName = "veerya-charyaa-backup-${DateUtils.localDateKey()}.json"
        exportLauncher.launch(fileName)
    }

    val triggerImport: () -> Unit = {
        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
    }

    val navigateFromHome: (ModuleName) -> Unit = { target ->
        if (target in secondaryModules) {
            lastOriginLabel = "Home"
        }
        showProfileHub = false
        viewModel.navigateTo(target)
    }

    val navigateFromProfile: (ModuleName) -> Unit = { target ->
        lastOriginLabel = "Profile"
        showProfileHub = false
        viewModel.navigateTo(target)
    }

    val navigateBackFromSubModule: () -> Unit = {
        if (lastOriginLabel == "Profile") {
            showProfileHub = true
        } else {
            showProfileHub = false
            viewModel.navigateTo(ModuleName.Home)
        }
    }

    val selectTab: (LumaDockTab) -> Unit = { tab ->
        haptics.tap()
        showProfileHub = false
        viewModel.navigateTo(tab.module)
    }

    val activeTab: LumaDockTab? = when {
        showProfileHub -> null
        uiState.activePage == ModuleName.Home -> LumaDockTab.Home
        uiState.activePage == ModuleName.Charya -> LumaDockTab.Charya
        uiState.activePage == ModuleName.Train -> LumaDockTab.Train
        uiState.activePage == ModuleName.Nutrition -> LumaDockTab.Fuel
        uiState.activePage == ModuleName.Wellness -> LumaDockTab.Wellness
        else -> null
    }

    val canNavigateBack = showProfileHub || uiState.activePage != ModuleName.Home
    BackHandler(enabled = canNavigateBack) {
        when {
            !showProfileHub && uiState.activePage in secondaryModules && lastOriginLabel == "Profile" -> {
                showProfileHub = true
            }
            showProfileHub -> {
                showProfileHub = false
                viewModel.navigateTo(ModuleName.Home)
            }
            else -> {
                viewModel.navigateBack()
            }
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(uiState.activePage, showProfileHub) {
        if (uiState.activePage != ModuleName.Train || showProfileHub) {
            hideBottomDock = false
        }
        scrollState.scrollTo(0)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            val viewKey = if (showProfileHub) "PROFILE_HUB" else uiState.activePage.name
            AnimatedContent(
                targetState = viewKey,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "luma_module_content",
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
            ) { targetKey ->
                val todayKeyForReadiness = activeDateKey
                val todayReadiness = remember(
                    uiState.wellnessLogs,
                    uiState.workouts,
                    uiState.customization.sleepTargetHours,
                    uiState.customization.restingHrBaselineBpm,
                    todayKeyForReadiness
                ) {
                    TrainingIntelligence.computeDailyReadiness(
                        todayWellness = uiState.wellnessLogs.firstOrNull { it.date == todayKeyForReadiness }
                            ?: uiState.wellnessLogs.firstOrNull(),
                        workouts = uiState.workouts,
                        sleepTargetHours = uiState.customization.sleepTargetHours,
                        restingHrBaselineBpm = uiState.customization.restingHrBaselineBpm,
                        referenceDateKey = todayKeyForReadiness
                    )
                }

                if (targetKey == ModuleName.Home.name) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding()
                    ) {
                        HomeScreen(
                            userProfile = uiState.userProfile,
                            profilePhotoPath = uiState.customization.profilePhotoPath,
                            completedTasks = uiState.completedTasks,
                            todoTasks = uiState.todoTasks,
                            todoXp = uiState.todoXp,
                            todoRemindersEnabled = uiState.todoRemindersEnabled,
                            habits = uiState.habits,
                            workouts = uiState.workouts,
                            stepLog = uiState.stepLog,
                            foodLogs = uiState.foodLogs,
                            nutritionGoal = uiState.nutritionGoal,
                            wellnessLogs = uiState.wellnessLogs,
                            goals = uiState.goals,
                            theme = uiState.theme,
                            customization = uiState.customization,
                            dailyReadiness = todayReadiness,
                            isPro = uiState.isProEffective,
                            onToggleTask = viewModel::toggleTask,
                            onAddTodoTask = viewModel::addTodoTask,
                            onToggleTodoTask = viewModel::toggleTodoTask,
                            onDeleteTodoTask = { id ->
                                val removed = uiState.todoTasks.firstOrNull { it.id == id }
                                viewModel.deleteTodoTask(id)
                                if (removed != null) {
                                    showUndoDeleteSnackbar("Deleted \"${removed.title.take(28)}\"") {
                                        viewModel.restoreTodoTask(removed)
                                    }
                                }
                            },
                            onToggleTodoReminders = viewModel::setTodoRemindersEnabled,
                            onToggleTheme = viewModel::toggleTheme,
                            onOpenTutorial = viewModel::openTutorial,
                            onOpenProfile = { showProfileHub = true },
                            onNavigate = navigateFromHome,
                            isWideLayout = isWideLayout,
                            aacharyaWaitlist = uiState.aacharyaWaitlist,
                            onOpenExplore = { showExploreSheet = true },
                            onOpenAacharya = { showAacharyaSheet = true },
                            appUpdateInfo = uiState.appUpdateInfo?.takeIf {
                                !uiState.updateBannerDismissed && it.isOptionalUpdateAvailable
                            },
                            onDownloadUpdate = { viewModel.openAppUpdateDownload(context) },
                            onDismissUpdate = viewModel::dismissUpdateBanner,
                            tapasyaUnlocked = uiState.tapasyaUnlocked,
                            onUnlockTapasyaMode = viewModel::unlockTapasyaMode
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(scrollState)
                            .statusBarsPadding()
                            .imePadding()
                            .padding(horizontal = 16.dp)
                            .padding(top = 12.dp, bottom = if (hideBottomDock) 28.dp else 120.dp)
                            .navigationBarsPadding()
                    ) {
                        if (targetKey == "PROFILE_HUB") {
                            ProfileHubScreen(
                                uiState = uiState,
                                onNavigate = navigateFromProfile,
                                onBack = { showProfileHub = false },
                                onToggleTheme = viewModel::toggleTheme,
                                onReplayTutorial = viewModel::openTutorial,
                                onReplayBrandReveal = onReplayBrandReveal,
                                onSignOut = onSignOut,
                                onOpenPaywall = viewModel::openPaywall,
                                onUpdateBodyWeightKg = viewModel::updateBodyWeightKg
                            )
                        } else {
                            when (uiState.activePage) {
                                ModuleName.Home -> Unit
                                ModuleName.Charya -> CharyaScreen(
                                    habits = uiState.habits,
                                    onAddHabit = viewModel::addHabit,
                                    onDeleteHabit = { id ->
                                        val removed = uiState.habits.firstOrNull { it.id == id }
                                        viewModel.deleteHabit(id)
                                        if (removed != null) {
                                            showUndoDeleteSnackbar("Deleted \"${removed.title.take(28)}\"") {
                                                viewModel.restoreHabit(removed)
                                            }
                                        }
                                    },
                                    onToggleHabit = viewModel::toggleHabit
                                )
                                ModuleName.Train -> TrainScreen(
                                    workouts = uiState.workouts,
                                    trainingProfile = uiState.trainingProfile,
                                    isGeneratingSplitPlan = uiState.isGeneratingSplitPlan,
                                    aiWorkoutState = uiState.aiWorkoutState,
                                    weightUnit = uiState.customization.weightUnit,
                                    bodyWeightKg = uiState.customization.bodyWeightKg,
                                    todayCaloriesBurned = uiState.todayCaloriesBurned,
                                    dailyReadiness = todayReadiness,
                                    onOpenWellness = { selectTab(LumaDockTab.Wellness) },
                                    onUpdateBodyWeightKg = viewModel::updateBodyWeightKg,
                                    onCompleteOnboarding = viewModel::completeTrainingOnboarding,
                                    onSwitchDiscipline = viewModel::switchTrainingDiscipline,
                                    onUpdateVariationsPerSession = viewModel::updateVariationsPerSession,
                                    onAdvanceSplitDay = viewModel::advanceCompletedSplitDay,
                                    onSwapSplitExercise = viewModel::swapSplitExercise,
                                    onGenerateWorkout = viewModel::generateAiWorkout,
                                    onLogGeneratedExercises = viewModel::logGeneratedExercises,
                                    onAddWorkout = { ex, s, r, w, d, h, c ->
                                        viewModel.addWorkout(ex, s, r, w, d, h, c)
                                    },
                                    onLogCustomWorkoutActivity = viewModel::logCustomWorkoutActivity,
                                    onFinishWorkoutSession = { title ->
                                        viewModel.finishWorkoutSession(sessionTitle = title, advanceSplitDay = false)
                                    },
                                    onDeleteWorkout = { id ->
                                        val removed = uiState.workouts.firstOrNull { it.id == id }
                                        viewModel.deleteWorkout(id)
                                        if (removed != null) {
                                            showUndoDeleteSnackbar("Removed \"${removed.exercise.take(28)}\"") {
                                                viewModel.restoreWorkout(removed)
                                            }
                                        }
                                    },
                                    customExercises = uiState.customExercises,
                                    onAddCustomExercise = viewModel::addCustomExercise,
                                    onDeleteCustomExercise = viewModel::deleteCustomExercise,
                                    isPro = uiState.isProEffective,
                                    remainingSmartUsesToday = uiState.remainingSmartUsesToday,
                                    dailySmartAllowanceToday = uiState.dailySmartAllowanceToday,
                                    onOpenPaywall = viewModel::openPaywall,
                                    onHideBottomBarChanged = { hideBottomDock = it },
                                    onResetScroll = {
                                        coroutineScope.launch { scrollState.scrollTo(0) }
                                    }
                                )
                                ModuleName.Nutrition -> NutritionScreen(
                                    foodLogs = uiState.foodLogs,
                                    nutritionGoal = uiState.nutritionGoal,
                                    aiFoodState = uiState.aiFoodState,
                                    onCalculateFoodAi = viewModel::calculateFoodNutritionWithAi,
                                    onClearAiFoodState = viewModel::clearAiFoodState,
                                    onAddFood = viewModel::addFood,
                                    onDeleteFood = { id ->
                                        val removed = uiState.foodLogs.firstOrNull { it.id == id }
                                        viewModel.deleteFood(id)
                                        if (removed != null) {
                                            showUndoDeleteSnackbar("Removed \"${removed.name.take(28)}\"") {
                                                viewModel.restoreFood(removed)
                                            }
                                        }
                                    },
                                    onUpdateGoal = viewModel::updateNutritionGoal,
                                    todayCaloriesBurned = uiState.todayCaloriesBurned,
                                    bodyWeightKg = uiState.customization.bodyWeightKg,
                                    weightUnit = uiState.customization.weightUnit,
                                    onUpdateBodyWeightKg = viewModel::updateBodyWeightKg,
                                    isPro = uiState.isProEffective,
                                    remainingSmartUsesToday = uiState.remainingSmartUsesToday,
                                    dailySmartAllowanceToday = uiState.dailySmartAllowanceToday,
                                    onOpenPaywall = viewModel::openPaywall
                                )
                                ModuleName.Wellness -> WellnessScreen(
                                    logs = uiState.wellnessLogs,
                                    workouts = uiState.workouts,
                                    onSaveLog = viewModel::saveWellnessLog,
                                    onLogWaterPour = viewModel::logWaterPour,
                                    onUpdateWaterTarget = viewModel::updateWaterTargetLiters,
                                    onApplySyncedSleep = viewModel::applySyncedSleep,
                                    onApplySyncedWatchVitals = viewModel::applySyncedWatchVitals,
                                    onSaveManualWatchVitals = viewModel::saveManualWatchVitals,
                                    onSaveMorningCheckIn = viewModel::saveMorningRecoveryCheckIn,
                                    onLogVagalPulseCheck = viewModel::logVagalPulseCheck,
                                    onShowStatus = viewModel::showStatus,
                                    customization = uiState.customization,
                                    isPro = uiState.isProEffective,
                                    onOpenPaywall = viewModel::openPaywall
                                )
                                ModuleName.Steps -> StepsScreen(
                                    stepLog = uiState.stepLog,
                                    sensorStatus = uiState.stepSensorStatus,
                                    onRefreshStepPermission = viewModel::refreshStepPermission,
                                    onToggleAutoSync = viewModel::setStepAutoSync,
                                    onSaveSteps = viewModel::saveSteps,
                                    backLabel = lastOriginLabel,
                                    onBack = navigateBackFromSubModule
                                )
                                ModuleName.Grow -> GrowScreen(
                                    goals = uiState.goals,
                                    onAddGoal = viewModel::addGoal,
                                    onUpdateGoal = viewModel::updateGoal,
                                    onDeleteGoal = { id ->
                                        val removed = uiState.goals.firstOrNull { it.id == id }
                                        viewModel.deleteGoal(id)
                                        if (removed != null) {
                                            showUndoDeleteSnackbar("Deleted \"${removed.title.take(28)}\"") {
                                                viewModel.restoreGoal(removed)
                                            }
                                        }
                                    },
                                    backLabel = lastOriginLabel,
                                    onBack = navigateBackFromSubModule
                                )
                                ModuleName.Insights -> InsightsScreen(
                                    habits = uiState.habits,
                                    workouts = uiState.workouts,
                                    wellnessLogs = uiState.wellnessLogs,
                                    goals = uiState.goals,
                                    stepLog = uiState.stepLog,
                                    isWideLayout = isWideLayout,
                                    isPro = uiState.isProEffective,
                                    onOpenPaywall = viewModel::openPaywall,
                                    backLabel = lastOriginLabel,
                                    onBack = navigateBackFromSubModule
                                )
                                ModuleName.Settings -> SettingsScreen(
                                    theme = uiState.theme,
                                    customization = uiState.customization,
                                    stepLog = uiState.stepLog,
                                    foodLogs = uiState.foodLogs,
                                    nutritionGoal = uiState.nutritionGoal,
                                    wellnessLogs = uiState.wellnessLogs,
                                    todoTasks = uiState.todoTasks,
                                    todoXp = uiState.todoXp,
                                    todoRemindersEnabled = uiState.todoRemindersEnabled,
                                    userProfile = uiState.userProfile,
                                    userPhoneNumber = uiState.userPhoneNumber,
                                    onThemeChange = viewModel::setTheme,
                                    onUpdateCustomization = viewModel::updateCustomization,
                                    onUpdateProfile = viewModel::updateProfileSettings,
                                    onSelectProfilePhoto = viewModel::setProfilePhotoFromUri,
                                    onRemoveProfilePhoto = viewModel::removeProfilePhoto,
                                    onSendTestThreeHourAlert = viewModel::sendTestThreeHourAlert,
                                    onSendTestFoodAlert = viewModel::sendTestFoodAlert,
                                    onSendTestStepAlert = viewModel::sendTestStepAlert,
                                    onPinHydrationWidget = viewModel::pinHydrationWidget,
                                    onPinPriorityWidget = viewModel::pinPriorityWidget,
                                    onPinStepsWidget = viewModel::pinStepsWidget,
                                    onPinFuelWidget = viewModel::pinFuelWidget,
                                    onPinChecklistWidget = viewModel::pinChecklistWidget,
                                    onReplayTutorial = viewModel::openTutorial,
                                    onSignOut = onSignOut,
                                    onExportData = triggerExport,
                                    onImportData = triggerImport,
                                    onClearAllData = viewModel::clearAllData,
                                    isPro = uiState.isProEffective,
                                    proState = uiState.proState,
                                    remainingSmartUsesToday = uiState.remainingSmartUsesToday,
                                    dailySmartAllowanceToday = uiState.dailySmartAllowanceToday,
                                    onOpenPaywall = viewModel::openPaywall,
                                    onRestorePurchases = viewModel::restoreProPurchases,
                                    onOpenSmartLimitSheet = { viewModel.openSmartLimitSheet("Daily Smart Quota") },
                                    onOpenHealthConnect = { selectTab(LumaDockTab.Wellness) },
                                    appUpdateInfo = uiState.appUpdateInfo,
                                    onDownloadUpdate = { viewModel.openAppUpdateDownload(context) },
                                    selectedAppIconBackground = uiState.selectedAppIconBackground,
                                    matchAppIconToTheme = uiState.matchAppIconToTheme,
                                    isRoyalGoldIconUnlocked = uiState.isRoyalGoldIconUnlocked,
                                    onSelectAppIconBackground = viewModel::selectAppIconBackground,
                                    onToggleMatchAppIconToTheme = viewModel::setMatchAppIconToTheme,
                                    onShowMessage = viewModel::showStatus,
                                    backLabel = lastOriginLabel,
                                    onBack = navigateBackFromSubModule
                                )
                            }
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 90.dp, start = 16.dp, end = 16.dp)
        ) { snackbarData ->
            val vc = VeeryaTheme.colors
            Snackbar(
                snackbarData = snackbarData,
                shape = RoundedCornerShape(16.dp),
                containerColor = if (vc.isDark) Color.Black else vc.surfaceElevated,
                contentColor = if (vc.isDark) Color.White else vc.foreground,
                actionColor = readableAccentText(CrimsonAccent, vc.isDark),
                modifier = Modifier.border(
                    BorderStroke(1.dp, if (vc.isDark) Color.White.copy(alpha = 0.24f) else vc.border),
                    RoundedCornerShape(16.dp)
                )
            )
        }

        if (!hideBottomDock) {
            LumaFloatingPillDock(
                activeTab = activeTab,
                onSelectTab = selectTab,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        TargetCelebrationOverlay(
            event = uiState.activeCelebration,
            onDismiss = viewModel::dismissCelebration
        )

        if (uiState.paywallVisible) {
            VeeryaProPaywallScreen(
                billingCatalog = uiState.billingCatalog,
                featureHighlight = uiState.paywallSourceFeature,
                proActive = uiState.proState.isProActiveNow(),
                trialUsed = uiState.trialUsed,
                isTrialActive = uiState.isTrialActive,
                trialDaysRemaining = uiState.trialDaysRemaining,
                isActivatingTrial = uiState.isActivatingTrial,
                trialErrorMessage = uiState.trialErrorMessage,
                awaitingTrialPaymentVerification = uiState.awaitingTrialPaymentVerification,
                isGuestUser = uiState.isLocalGuest || uiState.isAnonymousUser,
                onDismissTrialError = viewModel::clearTrialError,
                onStartRazorpayTrialCheckout = viewModel::startRazorpayTrialCheckout,
                onActivateFreeTrial = viewModel::activateSevenDayTrial,
                onLaunchPurchase = viewModel::launchProPurchase,
                onDirectUpiSuccess = viewModel::recordVerifiedDirectUpiEntitlement,
                onLaunchRazorpay = viewModel::launchRazorpayDirectCheckout,
                onRefreshCloudStatus = { viewModel.refreshCloudEntitlement(silentIfFree = false) },
                onRestorePurchases = viewModel::restoreProPurchases,
                onShowMessage = viewModel::showStatus,
                onDismiss = viewModel::dismissPaywall
            )
        }
    }

    if (uiState.smartLimitSheetVisible) {
        val hostActivity = remember(context) { context.findActivity() }
        SmartLimitRewardSheet(
            sourceLabel = uiState.smartLimitSourceLabel ?: "Smart Coach",
            rewardedAdState = uiState.rewardedAdState,
            adsEnabled = VeeryaRewardedAdManager.ADS_ENABLED,
            onWatchVideo = {
                if (VeeryaRewardedAdManager.ADS_ENABLED && hostActivity != null) {
                    viewModel.watchRewardedAdForBonusUses(hostActivity)
                }
            },
            onUpgradePro = {
                viewModel.openPaywall(uiState.smartLimitSourceLabel)
            },
            onDismiss = viewModel::dismissSmartLimitSheet
        )
    }

    val forceUpdate = uiState.appUpdateInfo?.takeIf { it.isForceUpdateRequired }
    if (forceUpdate != null) {
        ForceUpdateBlockingDialog(
            updateInfo = forceUpdate,
            onDownload = { viewModel.openAppUpdateDownload(context) }
        )
    }

    if (showExploreSheet) {
        ExploreHubSheet(
            stepLog = uiState.stepLog,
            goals = uiState.goals,
            workoutsCount = uiState.workouts.size,
            habitsCount = uiState.habits.size,
            weightUnit = uiState.customization.weightUnit,
            onNavigate = navigateFromHome,
            onDismiss = { showExploreSheet = false }
        )
    }

    if (showAacharyaSheet) {
        AacharyaComingSoonSheet(
            isJoined = uiState.aacharyaWaitlist,
            isJoining = uiState.isJoiningAacharyaWaitlist,
            onJoinWaitlist = viewModel::joinAacharyaWaitlist,
            onDismiss = { showAacharyaSheet = false }
        )
    }

    val workoutSummary = uiState.activeWorkoutSessionSummary
    if (workoutSummary != null) {
        PostWorkoutSummaryModal(
            summary = workoutSummary,
            weightUnit = uiState.customization.weightUnit,
            onDismiss = viewModel::dismissWorkoutSessionSummary
        )
    }
}

@Composable
private fun LumaFloatingPillDock(
    activeTab: LumaDockTab?,
    onSelectTab: (LumaDockTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val dockShape = RoundedCornerShape(999.dp)
    val dockGlassBrush = Brush.verticalGradient(
        colors = listOf(
            vc.glassTop.copy(alpha = if (vc.isDark) 0.42f else 0.72f),
            vc.tabBarBackground
        )
    )
    val dockRimBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to Color.White.copy(alpha = if (vc.isDark) 0.76f else 0.98f),
            0.24f to vc.dispersionCool.copy(alpha = if (vc.isDark) 0.44f else 0.34f),
            0.52f to vc.border.copy(alpha = 0.25f),
            0.78f to vc.dispersionWarm.copy(alpha = if (vc.isDark) 0.42f else 0.32f),
            1.00f to Color.White.copy(alpha = if (vc.isDark) 0.50f else 0.90f)
        )
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        val dockBoxModifier = if (vc.zenMode) {
            Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clip(dockShape)
                .background(vc.tabBarBackground)
                .border(BorderStroke(1.dp, vc.border), dockShape)
        } else {
            Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .clip(dockShape)
                .background(dockGlassBrush)
                .border(BorderStroke(1.15.dp, dockRimBrush), dockShape)
        }
        Box(modifier = dockBoxModifier) {
            if (!vc.zenMode) {
                GlossyGlassOpticalOverlay(
                    cornerRadius = 36.dp,
                    accentHighlight = false,
                    modifier = Modifier.matchParentSize()
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
            LumaDockTab.entries.forEach { tab ->
                val selected = tab == activeTab
                val activeBg = if (vc.isDark) Color.White else Color(0xFF0A0A0C)
                val activeFg = if (vc.isDark) Color.Black else Color.White
                val bgColor by animateColorAsState(
                    targetValue = if (selected) activeBg else Color.Transparent,
                    label = "dock_pill_bg"
                )
                val tintColor by animateColorAsState(
                    targetValue = if (selected) activeFg else vc.muted,
                    label = "dock_pill_tint"
                )
                val interactionSource = remember { MutableInteractionSource() }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(bgColor)
                        .testTag("bottom_nav_${tab.label.lowercase()}")
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = { onSelectTab(tab) }
                        )
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tintColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = tintColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            }
        }
    }
}

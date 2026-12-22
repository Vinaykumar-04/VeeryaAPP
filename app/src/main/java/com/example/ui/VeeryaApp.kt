package com.example.ui

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DateUtils
import com.example.data.ModuleName
import com.example.data.TrainingIntelligence
import com.example.monetization.VeeryaRewardedAdManager
import com.example.ui.components.AacharyaComingSoonSheet
import androidx.compose.runtime.CompositionLocalProvider
import com.example.ui.components.AmbientBackground
import com.example.ui.components.ExploreHubSheet
import com.example.ui.components.ForceUpdateBlockingDialog
import com.example.ui.components.LocalVeeryaUserName
import com.example.ui.components.PostWorkoutSummaryModal
import com.example.ui.components.SmartLimitRewardSheet
import com.example.ui.components.TargetCelebrationOverlay
import com.example.ui.components.VeeryaDockTab
import com.example.ui.components.VeeryaSlidingMenuBar
import com.example.ui.components.rememberActiveDateKey
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.screens.CharyaScreen
import com.example.ui.screens.FirstLoginWelcomeScreen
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
import com.example.domain.UnifiedHeatmapAggregator
import com.example.ui.share.VeeryaStoryData
import com.example.ui.share.VeeryaStoryShareScreen
import com.example.ui.share.buildVeeryaStoryData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.train.TrainDatabase
import com.example.data.train.TrainRoomRepository
import com.example.ui.components.ProfileImageCropperOverlay
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import com.example.ui.train.ActiveSessionScreen
import com.example.ui.train.ExerciseLibraryScreen
import com.example.ui.train.MuscleAnatomyHeatmapScreen
import com.example.ui.train.SessionBuilderScreen
import com.example.ui.train.SessionCompleteScreen
import com.example.ui.train.SessionSummaryModal
import com.example.ui.train.SplitsCustomizerScreen
import com.example.ui.train.TrainHomeScreen
import com.example.ui.train.WorkoutHistoryScreen
import com.example.viewmodel.TrainDestination
import com.example.viewmodel.TrainViewModel
import com.example.viewmodel.VeeryaViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private val secondaryModules = setOf(
    ModuleName.Steps,
    ModuleName.Grow,
    ModuleName.Insights,
    ModuleName.Settings
)

private fun navigationOrder(key: String): Int = when (key) {
    ModuleName.Home.name -> 0
    ModuleName.Charya.name -> 1
    ModuleName.Train.name -> 2
    ModuleName.Nutrition.name -> 3
    ModuleName.Wellness.name -> 4
    "PROFILE_HUB" -> 5
    else -> 6
}

@OptIn(ExperimentalLayoutApi::class)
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
    val isImeOpenForCelebrations = WindowInsets.isImeVisible
    var showProfileHub by remember { mutableStateOf(false) }
    var showExploreSheet by remember { mutableStateOf(false) }
    var showAacharyaSheet by remember { mutableStateOf(false) }
    var lastOriginLabel by remember { mutableStateOf("Profile") }
    var hideBottomDock by remember { mutableStateOf(false) }
    var activeStoryShareData by remember { mutableStateOf<VeeryaStoryData?>(null) }
    var showTrainShareStudio by remember { mutableStateOf(false) }
    var showFocusPickerOverlay by remember { mutableStateOf(false) }
    var showCardioLoggerOverlay by remember { mutableStateOf(false) }
    var showStoryRecapOverlay by remember { mutableStateOf(false) }
    var pendingCropPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var lastHomeBackPressMs by remember { mutableStateOf(0L) }

    val coreRepository = remember(context) {
        com.example.data.core.VeeryaCoreRepository(
            com.example.data.core.VeeryaCoreDatabase.getInstance(context).coreDao()
        )
    }
    LaunchedEffect(coreRepository) {
        coreRepository.ensureSeededFromAssets(context)
    }
    val localFoods by coreRepository.allFoods.collectAsStateWithLifecycle(initialValue = emptyList())
    val allCoreExercises by coreRepository.allExercises.collectAsStateWithLifecycle(initialValue = emptyList())
    val recentCardioSessions by coreRepository.allCardioSessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val customWorkoutPlans by coreRepository.customPlans.collectAsStateWithLifecycle(initialValue = emptyList())
    var savedRecipes by remember(context) { mutableStateOf(com.example.data.CustomRecipeStore.load(context)) }
    val coachmarkRegistry = com.example.ui.components.rememberCoachmarkTargetRegistry()

    val trainViewModel: TrainViewModel = viewModel(
        factory = remember(context) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val repo = TrainRoomRepository(TrainDatabase.getInstance(context).trainDao())
                    return TrainViewModel(roomRepository = repo) as T
                }
            }
        }
    )
    val trainUiState by trainViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(
        uiState.workouts,
        uiState.customSplits,
        uiState.customization.weightUnit,
        uiState.customization.bodyWeightKg
    ) {
        trainViewModel.bindExternalContext(
            workouts = uiState.workouts,
            customSplits = uiState.customSplits,
            weightUnit = uiState.customization.weightUnit,
            bodyWeightKg = uiState.customization.bodyWeightKg
        )
    }

    val unifiedDisciplineDays = remember(
        uiState.workouts,
        uiState.foodLogs,
        uiState.nutritionGoal,
        uiState.habits,
        uiState.trainingProfile,
        activeDateKey
    ) {
        UnifiedHeatmapAggregator.buildFourMonthGrid(
            workouts = uiState.workouts,
            foodLogs = uiState.foodLogs,
            nutritionGoal = uiState.nutritionGoal,
            habits = uiState.habits,
            trainingProfile = uiState.trainingProfile
        )
    }

    val activeDisciplineStreak = remember(unifiedDisciplineDays) {
        UnifiedHeatmapAggregator.activeDisciplineStreak(unifiedDisciplineDays)
    }

    val todayFoodLogsForShare = remember(uiState.foodLogs, activeDateKey) {
        uiState.foodLogs.filter { it.date == activeDateKey }
    }
    val todayFoodCalories = remember(todayFoodLogsForShare) {
        todayFoodLogsForShare.sumOf { it.calories }.coerceAtLeast(0)
    }
    val todayProteinGrams = remember(todayFoodLogsForShare) {
        todayFoodLogsForShare.sumOf { it.protein }.coerceAtLeast(0)
    }
    val proteinTargetGrams = (uiState.nutritionGoal?.targetProtein ?: 150).coerceAtLeast(40)
    val calorieTargetToday = (uiState.nutritionGoal?.targetCalories ?: 2200).coerceAtLeast(1200)
    val todayWorkoutsForShare = remember(uiState.workouts, activeDateKey) {
        uiState.workouts.filter { it.date == activeDateKey }
    }

    val todayDailyRingsSnapshot = remember(
        uiState.habits,
        todayWorkoutsForShare,
        todayFoodCalories,
        calorieTargetToday,
        uiState.stepLog,
        activeDateKey
    ) {
        val totalHabits = uiState.habits.size
        val doneHabits = uiState.habits.count { activeDateKey in it.completions }
        val charyaProg = if (totalHabits > 0) (doneHabits.toFloat() / totalHabits.toFloat()).coerceIn(0f, 1f) else 0f
        val trainProg = if (todayWorkoutsForShare.isNotEmpty()) 1f else 0f
        val fuelProg = (todayFoodCalories.toFloat() / calorieTargetToday.toFloat()).coerceIn(0f, 1f)
        val stepGoalSafe = uiState.stepLog.target.coerceAtLeast(1000)
        val stepsProg = (uiState.stepLog.steps.toFloat() / stepGoalSafe.toFloat()).coerceIn(0f, 1f)
        com.example.ui.train.ShareDailyRingsSnapshot(
            charyaProgress = charyaProg,
            trainProgress = trainProg,
            fuelProgress = fuelProg,
            stepsProgress = stepsProg,
            charyaLabel = "$doneHabits/$totalHabits",
            trainLabel = if (todayWorkoutsForShare.isNotEmpty()) "Done" else "0/1",
            fuelLabel = "$todayFoodCalories kcal",
            stepsLabel = "${uiState.stepLog.steps}"
        )
    }

    val openStoryShare: (String, Int?, Int?) -> Unit = { milestoneLabel, overrideMins, overrideBurn ->
        activeStoryShareData = buildVeeryaStoryData(
            milestoneLabel = milestoneLabel,
            workouts = uiState.workouts,
            foodLogs = uiState.foodLogs,
            nutritionGoal = uiState.nutritionGoal,
            habits = uiState.habits,
            bodyWeightKg = uiState.customization.bodyWeightKg,
            overrideSessionMinutes = overrideMins,
            overrideCaloriesBurned = overrideBurn,
            unifiedDisciplineDays = unifiedDisciplineDays
        )
    }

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

    if (uiState.showFirstLoginWelcome) {
        Box(modifier = Modifier.fillMaxSize()) {
            FirstLoginWelcomeScreen(
                initialDisplayName = uiState.userProfile?.displayName.orEmpty(),
                initialGender = uiState.customization.gender,
                initialAgeYears = uiState.customization.ageYears,
                initialHeightCm = uiState.customization.heightCm,
                initialWeightKg = uiState.customization.bodyWeightKg,
                initialWeightUnit = uiState.customization.weightUnit,
                initialPrimaryGoal = uiState.userProfile?.primaryGoal.orEmpty(),
                initialStepTarget = uiState.stepLog.target,
                initialWaterTargetLiters = uiState.customization.dailyWaterTargetLiters,
                profilePhotoPath = uiState.customization.profilePhotoPath,
                initialTargetWeightKg = uiState.customization.targetWeightKg,
                onSelectProfilePhoto = { uri -> pendingCropPhotoUri = uri },
                onClearProfilePhoto = viewModel::removeProfilePhoto,
                onComplete = { displayName, gender, ageYears, heightCm, weightKg, weightUnit, primaryGoal, dailyStepTarget, dailyWaterTargetLiters, targetWeightKg ->
                    viewModel.completeFirstLoginWelcome(
                        displayName = displayName,
                        gender = gender,
                        ageYears = ageYears,
                        heightCm = heightCm,
                        weightKg = weightKg,
                        weightUnit = weightUnit,
                        primaryGoal = primaryGoal,
                        dailyStepTarget = dailyStepTarget,
                        dailyWaterTargetLiters = dailyWaterTargetLiters,
                        targetWeightKg = targetWeightKg
                    )
                }
            )
            val welcomeCropUri = pendingCropPhotoUri
            if (welcomeCropUri != null) {
                ProfileImageCropperOverlay(
                    sourceUri = welcomeCropUri,
                    onConfirmCrop = { bitmap, scale, panX, panY ->
                        viewModel.setProfilePhotoFromCrop(bitmap, scale, panX, panY)
                        pendingCropPhotoUri = null
                    },
                    onDismiss = { pendingCropPhotoUri = null }
                )
            }
        }
        return
    }

    // Auto-trigger interactive coachmarks once on first entry into Home after onboarding
    LaunchedEffect(uiState.showFirstLoginWelcome) {
        if (!uiState.showFirstLoginWelcome && !com.example.firebase.GuestSessionStore.hasSeenTutorial(context)) {
            viewModel.openTutorial()
        }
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

    val dockTabs = remember { VeeryaDockTab.entries }
    val initialPagerIndex = remember {
        dockTabs.indexOfFirst { it.module == uiState.activePage }.coerceAtLeast(0)
    }
    val pagerState = rememberPagerState(
        initialPage = initialPagerIndex,
        pageCount = { dockTabs.size }
    )

    val selectTabIndex: (Int) -> Unit = { index ->
        val safeIdx = index.coerceIn(0, dockTabs.lastIndex)
        showProfileHub = false
        val targetModule = dockTabs[safeIdx].module
        viewModel.navigateTo(targetModule)
        coroutineScope.launch {
            pagerState.animateScrollToPage(
                page = safeIdx,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    val selectTab: (VeeryaDockTab) -> Unit = { tab ->
        val idx = dockTabs.indexOf(tab)
        if (idx >= 0) selectTabIndex(idx)
    }

    // Bidirectional sync: Pager settled page -> ViewModel activePage
    LaunchedEffect(pagerState, showProfileHub) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                if (!showProfileHub && uiState.activePage !in secondaryModules) {
                    val targetModule = dockTabs.getOrNull(settled)?.module ?: return@collect
                    if (uiState.activePage != targetModule) {
                        viewModel.navigateTo(targetModule)
                    }
                }
            }
    }

    // Bidirectional sync: ViewModel programmatic navigation -> Pager
    LaunchedEffect(uiState.activePage, showProfileHub) {
        if (!showProfileHub) {
            val targetIdx = dockTabs.indexOfFirst { it.module == uiState.activePage }
            if (targetIdx >= 0 && pagerState.currentPage != targetIdx && !pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage(
                    page = targetIdx,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    // Hardened root BackHandler: never finishes Activity from non-Home top-level tabs or stray gestures.
    val isTrainSubScreenOpen = trainUiState.destination != TrainDestination.HOME
    val shouldInterceptRootBack = activeStoryShareData == null &&
        !showTrainShareStudio &&
        pendingCropPhotoUri == null &&
        !isTrainSubScreenOpen
    BackHandler(enabled = shouldInterceptRootBack) {
        when {
            !showProfileHub && uiState.activePage in secondaryModules && lastOriginLabel == "Profile" -> {
                showProfileHub = true
            }
            showProfileHub -> {
                showProfileHub = false
                viewModel.navigateTo(ModuleName.Home)
            }
            uiState.activePage != ModuleName.Home -> {
                selectTab(VeeryaDockTab.Home)
            }
            else -> {
                val now = System.currentTimeMillis()
                if (now - lastHomeBackPressMs <= 2000L) {
                    context.findActivity()?.moveTaskToBack(true)
                } else {
                    lastHomeBackPressMs = now
                    viewModel.showStatus("Press back again to minimize Veerya Charya")
                }
            }
        }
    }

    val secondaryScrollState = rememberScrollState()
    LaunchedEffect(uiState.activePage, showProfileHub) {
        if (uiState.activePage != ModuleName.Train || showProfileHub) {
            hideBottomDock = false
        }
        if (showProfileHub || uiState.activePage in secondaryModules) {
            secondaryScrollState.scrollTo(0)
        }
    }

    val isOverlayScreenActive = showProfileHub || uiState.activePage in secondaryModules
    val shouldShowBottomDock = !hideBottomDock &&
        !isOverlayScreenActive &&
        !isTrainSubScreenOpen &&
        !showTrainShareStudio &&
        pendingCropPhotoUri == null &&
        activeStoryShareData == null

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

    CompositionLocalProvider(
        LocalVeeryaUserName provides uiState.userProfile?.displayName.orEmpty(),
        com.example.ui.components.LocalCoachmarkTargets provides coachmarkRegistry
    ) {
    Box(modifier = Modifier.fillMaxSize()) {
        AmbientBackground()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            // PRIMARY 5-TAB HORIZONTAL PAGER (Bidirectionally synced with VeeryaSlidingMenuBar)
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = shouldShowBottomDock,
                beyondViewportPageCount = 1,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 700.dp)
            ) { pageIndex ->
                when (dockTabs[pageIndex]) {
                    VeeryaDockTab.Home -> {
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
                                onUnlockTapasyaMode = viewModel::unlockTapasyaMode,
                                trainingProfile = uiState.trainingProfile,
                                onToggleHabit = viewModel::toggleHabit,
                                onLogWaterPour = { liters -> viewModel.logWaterPour(liters) },
                                onLogBodyWeight = { weightKg, targetKg -> viewModel.logBodyWeight(weightKg, targetKg) },
                                unifiedDisciplineDays = unifiedDisciplineDays
                            )
                        }
                    }

                    VeeryaDockTab.Charya -> {
                        val charyaScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(charyaScroll)
                                .statusBarsPadding()
                                .imePadding()
                                .padding(horizontal = 16.dp)
                                .padding(top = 12.dp, bottom = 120.dp)
                                .navigationBarsPadding()
                        ) {
                            CharyaScreen(
                                habits = uiState.habits,
                                onAddHabit = { title, cat, sched, win, remEn, remH, remM, days, mins, plan, day1Tasks ->
                                    viewModel.addHabit(
                                        title = title,
                                        category = cat,
                                        schedule = sched,
                                        windowMonths = win,
                                        reminderEnabled = remEn,
                                        reminderHour = remH,
                                        reminderMinute = remM,
                                        targetDays = days,
                                        dailyFocusMinutes = mins,
                                        completionPlan = plan,
                                        day1Tasks = day1Tasks
                                    )
                                },
                                onUpdateHabit = { id, title, cat, sched, win, remEn, remH, remM, days, mins, plan ->
                                    viewModel.updateHabit(
                                        id = id,
                                        title = title,
                                        category = cat,
                                        schedule = sched,
                                        windowMonths = win,
                                        reminderEnabled = remEn,
                                        reminderHour = remH,
                                        reminderMinute = remM,
                                        targetDays = days,
                                        dailyFocusMinutes = mins,
                                        completionPlan = plan
                                    )
                                },
                                onMoveHabit = viewModel::moveHabit,
                                onDeleteHabit = { id ->
                                    val removed = uiState.habits.firstOrNull { it.id == id }
                                    viewModel.deleteHabit(id)
                                    if (removed != null) {
                                        showUndoDeleteSnackbar("Deleted \"${removed.title.take(28)}\"") {
                                            viewModel.restoreHabit(removed)
                                        }
                                    }
                                },
                                onToggleHabit = viewModel::toggleHabit,
                                onToggleHabitDate = viewModel::toggleHabitOnDate,
                                onToggleChecklistItem = viewModel::toggleCharyaChecklistItem,
                                onAddDayTask = viewModel::addCharyaDayTask,
                                onDeleteDayTask = viewModel::deleteCharyaDayTask,
                                onApplyDayTemplate = viewModel::applyCharyaDayTemplate,
                                onCompleteCharyaDay = viewModel::completeCharyaDay,
                                unifiedDisciplineDays = unifiedDisciplineDays,
                                customization = uiState.customization,
                                isPro = uiState.isProEffective
                            )
                        }
                    }

                    VeeryaDockTab.Train -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .statusBarsPadding()
                                .imePadding()
                        ) {
                            TrainHomeScreen(
                                activeProgram = trainUiState.activeProgram,
                                activeSession = trainUiState.activeSession,
                                workouts = uiState.workouts,
                                muscleReadiness = trainUiState.muscleReadiness,
                                todayCaloriesBurned = uiState.todayCaloriesBurned,
                                onStartTodaySession = trainViewModel::startTodaySession,
                                onResumeActiveSession = trainViewModel::resumeActiveSession,
                                onDiscardActiveSession = trainViewModel::discardActiveSession,
                                onOpenSessionBuilder = trainViewModel::openSessionBuilder,
                                onOpenAnatomyHeatmap = { trainViewModel.navigateTo(TrainDestination.ANATOMY_HEATMAP) },
                                onOpenExerciseLibrary = { trainViewModel.navigateTo(TrainDestination.EXERCISE_LIBRARY) },
                                onOpenSplitsCustomizer = { trainViewModel.navigateTo(TrainDestination.SPLITS_CUSTOMIZER) },
                                onOpenWorkoutHistory = { trainViewModel.navigateTo(TrainDestination.WORKOUT_HISTORY) },
                                customization = uiState.customization,
                                isEstimatingAiCalories = trainUiState.isEstimatingTodayAiCalories,
                                todayCaloriesAiEstimated = trainUiState.todayCaloriesAiEstimated,
                                onOpenShareStudio = { showTrainShareStudio = true },
                                onEstimateTodayCaloriesWithAi = {
                                    trainViewModel.estimateTodayCaloriesWithAi(
                                        todayWorkouts = todayWorkoutsForShare,
                                        onUpdateSyncedCalories = viewModel::updateTodayWorkoutCaloriesBurned,
                                        onMessage = viewModel::showStatus
                                    )
                                },
                                onOpenFocusPicker = { showFocusPickerOverlay = true },
                                onOpenCardioLogger = { showCardioLoggerOverlay = true },
                                onOpenStoryRecap = { showStoryRecapOverlay = true }
                            )
                        }
                    }

                    VeeryaDockTab.Fuel -> {
                        val fuelScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(fuelScroll)
                                .statusBarsPadding()
                                .imePadding()
                                .padding(horizontal = 16.dp)
                                .padding(top = 12.dp, bottom = 120.dp)
                                .navigationBarsPadding()
                        ) {
                            NutritionScreen(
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
                                gender = uiState.customization.gender,
                                ageYears = uiState.customization.ageYears,
                                heightCm = uiState.customization.heightCm,
                                onUpdateBodyWeightKg = viewModel::updateBodyWeightKg,
                                onUpdateBodyMetrics = viewModel::updateBodyMetrics,
                                isPro = uiState.isProEffective,
                                remainingSmartUsesToday = uiState.remainingFoodEstimates,
                                dailySmartAllowanceToday = uiState.foodEstimateLimit,
                                onOpenPaywall = viewModel::openPaywall,
                                supplements = uiState.supplementStack,
                                supplementLogs = uiState.supplementLogs,
                                onToggleSupplementTaken = viewModel::toggleSupplementTaken,
                                onAddSupplement = viewModel::addCustomSupplement,
                                onUpdateSupplement = viewModel::updateSupplement,
                                onMoveSupplement = viewModel::moveSupplement,
                                onDeleteSupplement = viewModel::deleteSupplement,
                                onRestoreDefaultSupplements = viewModel::restoreDefaultSupplements,
                                onUpdateSupplementReminder = viewModel::updateSupplementReminder,
                                customization = uiState.customization,
                                localFoods = localFoods,
                                savedRecipes = savedRecipes,
                                onSaveRecipe = { recipe ->
                                    savedRecipes = com.example.data.CustomRecipeStore.upsert(context, recipe)
                                },
                                onDeleteRecipe = { recipeId ->
                                    savedRecipes = com.example.data.CustomRecipeStore.delete(context, recipeId)
                                },
                                onStatusMessage = viewModel::showStatus
                            )
                        }
                    }

                    VeeryaDockTab.Wellness -> {
                        val wellnessScroll = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(wellnessScroll)
                                .statusBarsPadding()
                                .imePadding()
                                .padding(horizontal = 16.dp)
                                .padding(top = 12.dp, bottom = 120.dp)
                                .navigationBarsPadding()
                        ) {
                            WellnessScreen(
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
                        }
                    }
                }
            }

            // SECONDARY & PROFILE OVERLAYS (preserves HorizontalPager state cleanly underneath)
            AnimatedVisibility(
                visible = isOverlayScreenActive,
                enter = slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(200)),
                exit = slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(150)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AmbientBackground()
                    val overlayKey = if (showProfileHub) "PROFILE_HUB" else uiState.activePage.name
                    AnimatedContent(
                        targetState = overlayKey,
                        transitionSpec = {
                            val forward = navigationOrder(targetState) >= navigationOrder(initialState)
                            if (forward) {
                                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 4 } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(tween(180)) { -it / 5 } + fadeOut(tween(140)))
                            } else {
                                (slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 4 } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(140)))
                            }
                        },
                        label = "secondary_overlay_content",
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 700.dp)
                    ) { targetKey ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(secondaryScrollState)
                                .statusBarsPadding()
                                .imePadding()
                                .padding(horizontal = 16.dp)
                                .padding(top = 12.dp, bottom = 28.dp)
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
                                    onUpdateBodyWeightKg = viewModel::updateBodyWeightKg,
                                    onUpdateBodyMetrics = viewModel::updateBodyMetrics,
                                    onUpdateCustomization = viewModel::updateCustomization
                                )
                            } else {
                                val targetModule = ModuleName.entries.firstOrNull { it.name == targetKey }
                                    ?: uiState.activePage
                                when (targetModule) {
                                    ModuleName.Steps -> StepsScreen(
                                        stepLog = uiState.stepLog,
                                        sensorStatus = uiState.stepSensorStatus,
                                        onRefreshStepPermission = viewModel::refreshStepPermission,
                                        onToggleAutoSync = viewModel::setStepAutoSync,
                                        onSaveSteps = viewModel::saveSteps,
                                        backLabel = lastOriginLabel,
                                        onBack = navigateBackFromSubModule,
                                        customization = uiState.customization,
                                        isPro = uiState.isProEffective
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
                                        onBack = navigateBackFromSubModule,
                                        customization = uiState.customization,
                                        isPro = uiState.isProEffective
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
                                        workouts = uiState.workouts,
                                        habits = uiState.habits,
                                        todoTasks = uiState.todoTasks,
                                        todoXp = uiState.todoXp,
                                        todoRemindersEnabled = uiState.todoRemindersEnabled,
                                        userProfile = uiState.userProfile,
                                        userPhoneNumber = uiState.userPhoneNumber,
                                        onThemeChange = viewModel::setTheme,
                                        onUpdateCustomization = viewModel::updateCustomization,
                                        onUpdateProfile = viewModel::updateProfileSettings,
                                        onSelectProfilePhoto = { uri -> pendingCropPhotoUri = uri },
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
                                        onOpenHealthConnect = { selectTab(VeeryaDockTab.Wellness) },
                                        onNavigateToTrain = { selectTab(VeeryaDockTab.Train) },
                                        appUpdateInfo = uiState.appUpdateInfo,
                                        onDownloadUpdate = { viewModel.openAppUpdateDownload(context) },
                                        selectedAppIconBackground = uiState.selectedAppIconBackground,
                                        matchAppIconToTheme = uiState.matchAppIconToTheme,
                                        isRoyalGoldIconUnlocked = uiState.isRoyalGoldIconUnlocked,
                                        tapasyaUnlocked = uiState.tapasyaUnlocked,
                                        onSelectAppIconBackground = viewModel::selectAppIconBackground,
                                        onToggleMatchAppIconToTheme = viewModel::setMatchAppIconToTheme,
                                        onShowMessage = viewModel::showStatus,
                                        backLabel = lastOriginLabel,
                                        onBack = navigateBackFromSubModule
                                    )
                                    else -> Unit
                                }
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
                containerColor = if (vc.isDark) vc.background else vc.surfaceElevated,
                contentColor = vc.foreground,
                actionColor = readableAccentText(vc.accent, vc.isDark),
                modifier = Modifier.border(
                    BorderStroke(1.dp, vc.border),
                    RoundedCornerShape(16.dp)
                )
            )
        }

        AnimatedVisibility(
            visible = shouldShowBottomDock,
            enter = slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(140)),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            VeeryaSlidingMenuBar(
                pagerState = pagerState,
                tabs = dockTabs,
                onTabSelected = selectTabIndex
            )
        }

        val suppressCelebrationOverlay =
            trainUiState.destination == TrainDestination.ACTIVE_SESSION || isImeOpenForCelebrations

        TargetCelebrationOverlay(
            event = uiState.activeCelebration,
            onDismiss = viewModel::dismissCelebration,
            suppressPresentation = suppressCelebrationOverlay,
            queuedCount = uiState.celebrationQueue.size,
            onShareStory = {
                openStoryShare("Daily Charya Complete", null, null)
            }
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

        // FULL-SCREEN TRAIN MODULE SUB-DESTINATIONS (mounted outside HorizontalPager; bottom dock hidden)
        AnimatedVisibility(
            visible = trainUiState.destination != TrainDestination.HOME,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AmbientBackground()
                when (trainUiState.destination) {
                TrainDestination.SESSION_BUILDER -> SessionBuilderScreen(
                    answers = trainUiState.wizardAnswers,
                    stepIndex = trainUiState.wizardStepIndex,
                    draftBlueprint = trainUiState.draftBlueprint,
                    onUpdateAnswers = trainViewModel::updateWizardAnswers,
                    onNextStep = trainViewModel::advanceWizardStep,
                    onPreviousStep = trainViewModel::previousWizardStep,
                    onUpdateBlueprintName = trainViewModel::updateDraftBlueprintName,
                    onUpdateBlueprintExercise = trainViewModel::updateDraftBlueprintExercise,
                    onActivateProgram = {
                        trainViewModel.activateDraftBlueprint(
                            onSyncCustomSplit = viewModel::saveCustomWorkoutSplit
                        )
                    }
                )

                TrainDestination.ANATOMY_HEATMAP -> MuscleAnatomyHeatmapScreen(
                    muscleReadiness = trainUiState.muscleReadiness,
                    onTrainMuscle = trainViewModel::startSessionForMuscle,
                    onBack = trainViewModel::navigateBackToHome
                )

                TrainDestination.EXERCISE_LIBRARY -> ExerciseLibraryScreen(
                    onQuickTrainExercise = trainViewModel::startSingleExerciseQuickSession,
                    onBack = trainViewModel::navigateBackToHome
                )

                TrainDestination.SPLITS_CUSTOMIZER -> SplitsCustomizerScreen(
                    activeProgram = trainUiState.activeProgram,
                    customSplits = uiState.customSplits,
                    onActivateSplitPreset = { preset ->
                        trainViewModel.activateQuickSplitPreset(
                            split = preset,
                            onSyncCustomSplit = viewModel::saveCustomWorkoutSplit
                        )
                    },
                    onStartCustomSplit = trainViewModel::startSessionFromCustomSplit,
                    onDeleteCustomSplit = viewModel::deleteCustomWorkoutSplit,
                    onOpenSessionBuilder = trainViewModel::openSessionBuilder,
                    onBack = trainViewModel::navigateBackToHome
                )

                TrainDestination.WORKOUT_HISTORY -> WorkoutHistoryScreen(
                    workouts = uiState.workouts,
                    weightUnit = uiState.customization.weightUnit,
                    streakDays = com.example.domain.UnifiedHeatmapAggregator.activeDisciplineStreak(unifiedDisciplineDays),
                    onStatusMessage = { msg -> viewModel.showStatus(msg) },
                    onBack = trainViewModel::navigateBackToHome
                )

                TrainDestination.ACTIVE_SESSION -> {
                    val liveDraft = trainUiState.activeSession
                    if (liveDraft != null) {
                        ActiveSessionScreen(
                            draft = liveDraft,
                            activeExerciseIndex = trainUiState.activeExerciseIndex,
                            selectedSetIndex = trainUiState.selectedSetIndex,
                            weightUnit = uiState.customization.weightUnit,
                            workoutHistory = uiState.workouts,
                            feedbackMessage = trainUiState.feedbackMessage,
                            onClearFeedback = trainViewModel::clearFeedbackMessage,
                            onSelectExerciseIndex = trainViewModel::selectExerciseIndex,
                            onSelectSetIndex = trainViewModel::selectSetIndex,
                            onUpdateSetValues = trainViewModel::updateSetValues,
                            onToggleSetOneWarmUp = trainViewModel::toggleSetOneWarmUp,
                            onCompleteSet = trainViewModel::completeSet,
                            onUncompleteSet = trainViewModel::uncompleteSet,
                            onAddSet = trainViewModel::addSet,
                            onRemoveLastSet = trainViewModel::removeLastSet,
                            onSwapVariation = trainViewModel::swapActiveExerciseVariation,
                            onAdvanceNextExercise = trainViewModel::advanceToNextExercise,
                            onAdjustRestSeconds = trainViewModel::adjustRestSeconds,
                            onSkipRest = trainViewModel::skipRest,
                            onFinishSession = {
                                trainViewModel.finishActiveSession(
                                    onSyncToApp = viewModel::syncCompletedTrainSession,
                                    onUpdateSyncedCalories = viewModel::updateTodayWorkoutCaloriesBurned
                                )
                            },
                            onMinimizeSession = trainViewModel::minimizeActiveSession,
                            onDiscardSession = trainViewModel::discardActiveSession
                        )
                    }
                }

                TrainDestination.SESSION_COMPLETE -> {
                    val report = trainUiState.completedReport
                    if (report != null) {
                        SessionCompleteScreen(
                            report = report,
                            weightUnit = uiState.customization.weightUnit,
                            streakDays = activeDisciplineStreak,
                            todaySteps = uiState.stepLog.steps,
                            stepGoal = uiState.stepLog.target,
                            proteinGrams = todayProteinGrams,
                            proteinTargetGrams = proteinTargetGrams,
                            foodCaloriesToday = todayFoodCalories,
                            dailyRings = todayDailyRingsSnapshot,
                            disciplineDays = unifiedDisciplineDays,
                            muscleReadiness = trainUiState.muscleReadiness,
                            onRetryAiCalories = {
                                trainViewModel.requestAiCaloriesForCompletedReport(
                                    onUpdateSyncedCalories = viewModel::updateTodayWorkoutCaloriesBurned
                                )
                            },
                            onManualCaloriesOverride = { manualKcal ->
                                trainViewModel.overrideCompletedCaloriesManually(
                                    manualKcal = manualKcal,
                                    onUpdateSyncedCalories = viewModel::updateTodayWorkoutCaloriesBurned
                                )
                            },
                            onStatusMessage = { msg -> viewModel.showStatus(msg) },
                            initialSleepHours = uiState.wellnessLogs.firstOrNull { it.date == activeDateKey }?.sleepHours?.takeIf { it > 0.0 },
                            onSaveCheckIn = { sleepHrs, energyLabel ->
                                val existingToday = uiState.wellnessLogs.firstOrNull { it.date == activeDateKey }
                                val waterLiters = existingToday?.effectiveWaterLiters ?: 0.0
                                val waterTarget = existingToday?.effectiveWaterTargetLiters ?: uiState.customization.dailyWaterTargetLiters
                                val prevNotes = existingToday?.notes.orEmpty().trim()
                                val mergedNotes = if (prevNotes.contains("Energy:", ignoreCase = true)) {
                                    prevNotes
                                } else {
                                    listOfNotNull(
                                        prevNotes.takeIf { it.isNotBlank() },
                                        "Energy: $energyLabel"
                                    ).joinToString(" · ")
                                }
                                viewModel.saveWellnessLog(
                                    sleepHours = sleepHrs,
                                    waterLiters = waterLiters,
                                    waterTargetLiters = waterTarget,
                                    mood = energyLabel,
                                    notes = mergedNotes
                                )
                            },
                            onSaveAsRoutine = { split ->
                                viewModel.saveCustomWorkoutSplit(split)
                            },
                            onShareStory = {
                                trainViewModel.dismissSessionComplete()
                                showTrainShareStudio = true
                            },
                            onDone = trainViewModel::dismissSessionComplete
                        )
                    }
                }

                TrainDestination.HOME -> Unit
                }
            }
        }

        // INTERACTIVE CIRCULAR PROFILE PHOTO CROPPER OVERLAY
        val cropUri = pendingCropPhotoUri
        AnimatedVisibility(
            visible = cropUri != null,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            if (cropUri != null) {
                ProfileImageCropperOverlay(
                    sourceUri = cropUri,
                    onConfirmCrop = { bitmap, scale, panX, panY ->
                        viewModel.setProfilePhotoFromCrop(bitmap, scale, panX, panY)
                        pendingCropPhotoUri = null
                    },
                    onDismiss = { pendingCropPhotoUri = null }
                )
            }
        }

        // TRAIN FOCUS PICKER ("STEP 1 OF 2 — CHOOSE YOUR FOCUS")
        AnimatedVisibility(
            visible = showFocusPickerOverlay,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            val readinessFloatMap = remember(trainUiState.muscleReadiness) {
                trainUiState.muscleReadiness.mapValues { (_, snap) -> snap.freshnessPercent / 100f }
            }
            com.example.ui.train.TrainFocusPickerScreen(
                muscleReadiness = readinessFloatMap,
                rolloverLabel = if (todayWorkoutsForShare.isEmpty() && trainUiState.activeProgram != null) {
                    trainUiState.activeProgram!!.name
                } else null,
                customPlans = customWorkoutPlans,
                allExercises = allCoreExercises,
                onContinueWithFocus = { _, muscle ->
                    showFocusPickerOverlay = false
                    trainViewModel.startSessionForMuscle(muscle)
                },
                onStartWarmUp = {
                    showFocusPickerOverlay = false
                    trainViewModel.startTodaySession()
                },
                onStartCardio = {
                    showFocusPickerOverlay = false
                    showCardioLoggerOverlay = true
                },
                onSaveCustomPlan = { plan ->
                    coroutineScope.launch {
                        coreRepository.upsertCustomPlan(plan)
                        viewModel.showStatus("Saved custom plan \"${plan.name}\"")
                    }
                },
                onStartCustomPlan = { planName, splitType, specs ->
                    showFocusPickerOverlay = false
                    trainViewModel.startSessionFromCustomPlan(planName, splitType, specs)
                },
                onDeleteCustomPlan = { planId ->
                    coroutineScope.launch {
                        coreRepository.deleteCustomPlan(planId)
                        viewModel.showStatus("Deleted custom plan.")
                    }
                },
                onClose = { showFocusPickerOverlay = false }
            )
        }

        // ACSM + MET CARDIO SESSION LOGGER
        AnimatedVisibility(
            visible = showCardioLoggerOverlay,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            com.example.ui.train.CardioSessionScreen(
                bodyWeightKg = uiState.customization.bodyWeightKg,
                recentSessions = recentCardioSessions,
                onSaveSession = { session ->
                    coroutineScope.launch {
                        coreRepository.upsertCardioSession(session)
                        com.example.analytics.VeeryaAnalytics.logCardioLogged(
                            modality = session.modality,
                            durationMin = session.durationMinutes,
                            calories = session.caloriesBurned
                        )
                        val updatedBurn = (uiState.todayCaloriesBurned + session.caloriesBurned).coerceAtLeast(0)
                        viewModel.updateTodayWorkoutCaloriesBurned(updatedBurn)
                        showCardioLoggerOverlay = false
                        viewModel.showStatus("Cardio logged · ${session.caloriesBurned} kcal")
                    }
                },
                onClose = { showCardioLoggerOverlay = false }
            )
        }

        // INTERACTIVE STORY RECAP -> HANDS OFF TO 9:16 SHARE CANVAS
        AnimatedVisibility(
            visible = showStoryRecapOverlay,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            val todayReadinessScore = remember(uiState.wellnessLogs, todayProteinGrams, proteinTargetGrams, todayFoodCalories, calorieTargetToday) {
                com.example.domain.RecoveryCalculator.calculateDailyReadiness(
                    com.example.domain.DailyReadinessInput(
                        sleepHours = uiState.wellnessLogs.firstOrNull { it.date == activeDateKey }?.sleepHours?.takeIf { it > 0.0 },
                        sleepTargetHours = uiState.customization.sleepTargetHours,
                        proteinRatio = todayProteinGrams.toDouble() / proteinTargetGrams.toDouble(),
                        calorieRatio = todayFoodCalories.toDouble() / calorieTargetToday.toDouble()
                    )
                ).score
            }
            val totalMinsToday = remember(recentCardioSessions, todayWorkoutsForShare, activeDateKey) {
                recentCardioSessions.filter { it.dateKey == activeDateKey }.sumOf { it.durationMinutes } +
                    (todayWorkoutsForShare.size * 40)
            }
            com.example.ui.share.StoryRecapOverlay(
                stats = com.example.ui.share.StoryRecapStats(
                    streakDays = activeDisciplineStreak,
                    caloriesBurned = uiState.todayCaloriesBurned,
                    workoutMinutes = totalMinsToday,
                    proteinGrams = todayProteinGrams,
                    proteinTargetGrams = proteinTargetGrams,
                    foodCalories = todayFoodCalories,
                    calorieTarget = calorieTargetToday,
                    steps = uiState.stepLog.steps,
                    sessionsToday = todayWorkoutsForShare.size + recentCardioSessions.count { it.dateKey == activeDateKey },
                    readinessScore = todayReadinessScore
                ),
                onOpenShareCanvas = {
                    showStoryRecapOverlay = false
                    showTrainShareStudio = true
                    com.example.analytics.VeeryaAnalytics.logStoryRecapShared("9x16_canvas")
                },
                onDismiss = { showStoryRecapOverlay = false }
            )
        }

        // TRAIN CUSTOMIZABLE 9:16 SHARE TO STORY STUDIO
        AnimatedVisibility(
            visible = showTrainShareStudio,
            enter = slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(150)),
            modifier = Modifier.fillMaxSize()
        ) {
            val todayShareData = remember(
                activeDateKey,
                todayWorkoutsForShare,
                uiState.customization.weightUnit,
                activeDisciplineStreak,
                uiState.todayCaloriesBurned,
                uiState.stepLog.steps,
                uiState.stepLog.target,
                todayProteinGrams,
                proteinTargetGrams,
                todayFoodCalories,
                todayDailyRingsSnapshot,
                unifiedDisciplineDays,
                trainUiState.muscleReadiness,
                trainUiState.todayCaloriesAiEstimated
            ) {
                com.example.ui.train.TrainShareCardData.fromWorkoutDay(
                    dateKey = activeDateKey,
                    logs = todayWorkoutsForShare,
                    weightUnit = uiState.customization.weightUnit,
                    streakDays = activeDisciplineStreak,
                    overrideCaloriesBurned = uiState.todayCaloriesBurned,
                    todaySteps = uiState.stepLog.steps,
                    stepGoal = uiState.stepLog.target,
                    proteinGrams = todayProteinGrams,
                    proteinTargetGrams = proteinTargetGrams,
                    foodCaloriesToday = todayFoodCalories,
                    dailyRings = todayDailyRingsSnapshot,
                    disciplineDays = unifiedDisciplineDays,
                    muscleReadiness = trainUiState.muscleReadiness,
                    isAiCalorieEstimate = trainUiState.todayCaloriesAiEstimated
                )
            }
            com.example.ui.train.TrainShareCardOverlay(
                data = todayShareData,
                onDismiss = { showTrainShareStudio = false },
                onStatusMessage = viewModel::showStatus,
                isEstimatingAiCalories = trainUiState.isEstimatingTodayAiCalories,
                onRequestAiCalories = if (todayWorkoutsForShare.isNotEmpty()) {
                    {
                        trainViewModel.estimateTodayCaloriesWithAi(
                            todayWorkouts = todayWorkoutsForShare,
                            onUpdateSyncedCalories = viewModel::updateTodayWorkoutCaloriesBurned,
                            onMessage = viewModel::showStatus
                        )
                    }
                } else null,
                onManualCaloriesOverride = { manualKcal ->
                    viewModel.updateTodayWorkoutCaloriesBurned(manualKcal)
                }
            )
        }

        // COMPLETION-TRIGGERED STRAVA-STYLE 9:16 STORY SHARE STUDIO
        val storyData = activeStoryShareData
        AnimatedVisibility(
            visible = storyData != null,
            enter = slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 6 } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 6 } + fadeOut(tween(160)),
            modifier = Modifier.fillMaxSize()
        ) {
            if (storyData != null) {
                VeeryaStoryShareScreen(
                    data = storyData,
                    onDismiss = { activeStoryShareData = null },
                    onStatusMessage = viewModel::showStatus
                )
            }
        }

        // LIVE SPOTLIGHT INTERACTIVE COACHMARK OVERLAY (above real Home UI)
        AnimatedVisibility(
            visible = uiState.showTutorialOverlay,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            val tutorialReadiness = remember(uiState.wellnessLogs, todayProteinGrams, proteinTargetGrams, todayFoodCalories, calorieTargetToday) {
                com.example.domain.RecoveryCalculator.calculateDailyReadiness(
                    com.example.domain.DailyReadinessInput(
                        sleepHours = uiState.wellnessLogs.firstOrNull { it.date == activeDateKey }?.sleepHours?.takeIf { it > 0.0 },
                        sleepTargetHours = uiState.customization.sleepTargetHours,
                        proteinRatio = todayProteinGrams.toDouble() / proteinTargetGrams.toDouble(),
                        calorieRatio = todayFoodCalories.toDouble() / calorieTargetToday.toDouble()
                    )
                ).score
            }
            com.example.ui.components.InteractiveCoachmarkOverlay(
                quoteTone = uiState.customization.quoteTone,
                readinessScore = tutorialReadiness,
                onTryStep = { step ->
                    com.example.firebase.GuestSessionStore.setHasSeenTutorial(context, true)
                    viewModel.completeTutorial()
                    showProfileHub = false
                    when (step) {
                        com.example.ui.components.CoachmarkStep.TRAIN -> {
                            viewModel.navigateTo(ModuleName.Train)
                            showFocusPickerOverlay = true
                        }
                        com.example.ui.components.CoachmarkStep.FUEL -> {
                            viewModel.navigateTo(ModuleName.Nutrition)
                        }
                        com.example.ui.components.CoachmarkStep.CHARYA -> {
                            viewModel.navigateTo(ModuleName.Charya)
                        }
                        com.example.ui.components.CoachmarkStep.SHARE -> {
                            showTrainShareStudio = true
                        }
                    }
                },
                onFinish = {
                    com.example.firebase.GuestSessionStore.setHasSeenTutorial(context, true)
                    viewModel.completeTutorial()
                }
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
            onDismiss = viewModel::dismissWorkoutSessionSummary,
            onShareStory = {
                openStoryShare(
                    "Workout Complete",
                    workoutSummary.totalDurationMinutes,
                    workoutSummary.totalCaloriesBurned
                )
            }
        )
    }

    val sessionSummary = uiState.completedSessionSummary
    if (sessionSummary != null) {
        SessionSummaryModal(
            summary = sessionSummary,
            weightUnit = uiState.customization.weightUnit,
            onDismiss = viewModel::dismissCompletedSessionSummary,
            onShareStory = {
                viewModel.dismissCompletedSessionSummary()
                openStoryShare(
                    "Workout Complete",
                    sessionSummary.durationMinutes,
                    sessionSummary.caloriesBurned
                )
            }
        )
    }
    }
}

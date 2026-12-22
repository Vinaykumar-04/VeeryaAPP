package com.example.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.ai.AiFoodEstimate
import com.example.ai.GeneratedExercise
import com.example.ai.GeneratedWorkoutPlan
import com.example.ai.LocalNutritionEstimator
import com.example.ai.VeeryaAiService
import com.example.data.ActiveSessionDraft
import com.example.data.ActiveSessionExerciseDraft
import com.example.data.ActiveSetLogDraft
import com.example.data.AppCustomization
import com.example.data.AppIconBackground
import com.example.data.AppIconManager
import com.example.data.BodyWeightEntry
import com.example.data.CharyaChecklistItem
import com.example.data.CharyaDayPlan
import com.example.data.CuratedExercise
import com.example.data.CustomExerciseItem
import com.example.data.CustomWorkoutSplit
import com.example.data.DateUtils
import com.example.data.DefaultSupplements
import com.example.data.EasterEggDeviceGuard
import com.example.data.EasterEggManager
import com.example.data.EasterEggSeal
import com.example.data.FoodLog
import com.example.data.Habit
import com.example.data.HabitSchedule
import com.example.data.TrainCatalog36
import com.example.data.LearningGoal
import com.example.data.ModuleName
import com.example.data.NutritionGoal
import com.example.data.PersistedWorkspace
import com.example.data.ProEntitlementState
import com.example.data.ProfilePhotoStorage
import com.example.data.SplitDayPlan
import com.example.data.SplitExerciseItem
import com.example.data.StepLog
import com.example.data.SupplementItem
import com.example.data.SupplementLog
import com.example.data.TodoTask
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.TrainingProfile
import com.example.data.VeeryaRepository
import com.example.data.WarriorRewardRank
import com.example.data.WellnessLog
import com.example.data.WorkoutActivityCategory
import com.example.data.WorkoutConstraints
import com.example.data.WorkoutLog
import com.example.data.WorkoutSessionSummaryData
import kotlin.math.roundToInt
import com.example.firebase.LoginUserMode
import com.example.firebase.PendingAccountSetup
import com.example.firebase.PendingOnboardingStore
import com.example.firebase.ProfileConstraints
import com.example.firebase.TrialActivationOutcome
import com.example.firebase.UserCloudRepository
import com.example.firebase.UserProfile
import com.example.firebase.authStateFlow
import com.example.monetization.BillingCatalogState
import com.example.monetization.DirectRazorpayLaunchResult
import com.example.monetization.PurchaseLaunchResult
import com.example.monetization.RewardedAdUiState
import com.example.monetization.VeeryaBillingManager
import com.example.monetization.VeeryaDirectCheckoutManager
import com.example.monetization.VeeryaProPlanId
import com.example.monetization.VeeryaRewardedAdManager
import com.example.domain.MetCalorieCalculator
import com.example.domain.ProgressionEngine
import com.example.notifications.RestTimerNotifier
import com.example.notifications.RhythmCategory
import com.example.notifications.VeeryaNotificationManager
import com.example.sensor.DeviceStepTracker
import com.example.sensor.StepSensorStatus
import com.example.ui.components.CelebrationBadge
import com.example.ui.components.TargetCelebrationEvent
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.widget.VeeryaWidgetStore
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

private const val TAG = "VeeryaViewModel"

sealed interface AiWorkoutState {
    data object Idle : AiWorkoutState
    data object Loading : AiWorkoutState
    data class Success(val plan: GeneratedWorkoutPlan) : AiWorkoutState
    data class Error(val message: String) : AiWorkoutState
}

sealed interface AiFoodState {
    data object Idle : AiFoodState
    data object Loading : AiFoodState
    data class Success(val estimate: AiFoodEstimate) : AiFoodState
    data class Error(val message: String) : AiFoodState
}

data class ActiveGuidedWorkoutState(
    val dayTitle: String,
    val dayNumber: Int,
    val discipline: String,
    val exercises: List<SplitExerciseItem>,
    val currentExerciseIndex: Int = 0,
    val currentSetIndex: Int = 0,
    val completedSetsByExercise: Map<Int, Set<Int>> = emptyMap(),
    val loggedExerciseIndices: Set<Int> = emptySet(),
    val startedAtEpochMs: Long = System.currentTimeMillis(),
    val restEndEpochMs: Long = 0L,
    val restTotalSeconds: Int = 60,
    val pendingNextExerciseIndex: Int = 0,
    val pendingNextSetIndex: Int = 0,
    val isSplitDaySession: Boolean = true,
    val isMinimized: Boolean = false
) {
    val currentExercise: SplitExerciseItem?
        get() = exercises.getOrNull(currentExerciseIndex)

    val totalSetsPlanned: Int
        get() = exercises.sumOf {
            it.sets.coerceIn(WorkoutConstraints.MIN_SETS_PER_EXERCISE, WorkoutConstraints.MAX_SETS_PER_EXERCISE)
        }.coerceAtLeast(1)

    val totalSetsCompleted: Int
        get() = completedSetsByExercise.values.sumOf { it.size }

    fun remainingRestSeconds(nowMs: Long = System.currentTimeMillis()): Int {
        if (restEndEpochMs <= 0L) return 0
        val diff = restEndEpochMs - nowMs
        if (diff <= 0L) return 0
        return kotlin.math.ceil(diff / 1000.0).toInt().coerceAtLeast(1)
    }

    fun isResting(nowMs: Long = System.currentTimeMillis()): Boolean = restEndEpochMs > nowMs
}

data class SessionSummaryExerciseRow(
    val exerciseName: String,
    val completedSets: Int,
    val topWeightKg: Double,
    val topReps: Int,
    val volumeKg: Double,
    val hitPr: Boolean
)

data class SessionSummaryPayload(
    val sessionTitle: String,
    val durationMinutes: Int,
    val totalSets: Int,
    val totalVolumeKg: Double,
    val caloriesBurned: Int,
    val prCount: Int,
    val exerciseRows: List<SessionSummaryExerciseRow>,
    val trainDone: Boolean,
    val fuelDone: Boolean,
    val charyaDone: Boolean
)

data class VeeryaUiState(
    val activePage: ModuleName = ModuleName.Home,
    val theme: String = "dark",
    val customization: AppCustomization = AppCustomization(),
    val selectedAppIconBackground: AppIconBackground = AppIconBackground.OBSIDIAN,
    val matchAppIconToTheme: Boolean = false,
    val completedTasks: List<String> = emptyList(),
    val todoTasks: List<TodoTask> = emptyList(),
    val todoXp: Int = 0,
    val tapasyaUnlocked: Boolean = false,
    val discoveredEasterEggs: Set<Int> = emptySet(),
    val easterEggClaimed: Boolean = false,
    val showAllSealsCelebrationModal: Boolean = false,
    val lastChecklistClearBonusDate: String = "",
    val todoRemindersEnabled: Boolean = true,
    val habits: List<Habit> = emptyList(),
    val workouts: List<WorkoutLog> = emptyList(),
    val wellnessLogs: List<WellnessLog> = emptyList(),
    val goals: List<LearningGoal> = emptyList(),
    val stepLog: StepLog = StepLog(date = DateUtils.localDateKey(), steps = 0, target = 10000),
    val stepSensorStatus: StepSensorStatus = StepSensorStatus(),
    val foodLogs: List<FoodLog> = emptyList(),
    val nutritionGoal: NutritionGoal? = null,
    val trainingProfile: TrainingProfile = TrainingProfile(),
    val customExercises: List<CustomExerciseItem> = emptyList(),
    val supplementStack: List<SupplementItem> = DefaultSupplements.defaults(),
    val supplementStackCustomized: Boolean = false,
    val supplementLogs: List<SupplementLog> = emptyList(),
    val isGeneratingSplitPlan: Boolean = false,
    val aiWorkoutState: AiWorkoutState = AiWorkoutState.Idle,
    val aiFoodState: AiFoodState = AiFoodState.Idle,
    val userProfile: UserProfile? = null,
    val userPhoneNumber: String? = null,
    val showFirstLoginWelcome: Boolean = false,
    val showTutorialOverlay: Boolean = false,
    val statusBanner: String? = null,
    val isLoaded: Boolean = false,
    val proState: ProEntitlementState = ProEntitlementState(),
    val billingCatalog: BillingCatalogState = BillingCatalogState(),
    val rewardedAdState: RewardedAdUiState = RewardedAdUiState.Idle,
    val paywallVisible: Boolean = false,
    val paywallSourceFeature: String? = null,
    val smartLimitSheetVisible: Boolean = false,
    val smartLimitSourceLabel: String? = null,
    val activeCelebration: TargetCelebrationEvent? = null,
    val celebrationQueue: List<TargetCelebrationEvent> = emptyList(),
    val appUpdateInfo: AppUpdateInfo? = null,
    val updateBannerDismissed: Boolean = false,
    val aacharyaWaitlist: Boolean = false,
    val aacharyaWaitlistAtEpochMs: Long? = null,
    val isJoiningAacharyaWaitlist: Boolean = false,
    val isActivatingTrial: Boolean = false,
    val trialErrorMessage: String? = null,
    val razorpayTrial7dUrl: String = AppUpdateChecker.DEFAULT_RAZORPAY_TRIAL_7D_URL,
    val awaitingTrialPaymentVerification: Boolean = false,
    val isAuthenticated: Boolean = true,
    val isAnonymousUser: Boolean = false,
    val isLocalGuest: Boolean = false,
    val activeWorkoutSessionSummary: WorkoutSessionSummaryData? = null,
    val activeGuidedWorkout: ActiveGuidedWorkoutState? = null,
    val customSplits: List<CustomWorkoutSplit> = emptyList(),
    val activeSessionDraft: ActiveSessionDraft? = null,
    val completedSessionSummary: SessionSummaryPayload? = null
) {
    val isProEffective: Boolean
        get() = proState.isProEffective

    val isRoyalGoldIconUnlocked: Boolean
        get() = AppIconManager.isRoyalGoldUnlocked(isProEffective, todoXp)

    val trialUsed: Boolean
        get() = proState.trialUsed || (userProfile?.trialUsed == true)

    val isTrialActive: Boolean
        get() = proState.isTrialActiveNow() || (userProfile?.isTrialActiveNow() == true)

    val trialDaysRemaining: Int
        get() = maxOf(proState.trialDaysRemaining(), userProfile?.trialDaysRemaining() ?: 0)

    val remainingSmartUsesToday: Int
        get() = proState.remainingSmartUsesFor(DateUtils.localDateKey())

    val dailySmartAllowanceToday: Int
        get() = proState.dailyAllowanceTotalFor(DateUtils.localDateKey())

    val remainingFoodEstimates: Int
        get() = proState.remainingFoodEstimates()

    val foodEstimateLimit: Int
        get() = ProEntitlementState.FREE_FOOD_ESTIMATE_LIMIT

    val todayCaloriesBurned: Int
        get() {
            val today = DateUtils.localDateKey()
            val bw = customization.bodyWeightKg
            return workouts
                .filter { it.date == today }
                .sumOf { TrainingIntelligence.effectiveCaloriesForLog(it, bw) }
        }
}

class VeeryaViewModel(
    private val appContext: Context,
    private val currentUserId: String,
    private val initialDisplayName: String?,
    private val initialEmail: String?,
    private val initialPhoneNumber: String? = null,
    private val pendingSetup: PendingAccountSetup?,
    private val repository: VeeryaRepository,
    private val cloudRepository: UserCloudRepository,
    private val stepTracker: DeviceStepTracker,
    private val aiService: VeeryaAiService = VeeryaAiService(),
    private val initialIsLocalGuest: Boolean = false,
    private val initialStatusNotice: String? = null
) : ViewModel() {

    private var activeUserId: String = currentUserId
    private var observedCloudUid: String? = null
    private var optimisticTrialGuardUntilMs: Long = 0L
    private var vipProEmails: Set<String> = emptySet()
    private val easterEggDeviceGuard by lazy { EasterEggDeviceGuard(appContext) }

    private val _uiState = MutableStateFlow(
        VeeryaUiState(
            stepSensorStatus = stepTracker.status.value,
            userPhoneNumber = initialPhoneNumber,
            statusBanner = initialStatusNotice?.takeIf { it.isNotBlank() },
            isAuthenticated = true,
            isAnonymousUser = FirebaseAuth.getInstance().currentUser?.isAnonymous == true,
            isLocalGuest = initialIsLocalGuest,
            userProfile = UserProfile(
                id = currentUserId,
                uid = currentUserId,
                displayName = ProfileConstraints.sanitizeDisplayName(
                    pendingSetup?.displayName?.takeIf { it.isNotBlank() } ?: initialDisplayName
                ),
                email = initialEmail.orEmpty(),
                isAnonymous = initialIsLocalGuest || FirebaseAuth.getInstance().currentUser?.isAnonymous == true,
                primaryGoal = pendingSetup?.primaryGoal ?: "Discipline",
                dailyStepTarget = (pendingSetup?.dailyStepTarget ?: 10000).toLong()
            )
        )
    )
    val uiState: StateFlow<VeeryaUiState> = _uiState.asStateFlow()

    private val backStack = mutableListOf<ModuleName>()
    private var cloudSyncJob: Job? = null
    private var profileObserverJob: Job? = null
    private var stepsObserverJob: Job? = null
    private var lastSyncedCloudSteps: Int = -1
    private var pendingSmartAction: (() -> Unit)? = null

    private val billingManager = VeeryaBillingManager(
        context = appContext,
        onEntitlementResolved = { active, tierKey, productId ->
            applyVerifiedBillingEntitlement(active, tierKey, productId)
        },
        onStatusMessage = { msg -> showStatus(msg) }
    )
    private val rewardedAdManager = VeeryaRewardedAdManager(appContext)

    init {
        viewModelScope.launch {
            FirebaseAuth.getInstance().authStateFlow().collect { authUser ->
                if (authUser != null) {
                    val uidChanged = activeUserId != authUser.uid
                    activeUserId = authUser.uid
                    _uiState.update { state ->
                        state.copy(
                            isAuthenticated = true,
                            isAnonymousUser = authUser.isAnonymous,
                            isLocalGuest = false
                        )
                    }
                    if (uidChanged || observedCloudUid != authUser.uid || profileObserverJob?.isActive != true) {
                        startCloudObservers(authUser.uid)
                    }
                    reconcileVipFounderEntitlement()
                } else {
                    _uiState.update { state ->
                        state.copy(
                            isAuthenticated = state.isLocalGuest,
                            isAnonymousUser = false
                        )
                    }
                }
            }
        }
        viewModelScope.launch {
            stepTracker.status.collect { sensorStatus ->
                _uiState.update { it.copy(stepSensorStatus = sensorStatus) }
            }
        }
        viewModelScope.launch {
            billingManager.catalogState.collect { catalog ->
                _uiState.update { it.copy(billingCatalog = catalog) }
            }
        }
        viewModelScope.launch {
            rewardedAdManager.adState.collect { adState ->
                _uiState.update { it.copy(rewardedAdState = adState) }
            }
        }

        billingManager.startConnection()
        rewardedAdManager.initializeAndPreload()
        viewModelScope.launch {
            checkForAppUpdate()
        }

        viewModelScope.launch {
            val saved = repository.loadWorkspace()
            val todayKey = DateUtils.localDateKey()
            val widgetSnapshot = VeeryaWidgetStore.readSnapshot(appContext)
            val savedTodaySteps = if (saved.stepLog.date == todayKey) saved.stepLog.steps else 0
            val mergedSteps = if (widgetSnapshot.dateKey == todayKey && widgetSnapshot.steps > savedTodaySteps) {
                widgetSnapshot.steps
            } else {
                savedTodaySteps
            }
            val effectiveTarget = pendingSetup?.dailyStepTarget ?: saved.stepLog.target
            val effectiveStepLog = saved.stepLog.copy(
                date = todayKey,
                steps = mergedSteps.coerceIn(0, ProfileConstraints.MAX_DAILY_STEPS),
                target = effectiveTarget.coerceIn(
                    ProfileConstraints.MIN_STEP_TARGET,
                    ProfileConstraints.MAX_STEP_TARGET
                )
            )
            val initialGoal = saved.nutritionGoal ?: presetNutritionGoalFor(pendingSetup?.primaryGoal)
            val mergedWellnessLogs = if (widgetSnapshot.dateKey == todayKey && widgetSnapshot.waterLiters > 0.0) {
                val existingIdx = saved.wellnessLogs.indexOfFirst { it.date == todayKey }
                val existingWater = if (existingIdx >= 0) saved.wellnessLogs[existingIdx].effectiveWaterLiters else 0.0
                if (widgetSnapshot.waterLiters > existingWater + 0.01) {
                    val base = if (existingIdx >= 0) saved.wellnessLogs[existingIdx] else WellnessLog(
                        date = todayKey,
                        sleepHours = 7.5,
                        waterGlasses = 0,
                        mood = "Good",
                        waterTargetLiters = widgetSnapshot.waterTargetLiters
                    )
                    val mergedLog = base.copy(
                        date = todayKey,
                        waterLiters = widgetSnapshot.waterLiters,
                        waterGlasses = (widgetSnapshot.waterLiters / 0.25).roundToInt().coerceIn(0, 48),
                        waterTargetLiters = base.effectiveWaterTargetLiters
                    )
                    if (existingIdx >= 0) {
                        saved.wellnessLogs.toMutableList().apply { this[existingIdx] = mergedLog }
                    } else {
                        (listOf(mergedLog) + saved.wellnessLogs).take(30)
                    }
                } else {
                    saved.wellnessLogs
                }
            } else {
                saved.wellnessLogs
            }

            val loadedIconBackground = AppIconBackground.fromKey(saved.selectedAppIconBackground)
            val activeSystemIcon = AppIconManager.getActiveAppIconBackground(appContext)
            if (loadedIconBackground != activeSystemIcon) {
                AppIconManager.setAppIconBackground(appContext, loadedIconBackground)
            }

            val pendingLoginMode = PendingOnboardingStore.consumePendingMode(appContext)
            val needsFirstLoginWelcome = when (pendingLoginMode) {
                LoginUserMode.NEW -> true
                LoginUserMode.EXISTING -> false
                null -> !saved.customization.firstLoginWelcomeCompleted &&
                    !saved.customization.hasBodyMetrics &&
                    saved.workouts.isEmpty() &&
                    saved.foodLogs.isEmpty()
            }
            val resolvedCustomization = if (pendingLoginMode == LoginUserMode.EXISTING &&
                !saved.customization.firstLoginWelcomeCompleted
            ) {
                saved.customization.copy(firstLoginWelcomeCompleted = true)
            } else {
                saved.customization
            }

            val mergedDeviceSeals = EasterEggManager.sanitizeDiscoveredSeals(
                saved.discoveredEasterEggs + easterEggDeviceGuard.loadDiscoveredSealsOnDevice() +
                    if (saved.tapasyaUnlocked) listOf(EasterEggSeal.HOME_EMBLEM.id) else emptyList()
            )
            val mergedClaimed = saved.easterEggClaimed || easterEggDeviceGuard.isClaimedOnDevice()
            if (mergedClaimed) {
                easterEggDeviceGuard.markClaimedOnDevice()
            }
            if (mergedDeviceSeals.isNotEmpty()) {
                easterEggDeviceGuard.saveDiscoveredSealsOnDevice(mergedDeviceSeals)
            }

            _uiState.update {
                it.copy(
                    theme = saved.theme,
                    customization = resolvedCustomization,
                    selectedAppIconBackground = loadedIconBackground,
                    matchAppIconToTheme = saved.matchAppIconToTheme,
                    habits = saved.habits,
                    completedTasks = saved.completedTasks,
                    todoTasks = saved.todoTasks,
                    todoXp = saved.todoXp,
                    tapasyaUnlocked = saved.tapasyaUnlocked || EasterEggSeal.HOME_EMBLEM.id in mergedDeviceSeals,
                    discoveredEasterEggs = mergedDeviceSeals,
                    easterEggClaimed = mergedClaimed,
                    lastChecklistClearBonusDate = saved.lastChecklistClearBonusDate,
                    todoRemindersEnabled = saved.todoRemindersEnabled,
                    workouts = saved.workouts,
                    wellnessLogs = mergedWellnessLogs,
                    goals = saved.goals,
                    stepLog = effectiveStepLog,
                    foodLogs = saved.foodLogs,
                    nutritionGoal = initialGoal,
                    supplementStack = saved.supplementStack,
                    supplementStackCustomized = saved.supplementStackCustomized,
                    supplementLogs = saved.supplementLogs,
                    trainingProfile = saved.trainingProfile,
                    customExercises = saved.customExercises,
                    customSplits = saved.customSplits,
                    activeSessionDraft = saved.activeSessionDraft,
                    proState = saved.proState,
                    aacharyaWaitlist = saved.aacharyaWaitlist,
                    aacharyaWaitlistAtEpochMs = saved.aacharyaWaitlistAtEpochMs,
                    showFirstLoginWelcome = needsFirstLoginWelcome,
                    isLoaded = true
                )
            }

            if (pendingSetup != null) {
                persistCurrent()
            } else {
                syncWidgetsAndAlerts()
                VeeryaNotificationManager.syncSchedules(appContext, saved.customization)
            }
            VeeryaNotificationManager.syncCharyaReminders(appContext, saved.habits)
            VeeryaNotificationManager.syncSupplementReminders(appContext, saved.supplementStack)

            // Initialize or refresh cloud profile only when backed by a real Firebase Auth session
            val firebaseUser = FirebaseAuth.getInstance().currentUser
            if (!initialIsLocalGuest && firebaseUser != null) {
                activeUserId = firebaseUser.uid
                val resolvedName = pendingSetup?.displayName?.takeIf { it.isNotBlank() }
                    ?: initialDisplayName
                    ?: if (firebaseUser.isAnonymous) "Guest Warrior" else null
                val profileResult = cloudRepository.ensureProfileInitialized(
                    userId = activeUserId,
                    displayName = resolvedName,
                    email = initialEmail,
                    primaryGoal = pendingSetup?.primaryGoal ?: "Discipline",
                    dailyStepTarget = effectiveStepLog.target,
                    theme = saved.theme,
                    applyPendingSetup = pendingSetup != null,
                    isAnonymous = firebaseUser.isAnonymous
                )
                profileResult.onSuccess { profile ->
                    _uiState.update { state ->
                        val mergedPro = mergeCloudProEntitlement(state.proState, profile)
                        val resolvedShowWelcome = when (pendingLoginMode) {
                            LoginUserMode.EXISTING -> false
                            LoginUserMode.NEW -> !state.customization.firstLoginWelcomeCompleted || state.showFirstLoginWelcome
                            null -> state.showFirstLoginWelcome && !profile.tutorialCompleted && !state.customization.firstLoginWelcomeCompleted
                        }
                        state.copy(
                            userProfile = profile,
                            theme = if (profile.theme in ProfileConstraints.ALLOWED_THEMES) profile.theme else state.theme,
                            showFirstLoginWelcome = resolvedShowWelcome,
                            showTutorialOverlay = false,
                            proState = mergedPro,
                            aacharyaWaitlist = state.aacharyaWaitlist || profile.aacharyaWaitlist,
                            aacharyaWaitlistAtEpochMs = state.aacharyaWaitlistAtEpochMs
                                ?: profile.aacharyaWaitlistAt?.toDate()?.time,
                            stepLog = state.stepLog.copy(
                                target = profile.dailyStepTarget.toInt().coerceIn(
                                    ProfileConstraints.MIN_STEP_TARGET,
                                    ProfileConstraints.MAX_STEP_TARGET
                                )
                            )
                        )
                    }
                }.onFailure { err ->
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Profile sync warning: ${err.message}")
                    }
                }

                // Start realtime Firestore observations (Two-Tier Flow error unwrapping)
                startCloudObservers(activeUserId)
            }

            // Start hardware step sensor automatically if permission is granted & auto-sync enabled
            if (stepTracker.status.value.autoSyncEnabled && stepTracker.checkPermissionGranted()) {
                stepTracker.startTracking(
                    initialTodaySteps = _uiState.value.stepLog.steps,
                    onStepsChanged = ::onSensorStepsChanged
                )
            }
        }
    }

    private fun startCloudObservers(uid: String = activeUserId) {
        if (uid.isBlank() || FirebaseAuth.getInstance().currentUser == null) return
        observedCloudUid = uid
        profileObserverJob?.cancel()
        stepsObserverJob?.cancel()

        profileObserverJob = viewModelScope.launch {
            cloudRepository.observeUserProfile(uid)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Error observing user profile", firestoreError ?: error)
                    }
                }
                .collect { profile ->
                    if (profile != null) {
                        var shouldPersistProSync = false
                        _uiState.update { state ->
                            val wasProActive = state.proState.proActive
                            val mergedRaw = mergeCloudProEntitlement(state.proState, profile)
                            // Hydrating Pro status on login or profile sync must NEVER replay the one-time unlock pop-up
                            val mergedPro = mergedRaw.copy(
                                proWelcomeShown = state.proState.proWelcomeShown || mergedRaw.proActive
                            )
                            if (!wasProActive && mergedPro.proActive) {
                                shouldPersistProSync = true
                            }
                            val effectiveProfile = if (
                                System.currentTimeMillis() < optimisticTrialGuardUntilMs &&
                                mergedPro.isTrialActiveNow() &&
                                !profile.isEntitlementActiveNow()
                            ) {
                                profile.copy(
                                    proActive = true,
                                    trialUsed = true,
                                    proPlan = ProEntitlementState.TIER_TRIAL_7D,
                                    proTier = ProEntitlementState.TIER_TRIAL_7D,
                                    proProductId = ProEntitlementState.TIER_TRIAL_7D,
                                    proExpiresAt = mergedPro.proExpiresAtEpochMs?.let { Timestamp(Date(it)) }
                                )
                            } else {
                                profile
                            }
                            state.copy(
                                userProfile = effectiveProfile,
                                theme = if (profile.theme in ProfileConstraints.ALLOWED_THEMES) profile.theme else state.theme,
                                proState = mergedPro,
                                aacharyaWaitlist = state.aacharyaWaitlist || profile.aacharyaWaitlist,
                                aacharyaWaitlistAtEpochMs = state.aacharyaWaitlistAtEpochMs
                                    ?: profile.aacharyaWaitlistAt?.toDate()?.time,
                                paywallVisible = if (mergedPro.proActive) false else state.paywallVisible,
                                smartLimitSheetVisible = if (mergedPro.proActive) false else state.smartLimitSheetVisible
                            )
                        }
                        if (shouldPersistProSync) {
                            persistCurrent()
                        }
                    }
                }
        }

        val today = DateUtils.localDateKey()
        stepsObserverJob = viewModelScope.launch {
            cloudRepository.observeTodaySteps(uid, today)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    if (BuildConfig.DEBUG) {
                        Log.w(TAG, "Error observing daily steps", firestoreError ?: error)
                    }
                }
                .collect { record ->
                    if (record != null) {
                        val cloudSteps = record.steps.toInt().coerceAtLeast(0)
                        val cloudTarget = record.target.toInt().coerceIn(
                            ProfileConstraints.MIN_STEP_TARGET,
                            ProfileConstraints.MAX_STEP_TARGET
                        )
                        val currentSteps = _uiState.value.stepLog.steps
                        if (cloudSteps > currentSteps) {
                            _uiState.update { state ->
                                state.copy(
                                    stepLog = StepLog(
                                        date = today,
                                        steps = cloudSteps,
                                        target = cloudTarget
                                    )
                                )
                            }
                            stepTracker.anchorManualSteps(cloudSteps)
                            lastSyncedCloudSteps = cloudSteps
                            persistCurrent()
                        }
                    }
                }
        }
    }

    private fun onSensorStepsChanged(liveSteps: Int) {
        val today = DateUtils.localDateKey()
        val clamped = liveSteps.coerceIn(0, ProfileConstraints.MAX_DAILY_STEPS)
        val current = _uiState.value.stepLog
        if (current.date == today && current.steps == clamped) return

        val updatedLog = StepLog(
            date = today,
            steps = clamped,
            target = current.target.coerceIn(
                ProfileConstraints.MIN_STEP_TARGET,
                ProfileConstraints.MAX_STEP_TARGET
            )
        )
        val prevTodaySteps = if (current.date == today) current.steps else 0
        _uiState.update { it.copy(stepLog = updatedLog) }
        persistCurrent()

        if (prevTodaySteps < updatedLog.target && updatedLog.steps >= updatedLog.target && updatedLog.target > 0) {
            triggerCelebration(
                title = "Step Target Hit",
                subtitle = "${updatedLog.steps} / ${updatedLog.target} steps",
                section = "Steps",
                badge = CelebrationBadge.STEPS
            )
        }

        // Debounced cloud sync so sensor ticks don't hammer Firestore on every single step
        if (lastSyncedCloudSteps < 0 || kotlin.math.abs(clamped - lastSyncedCloudSteps) >= 15) {
            scheduleCloudStepSync(today, clamped, updatedLog.target, "sensor")
        }
    }

    private fun scheduleCloudStepSync(dateKey: String, steps: Int, target: Int, source: String) {
        if (FirebaseAuth.getInstance().currentUser == null) return
        cloudSyncJob?.cancel()
        cloudSyncJob = viewModelScope.launch {
            if (source == "sensor") {
                delay(2500L)
            }
            val result = cloudRepository.upsertDailySteps(
                userId = activeUserId,
                dateKey = dateKey,
                steps = steps,
                target = target,
                source = source
            )
            if (result.isSuccess) {
                lastSyncedCloudSteps = steps
            }
        }
    }

    fun refreshStepPermission() {
        stepTracker.refreshPermission(
            initialTodaySteps = _uiState.value.stepLog.steps,
            onStepsChanged = ::onSensorStepsChanged
        )
        if (stepTracker.status.value.isTracking) {
            showStatus("Live device step sensor active.")
        }
    }

    fun setStepAutoSync(enabled: Boolean) {
        stepTracker.setAutoSyncEnabled(
            enabled = enabled,
            initialTodaySteps = _uiState.value.stepLog.steps,
            onStepsChanged = ::onSensorStepsChanged
        )
        if (enabled && !stepTracker.status.value.isHardwareAvailable) {
            showStatus("No hardware step sensor found on this device.")
        } else if (enabled && stepTracker.status.value.isTracking) {
            showStatus("Device step sensor sync enabled.")
        } else if (!enabled) {
            showStatus("Device step sensor sync paused.")
        }
    }

    fun openTutorial() {
        _uiState.update { it.copy(showTutorialOverlay = true) }
    }

    fun completeTutorial() {
        var shouldOpenPostOnboardingPaywall = false
        _uiState.update { state ->
            val shouldPrompt = !state.isProEffective && !state.proState.postOnboardingPaywallShown
            shouldOpenPostOnboardingPaywall = shouldPrompt
            state.copy(
                showTutorialOverlay = false,
                proState = if (shouldPrompt) state.proState.copy(postOnboardingPaywallShown = true) else state.proState,
                paywallVisible = if (shouldPrompt) true else state.paywallVisible,
                paywallSourceFeature = if (shouldPrompt) null else state.paywallSourceFeature
            )
        }
        if (shouldOpenPostOnboardingPaywall) {
            persistCurrent()
        }
        if (FirebaseAuth.getInstance().currentUser != null) {
            viewModelScope.launch {
                cloudRepository.updateProfileFields(
                    userId = activeUserId,
                    tutorialCompleted = true
                )
            }
        }
    }

    fun completeFirstLoginWelcome(
        displayName: String,
        gender: String,
        ageYears: Int?,
        heightCm: Double?,
        weightKg: Double?,
        weightUnit: String,
        primaryGoal: String,
        dailyStepTarget: Int,
        dailyWaterTargetLiters: Double,
        targetWeightKg: Double? = null
    ) {
        val currentState = _uiState.value
        val safeName = ProfileConstraints.sanitizeDisplayName(
            displayName.ifBlank { currentState.userProfile?.displayName ?: "Warrior" }
        )
        val safeGoal = ProfileConstraints.sanitizeGoal(primaryGoal)
        val safeGender = if (gender in AppCustomization.ALLOWED_GENDERS) gender else ""
        val safeAge = ageYears?.takeIf { it in 13..100 } ?: 0
        val safeHeight = heightCm
            ?.takeIf { it.isFinite() && it in 100.0..250.0 }
            ?.let { kotlin.math.round(it * 10.0) / 10.0 }
            ?: 0.0
        val safeWeight = weightKg
            ?.takeIf { it.isFinite() && it in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG }
            ?.let { kotlin.math.round(it * 10.0) / 10.0 }
            ?: currentState.customization.bodyWeightKg
        val safeTargetWeight = targetWeightKg
            ?.takeIf { it.isFinite() && it in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG }
            ?.let { kotlin.math.round(it * 10.0) / 10.0 }
            ?: currentState.customization.targetWeightKg
        val safeWeightUnit = if (weightUnit == "lbs") "lbs" else "kg"
        val safeStepTarget = dailyStepTarget.coerceIn(
            ProfileConstraints.MIN_STEP_TARGET,
            ProfileConstraints.MAX_STEP_TARGET
        )
        val safeWaterTarget = (kotlin.math.round(dailyWaterTargetLiters.coerceIn(1.5, 6.0) * 10.0) / 10.0)

        val calibratedNutritionGoal = computeCalibratedNutritionGoal(
            goal = safeGoal,
            gender = safeGender,
            ageYears = safeAge,
            heightCm = safeHeight,
            weightKg = safeWeight
        )

        _uiState.update { state ->
            val baseProfile = state.userProfile ?: UserProfile(id = activeUserId, uid = activeUserId)
            val todayWeightKey = DateUtils.localDateKey()
            val updatedWeightHistory = (state.customization.weightHistory.filterNot { it.dateKey == todayWeightKey } +
                BodyWeightEntry(dateKey = todayWeightKey, weightKg = safeWeight))
                .sortedBy { it.dateKey }
                .takeLast(120)
            val updatedCustomization = state.customization.copy(
                gender = safeGender,
                ageYears = safeAge,
                heightCm = safeHeight,
                bodyWeightKg = safeWeight,
                targetWeightKg = safeTargetWeight,
                weightHistory = updatedWeightHistory,
                weightUnit = safeWeightUnit,
                dailyWaterTargetLiters = safeWaterTarget,
                firstLoginWelcomeCompleted = true
            ).sanitized()
            state.copy(
                userProfile = baseProfile.copy(
                    displayName = safeName,
                    primaryGoal = safeGoal,
                    dailyStepTarget = safeStepTarget.toLong(),
                    tutorialCompleted = true
                ),
                customization = updatedCustomization,
                stepLog = state.stepLog.copy(target = safeStepTarget),
                nutritionGoal = calibratedNutritionGoal ?: state.nutritionGoal,
                showFirstLoginWelcome = false,
                showTutorialOverlay = false,
                statusBanner = "Welcome, $safeName!"
            )
        }
        persistCurrent()
        syncWidgetsAndAlerts()

        if (FirebaseAuth.getInstance().currentUser != null) {
            viewModelScope.launch {
                cloudRepository.updateProfileFields(
                    userId = activeUserId,
                    displayName = safeName,
                    primaryGoal = safeGoal,
                    dailyStepTarget = safeStepTarget,
                    tutorialCompleted = true
                )
            }
        }
    }

    fun applyAwakeningSetup(
        startingLevel: String,
        weightKg: Double,
        heightCm: Double,
        primaryGoal: String,
        quoteTone: String,
        targetCalories: Int,
        targetProteinG: Int
    ) {
        val safeWeight = weightKg.takeIf { it.isFinite() }
            ?.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG)
            ?.let { kotlin.math.round(it * 10.0) / 10.0 }
            ?: _uiState.value.customization.bodyWeightKg
        val safeHeight = heightCm.takeIf { it.isFinite() }
            ?.coerceIn(100.0, 250.0)
            ?.let { kotlin.math.round(it * 10.0) / 10.0 }
            ?: 0.0
        val safeGoal = ProfileConstraints.sanitizeGoal(primaryGoal)
        val safeSteps = if (startingLevel == "consistent") 10_000 else 8_000
        val todayWeightKey = DateUtils.localDateKey()

        _uiState.update { state ->
            val updatedWeightHistory = (state.customization.weightHistory.filterNot { it.dateKey == todayWeightKey } +
                BodyWeightEntry(dateKey = todayWeightKey, weightKg = safeWeight))
                .sortedBy { it.dateKey }
                .takeLast(120)
            val updatedCustomization = state.customization.copy(
                bodyWeightKg = safeWeight,
                heightCm = safeHeight,
                weightHistory = updatedWeightHistory,
                quoteTone = quoteTone,
                quoteRoastEnabled = quoteTone == AppCustomization.QUOTE_TONE_ROAST,
                firstLoginWelcomeCompleted = true
            ).sanitized()
            val baseProfile = state.userProfile ?: UserProfile(id = activeUserId, uid = activeUserId)
            state.copy(
                userProfile = baseProfile.copy(
                    primaryGoal = safeGoal,
                    dailyStepTarget = safeSteps.toLong()
                ),
                customization = updatedCustomization,
                stepLog = state.stepLog.copy(target = safeSteps),
                nutritionGoal = NutritionGoal(
                    plan = safeGoal,
                    targetCalories = targetCalories,
                    targetProtein = targetProteinG,
                    targetCarbs = ((targetCalories * 0.42) / 4.0).toInt().coerceAtLeast(100),
                    targetFats = ((targetCalories * 0.25) / 9.0).toInt().coerceAtLeast(35)
                ),
                showFirstLoginWelcome = false
            )
        }
        persistCurrent()
        syncWidgetsAndAlerts()
    }

    private fun computeCalibratedNutritionGoal(
        goal: String,
        gender: String,
        ageYears: Int,
        heightCm: Double,
        weightKg: Double
    ): NutritionGoal? {
        if (ageYears !in 13..100 || heightCm !in 100.0..250.0) {
            return presetNutritionGoalFor(goal)
        }
        val genderOffset = when (gender) {
            "Male" -> 5.0
            "Female" -> -161.0
            else -> -78.0
        }
        val bmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears + genderOffset
        val tdee = bmr * 1.45
        val targetCalories = when (goal) {
            "Cut" -> (tdee - 350.0)
            "Fat Loss" -> (tdee - 450.0)
            "Bulk" -> (tdee + 300.0)
            else -> tdee
        }.roundToInt().coerceIn(1300, 4200)
        val proteinFactor = when (goal) {
            "Cut", "Fat Loss" -> 2.1
            "Bulk" -> 1.9
            else -> 1.8
        }
        val targetProtein = (weightKg * proteinFactor).roundToInt().coerceIn(75, 260)
        val targetFats = ((targetCalories * 0.27) / 9.0).roundToInt().coerceIn(40, 140)
        val remainingCalories = (targetCalories - (targetProtein * 4) - (targetFats * 9)).coerceAtLeast(160)
        val targetCarbs = (remainingCalories / 4.0).roundToInt()
        return NutritionGoal(
            plan = goal,
            targetCalories = targetCalories,
            targetProtein = targetProtein,
            targetCarbs = targetCarbs,
            targetFats = targetFats
        )
    }

    private suspend fun checkForAppUpdate() {
        val update = AppUpdateChecker.checkForUpdate()
        val trialUrl = AppUpdateChecker.getRazorpayTrialUrl()
        vipProEmails = AppUpdateChecker.getVipProEmails()
        _uiState.update { state ->
            state.copy(
                appUpdateInfo = update ?: state.appUpdateInfo,
                razorpayTrial7dUrl = trialUrl
            )
        }
        reconcileVipFounderEntitlement()
    }

    private fun isCurrentUserVipFounder(): Boolean {
        if (vipProEmails.isEmpty()) return false
        val currentUser = FirebaseAuth.getInstance().currentUser ?: return false
        if (!currentUser.isEmailVerified) return false
        val verifiedEmail = currentUser.email?.trim()?.lowercase(java.util.Locale.US).orEmpty()
        return verifiedEmail.isNotBlank() && verifiedEmail in vipProEmails
    }

    private fun reconcileVipFounderEntitlement() {
        val vipEligible = isCurrentUserVipFounder()
        if (vipEligible) {
            _uiState.update { state ->
                val currentPro = state.proState
                if (
                    currentPro.proActive &&
                    currentPro.effectivePlan == ProEntitlementState.TIER_FOUNDER_LIFETIME
                ) {
                    return@update state
                }
                state.copy(
                    proState = currentPro.copy(
                        proActive = true,
                        proPlan = ProEntitlementState.TIER_FOUNDER_LIFETIME,
                        proTier = ProEntitlementState.TIER_FOUNDER_LIFETIME,
                        proProductId = ProEntitlementState.TIER_FOUNDER_LIFETIME,
                        proExpiresAtEpochMs = null
                    ),
                    paywallVisible = false,
                    smartLimitSheetVisible = false
                )
            }
        } else {
            _uiState.update { state ->
                val currentPro = state.proState
                if (currentPro.effectivePlan != ProEntitlementState.TIER_FOUNDER_LIFETIME) {
                    return@update state
                }
                val profile = state.userProfile
                val fallbackPro = if (profile != null) {
                    mergeCloudProEntitlement(
                        local = currentPro.copy(
                            proActive = false,
                            proPlan = ProEntitlementState.TIER_FREE,
                            proTier = ProEntitlementState.TIER_FREE,
                            proProductId = "",
                            proExpiresAtEpochMs = null
                        ),
                        profile = profile
                    )
                } else {
                    currentPro.copy(
                        proActive = false,
                        proPlan = ProEntitlementState.TIER_FREE,
                        proTier = ProEntitlementState.TIER_FREE,
                        proProductId = "",
                        proExpiresAtEpochMs = null
                    )
                }
                state.copy(proState = fallbackPro)
            }
        }
    }

    fun dismissUpdateBanner() {
        _uiState.update { it.copy(updateBannerDismissed = true) }
    }

    fun openAppUpdateDownload(context: Context) {
        val url = _uiState.value.appUpdateInfo?.downloadUrl.orEmpty()
        if (url.isBlank() || !AppUpdateChecker.openDownloadUrl(context, url)) {
            showStatus("Unable to open download link in browser.")
        }
    }

    private fun mergeCloudProEntitlement(
        local: ProEntitlementState,
        profile: UserProfile
    ): ProEntitlementState {
        val mergedTrialUsed = local.trialUsed || profile.trialUsed
        if (isCurrentUserVipFounder()) {
            return local.copy(
                proActive = true,
                trialUsed = mergedTrialUsed,
                proPlan = ProEntitlementState.TIER_FOUNDER_LIFETIME,
                proTier = ProEntitlementState.TIER_FOUNDER_LIFETIME,
                proProductId = ProEntitlementState.TIER_FOUNDER_LIFETIME,
                proExpiresAtEpochMs = null
            )
        }
        val cloudExpiresMs = profile.proExpiresAt?.toDate()?.time
        val cloudPlan = ProfileConstraints.sanitizeProTier(profile.effectiveProPlan)
        if (profile.isEntitlementActiveNow()) {
            val keepLocalExtended = local.isProActiveNow() &&
                local.effectivePlan == ProEntitlementState.TIER_PRO_REWARD_15D &&
                (local.proExpiresAtEpochMs ?: 0L) > (cloudExpiresMs ?: 0L) &&
                cloudPlan != ProEntitlementState.TIER_LIFETIME &&
                cloudPlan != ProEntitlementState.TIER_FOUNDER_LIFETIME
            if (keepLocalExtended) {
                return local.copy(trialUsed = mergedTrialUsed)
            }
            return local.copy(
                proActive = true,
                trialUsed = mergedTrialUsed,
                proPlan = cloudPlan,
                proTier = cloudPlan,
                proProductId = ProfileConstraints.sanitizeProProductId(profile.proProductId),
                proExpiresAtEpochMs = cloudExpiresMs
            )
        }
        // Preserve freshly activated optimistic trial while Firestore snapshot propagates
        if (
            System.currentTimeMillis() < optimisticTrialGuardUntilMs &&
            local.effectivePlan == ProEntitlementState.TIER_TRIAL_7D &&
            local.isProActiveNow()
        ) {
            return local.copy(trialUsed = true)
        }
        // If local state was only a trial (now expired) or stale founder override, clear proActive cleanly.
        val localStillActive = local.isProActiveNow() &&
            local.effectivePlan != ProEntitlementState.TIER_FOUNDER_LIFETIME &&
            !(local.effectivePlan == ProEntitlementState.TIER_TRIAL_7D && !profile.isEntitlementActiveNow())
        return local.copy(
            proActive = localStillActive,
            trialUsed = mergedTrialUsed,
            proPlan = if (localStillActive) local.effectivePlan else ProEntitlementState.TIER_FREE,
            proTier = if (localStillActive) local.proTier else ProEntitlementState.TIER_FREE,
            proProductId = if (localStillActive) local.proProductId else "",
            proExpiresAtEpochMs = if (localStillActive) local.proExpiresAtEpochMs else cloudExpiresMs
        )
    }

    private fun applyVerifiedBillingEntitlement(active: Boolean, tierKey: String, productId: String) {
        val safeTier = ProfileConstraints.sanitizeProTier(tierKey)
        val safeProduct = ProfileConstraints.sanitizeProProductId(productId)
        // Server-managed Firestore Pro entitlement fields (proActive, trialUsed, proPlan, proTier,
        // proProductId, proActivatedAt, proExpiresAt) are written exclusively by Cloud Functions / Admin SDK.
        _uiState.update { state ->
            state.copy(
                proState = state.proState.copy(
                    proActive = active,
                    proPlan = if (active) safeTier else ProEntitlementState.TIER_FREE,
                    proTier = if (active) safeTier else ProEntitlementState.TIER_FREE,
                    proProductId = if (active) safeProduct else "",
                    proExpiresAtEpochMs = if (active && safeTier == ProEntitlementState.TIER_LIFETIME) null else state.proState.proExpiresAtEpochMs
                ),
                paywallVisible = if (active) false else state.paywallVisible,
                smartLimitSheetVisible = if (active) false else state.smartLimitSheetVisible
            )
        }
        persistCurrent()
    }

    fun clearTrialError() {
        _uiState.update { it.copy(trialErrorMessage = null) }
    }

    fun startRazorpayTrialCheckout(activity: Activity) {
        val current = _uiState.value
        if (current.isProEffective) {
            _uiState.update {
                it.copy(
                    trialErrorMessage = null,
                    statusBanner = "Veerya Pro is already active on your account."
                )
            }
            return
        }
        if (current.trialUsed) {
            val usedMsg = "This account has already used its 7-day trial."
            _uiState.update {
                it.copy(
                    awaitingTrialPaymentVerification = false,
                    trialErrorMessage = usedMsg,
                    statusBanner = usedMsg
                )
            }
            return
        }

        viewModelScope.launch {
            try {
                var authUser = FirebaseAuth.getInstance().currentUser
                if (authUser == null) {
                    val anonResult = FirebaseAuth.getInstance().signInAnonymously().await()
                    authUser = anonResult.user
                        ?: throw IllegalStateException("Could not create a session for checkout. Please sign in and retry.")
                    activeUserId = authUser.uid
                    _uiState.update { state ->
                        state.copy(
                            isAuthenticated = true,
                            isAnonymousUser = authUser.isAnonymous,
                            isLocalGuest = false
                        )
                    }
                    runCatching {
                        cloudRepository.ensureProfileInitialized(
                            userId = authUser.uid,
                            displayName = current.userProfile?.displayName?.ifBlank { "Guest Warrior" } ?: "Guest Warrior",
                            email = null,
                            primaryGoal = current.userProfile?.primaryGoal ?: "Discipline",
                            dailyStepTarget = current.stepLog.target,
                            theme = current.theme,
                            applyPendingSetup = false,
                            isAnonymous = true
                        )
                    }
                    startCloudObservers(authUser.uid)
                } else if (observedCloudUid != authUser.uid || profileObserverJob?.isActive != true) {
                    activeUserId = authUser.uid
                    startCloudObservers(authUser.uid)
                }

                val trialUrl = _uiState.value.razorpayTrial7dUrl.ifBlank {
                    AppUpdateChecker.getRazorpayTrialUrl()
                }
                val email = _uiState.value.userProfile?.email?.ifBlank { null } ?: initialEmail
                when (
                    val launchResult = VeeryaDirectCheckoutManager.launchRazorpayTrialCheckout(
                        activity = activity,
                        rawUrl = trialUrl,
                        userId = authUser.uid,
                        userEmail = email
                    )
                ) {
                    DirectRazorpayLaunchResult.Launched -> {
                        _uiState.update {
                            it.copy(
                                awaitingTrialPaymentVerification = true,
                                trialErrorMessage = null,
                                statusBanner = "Complete the ₹10 Razorpay payment, then enter your Payment ID (pay_...) below to activate."
                            )
                        }
                    }
                    DirectRazorpayLaunchResult.NotConfigured -> {
                        val msg = "The ₹10 trial checkout link is currently unavailable. Please try again shortly."
                        _uiState.update { it.copy(trialErrorMessage = msg, statusBanner = msg) }
                    }
                    is DirectRazorpayLaunchResult.Error -> {
                        _uiState.update {
                            it.copy(
                                trialErrorMessage = launchResult.message,
                                statusBanner = launchResult.message
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "startRazorpayTrialCheckout failed", e)
                }
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Couldn't open the ₹10 Razorpay trial checkout right now. Please try again."
                _uiState.update { it.copy(trialErrorMessage = msg, statusBanner = msg) }
            }
        }
    }

    fun activateSevenDayTrial(paymentId: String) {
        val current = _uiState.value
        if (current.isActivatingTrial) return
        if (current.isProEffective) {
            _uiState.update {
                it.copy(
                    trialErrorMessage = null,
                    awaitingTrialPaymentVerification = false,
                    statusBanner = "Veerya Pro is already active on your account."
                )
            }
            return
        }
        if (current.trialUsed) {
            val usedMsg = "This account has already used its 7-day trial."
            _uiState.update {
                it.copy(
                    awaitingTrialPaymentVerification = false,
                    trialErrorMessage = usedMsg,
                    statusBanner = usedMsg
                )
            }
            return
        }
        val cleanPaymentId = paymentId.trim()
        if (!VeeryaDirectCheckoutManager.isValidRazorpayPaymentId(cleanPaymentId)) {
            _uiState.update {
                it.copy(
                    trialErrorMessage = "Enter a valid Razorpay Payment ID (e.g. pay_...)"
                )
            }
            return
        }

        _uiState.update { it.copy(isActivatingTrial = true, trialErrorMessage = null) }
        viewModelScope.launch {
            try {
                // Ensure a valid Firebase Auth session exists before executing the atomic Firestore transaction
                var authUser = FirebaseAuth.getInstance().currentUser
                if (authUser == null) {
                    val anonResult = FirebaseAuth.getInstance().signInAnonymously().await()
                    authUser = anonResult.user
                        ?: throw IllegalStateException("Could not create a guest session to activate your trial. Please sign in and retry.")
                    activeUserId = authUser.uid
                    _uiState.update { state ->
                        state.copy(
                            isAuthenticated = true,
                            isAnonymousUser = authUser.isAnonymous,
                            isLocalGuest = false
                        )
                    }
                    startCloudObservers(authUser.uid)
                } else if (observedCloudUid != authUser.uid || profileObserverJob?.isActive != true) {
                    activeUserId = authUser.uid
                    startCloudObservers(authUser.uid)
                }

                when (
                    val outcome = cloudRepository.activateFreeTrialAtomic(
                        userId = authUser.uid,
                        paymentId = cleanPaymentId,
                        displayName = current.userProfile?.displayName ?: initialDisplayName,
                        email = current.userProfile?.email ?: initialEmail,
                        primaryGoal = current.userProfile?.primaryGoal ?: "Discipline",
                        dailyStepTarget = current.stepLog.target,
                        theme = current.theme,
                        isAnonymous = authUser.isAnonymous
                    )
                ) {
                    is TrialActivationOutcome.Activated -> {
                        val expiresMs = outcome.expiresAtMs
                        val expiresTimestamp = Timestamp(Date(expiresMs))
                        optimisticTrialGuardUntilMs = System.currentTimeMillis() + 8_000L

                        val shouldShowFirstProWelcome = !_uiState.value.proState.proWelcomeShown
                        _uiState.update { state ->
                            val updatedProfile = (state.userProfile ?: UserProfile(
                                id = activeUserId,
                                uid = activeUserId,
                                displayName = initialDisplayName ?: "Warrior"
                            )).copy(
                                proActive = true,
                                trialUsed = true,
                                proPlan = ProEntitlementState.TIER_TRIAL_7D,
                                proTier = ProEntitlementState.TIER_TRIAL_7D,
                                proProductId = ProEntitlementState.TIER_TRIAL_7D,
                                trialPaymentId = cleanPaymentId,
                                proExpiresAt = expiresTimestamp
                            )
                            state.copy(
                                isActivatingTrial = false,
                                awaitingTrialPaymentVerification = false,
                                trialErrorMessage = null,
                                userProfile = updatedProfile,
                                proState = state.proState.copy(
                                    proActive = true,
                                    trialUsed = true,
                                    proPlan = ProEntitlementState.TIER_TRIAL_7D,
                                    proTier = ProEntitlementState.TIER_TRIAL_7D,
                                    proProductId = ProEntitlementState.TIER_TRIAL_7D,
                                    proExpiresAtEpochMs = expiresMs,
                                    proWelcomeShown = true
                                ),
                                paywallVisible = false,
                                paywallSourceFeature = null,
                                smartLimitSheetVisible = false,
                                statusBanner = "7-Day Veerya Pro Trial activated! Enjoy full Pro access."
                            )
                        }
                        persistCurrent()
                        if (shouldShowFirstProWelcome) {
                            triggerCelebration(
                                title = "Veerya Pro Unlocked",
                                subtitle = "7-Day Pro Trial is now active on your account",
                                section = "Veerya Pro",
                                badge = CelebrationBadge.TROPHY
                            )
                        }
                    }
                    TrialActivationOutcome.AlreadyUsed -> {
                        val usedMsg = "This account has already used its 7-day trial."
                        _uiState.update { state ->
                            state.copy(
                                isActivatingTrial = false,
                                awaitingTrialPaymentVerification = false,
                                trialErrorMessage = usedMsg,
                                proState = state.proState.copy(trialUsed = true),
                                statusBanner = usedMsg
                            )
                        }
                        persistCurrent()
                    }
                    TrialActivationOutcome.AlreadyPro -> {
                        _uiState.update { state ->
                            state.copy(
                                isActivatingTrial = false,
                                awaitingTrialPaymentVerification = false,
                                trialErrorMessage = null,
                                paywallVisible = false,
                                statusBanner = "Veerya Pro is already active on your account."
                            )
                        }
                        refreshCloudEntitlement(silentIfFree = true)
                    }
                    is TrialActivationOutcome.Failed -> {
                        _uiState.update { state ->
                            state.copy(
                                isActivatingTrial = false,
                                trialErrorMessage = outcome.message,
                                statusBanner = outcome.message
                            )
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "activateSevenDayTrial failed", e)
                }
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "Couldn't activate your 7-day trial right now. Check your connection and try again."
                _uiState.update {
                    it.copy(
                        isActivatingTrial = false,
                        trialErrorMessage = msg,
                        statusBanner = msg
                    )
                }
            }
        }
    }

    fun openPaywall(featureHighlight: String? = null) {
        _uiState.update {
            it.copy(
                paywallVisible = true,
                paywallSourceFeature = featureHighlight,
                trialErrorMessage = null,
                smartLimitSheetVisible = false
            )
        }
    }

    fun dismissPaywall() {
        _uiState.update {
            it.copy(
                paywallVisible = false,
                paywallSourceFeature = null,
                trialErrorMessage = null,
                awaitingTrialPaymentVerification = false
            )
        }
    }

    fun openSmartLimitSheet(sourceLabel: String = "Daily Smart Quota") {
        pendingSmartAction = null
        _uiState.update { it.copy(smartLimitSheetVisible = true, smartLimitSourceLabel = sourceLabel) }
    }

    fun dismissSmartLimitSheet() {
        pendingSmartAction = null
        _uiState.update { it.copy(smartLimitSheetVisible = false, smartLimitSourceLabel = null) }
    }

    fun joinAacharyaWaitlist() {
        val current = _uiState.value
        if (current.aacharyaWaitlist || current.isJoiningAacharyaWaitlist) return
        val joinedAtMs = System.currentTimeMillis()
        _uiState.update { it.copy(isJoiningAacharyaWaitlist = true) }
        viewModelScope.launch {
            val result = if (FirebaseAuth.getInstance().currentUser != null) {
                cloudRepository.joinAacharyaWaitlist(activeUserId)
            } else {
                Result.failure(IllegalStateException("Offline guest mode"))
            }
            _uiState.update { state ->
                state.copy(
                    aacharyaWaitlist = true,
                    aacharyaWaitlistAtEpochMs = joinedAtMs,
                    isJoiningAacharyaWaitlist = false,
                    userProfile = state.userProfile?.copy(aacharyaWaitlist = true),
                    statusBanner = if (result.isSuccess) {
                        "You're on the Aacharya Early Access list."
                    } else {
                        "Saved locally — Aacharya Early Access will sync when online."
                    }
                )
            }
            persistCurrent()
        }
    }

    fun launchProPurchase(activity: Activity, plan: VeeryaProPlanId): PurchaseLaunchResult {
        val result = billingManager.launchPurchase(activity, plan)
        if (result is PurchaseLaunchResult.Error) {
            showStatus(result.message)
        }
        return result
    }

    fun restoreProPurchases() {
        billingManager.restorePurchases()
        refreshCloudEntitlement(silentIfFree = true)
    }

    fun recordVerifiedDirectUpiEntitlement(plan: VeeryaProPlanId, transactionRef: String) {
        val safeProductId = "direct_upi_${plan.tierKey}"
        applyVerifiedBillingEntitlement(
            active = true,
            tierKey = plan.tierKey,
            productId = safeProductId
        )
        showStatus("Veerya Pro (${plan.title}) unlocked! Ref: ${transactionRef.take(16)}")
    }

    fun launchRazorpayDirectCheckout(activity: Activity, plan: VeeryaProPlanId): DirectRazorpayLaunchResult {
        val email = _uiState.value.userProfile?.email?.ifBlank { null } ?: initialEmail
        val result = VeeryaDirectCheckoutManager.launchRazorpayCheckout(
            activity = activity,
            plan = plan,
            userId = activeUserId,
            userEmail = email
        )
        when (result) {
            DirectRazorpayLaunchResult.Launched -> {
                showStatus("Razorpay checkout opened. Veerya Pro unlocks automatically once payment completes.")
            }
            is DirectRazorpayLaunchResult.Error -> {
                showStatus(result.message)
            }
            DirectRazorpayLaunchResult.NotConfigured -> Unit
        }
        return result
    }

    fun refreshCloudEntitlement(silentIfFree: Boolean = false) {
        val authUser = FirebaseAuth.getInstance().currentUser
        if (authUser == null) {
            if (!silentIfFree) {
                showStatus("Link an account in Settings to sync purchases across devices.")
            }
            return
        }
        viewModelScope.launch {
            val state = _uiState.value
            val result = cloudRepository.ensureProfileInitialized(
                userId = authUser.uid,
                displayName = state.userProfile?.displayName ?: initialDisplayName,
                email = state.userProfile?.email ?: initialEmail,
                primaryGoal = state.userProfile?.primaryGoal ?: "Discipline",
                dailyStepTarget = state.stepLog.target,
                theme = state.theme,
                applyPendingSetup = false,
                isAnonymous = authUser.isAnonymous
            )
            result.onSuccess { profile ->
                val mergedRaw = mergeCloudProEntitlement(_uiState.value.proState, profile)
                val merged = mergedRaw.copy(
                    proWelcomeShown = _uiState.value.proState.proWelcomeShown || mergedRaw.proActive
                )
                _uiState.update { current ->
                    current.copy(
                        userProfile = profile,
                        proState = merged,
                        paywallVisible = if (merged.proActive) false else current.paywallVisible
                    )
                }
                if (merged.proActive) {
                    persistCurrent()
                    if (!silentIfFree) {
                        showStatus("Veerya Pro synced from your account!")
                    }
                } else if (!silentIfFree) {
                    showStatus("No completed payment synced to your account yet.")
                }
            }.onFailure {
                if (!silentIfFree) {
                    showStatus("Couldn't refresh account status right now.")
                }
            }
        }
    }

    fun watchRewardedAdForBonusUses(activity: Activity) {
        rewardedAdManager.showRewardedAd(
            activity = activity,
            onRewardEarned = { bonus ->
                val today = DateUtils.localDateKey()
                _uiState.update { state ->
                    val current = state.proState
                    val resetForToday = current.smartUsageDate != today
                    val nextUsed = if (resetForToday) 0 else current.smartUsesCount
                    val nextBonus = (if (resetForToday) 0 else current.rewardedBonusUses) + bonus
                    state.copy(
                        proState = current.copy(
                            smartUsageDate = today,
                            smartUsesCount = nextUsed,
                            rewardedBonusUses = nextBonus.coerceAtMost(20)
                        ),
                        smartLimitSheetVisible = false,
                        smartLimitSourceLabel = null,
                        statusBanner = "+$bonus smart uses added for today!"
                    )
                }
                persistCurrent()
                val actionToRun = pendingSmartAction
                pendingSmartAction = null
                actionToRun?.invoke()
            },
            onMessage = { msg -> showStatus(msg) }
        )
    }

    private fun consumeSmartUseOrGate(sourceLabel: String, retryAction: () -> Unit): Boolean {
        val state = _uiState.value
        if (state.isProEffective) return true
        val today = DateUtils.localDateKey()
        val remaining = state.proState.remainingSmartUsesFor(today)
        if (remaining <= 0) {
            pendingSmartAction = retryAction
            rewardedAdManager.preload()
            _uiState.update {
                it.copy(
                    smartLimitSheetVisible = true,
                    smartLimitSourceLabel = sourceLabel
                )
            }
            return false
        }
        _uiState.update { s ->
            val current = s.proState
            val sameDay = current.smartUsageDate == today
            s.copy(
                proState = current.copy(
                    smartUsageDate = today,
                    smartUsesCount = (if (sameDay) current.smartUsesCount else 0) + 1,
                    rewardedBonusUses = if (sameDay) current.rewardedBonusUses else 0
                )
            )
        }
        persistCurrent()
        return true
    }

    fun prepareForSignOut() {
        cloudSyncJob?.cancel()
        profileObserverJob?.cancel()
        stepsObserverJob?.cancel()
        stepTracker.stopTracking()
    }

    override fun onCleared() {
        super.onCleared()
        cloudSyncJob?.cancel()
        profileObserverJob?.cancel()
        stepsObserverJob?.cancel()
        stepTracker.stopTracking()
        billingManager.destroy()
    }

    private fun presetNutritionGoalFor(goal: String?): NutritionGoal? {
        return when (goal) {
            "Cut" -> NutritionGoal("Cut", 2000, 170, 190, 60)
            "Bulk" -> NutritionGoal("Bulk", 2900, 185, 360, 80)
            "Fat Loss" -> NutritionGoal("Fat Loss", 1800, 160, 165, 55)
            "Maintenance" -> NutritionGoal("Maintenance", 2400, 165, 260, 75)
            else -> null
        }
    }

    private fun persistCurrent() {
        val state = _uiState.value
        if (!state.isLoaded) return
        val snapshot = PersistedWorkspace(
            theme = state.theme,
            customization = state.customization,
            selectedAppIconBackground = state.selectedAppIconBackground.key,
            matchAppIconToTheme = state.matchAppIconToTheme,
            habits = state.habits,
            completedTasks = state.completedTasks,
            todoTasks = state.todoTasks,
            todoXp = state.todoXp,
            tapasyaUnlocked = state.tapasyaUnlocked,
            discoveredEasterEggs = EasterEggManager.sanitizeDiscoveredSeals(state.discoveredEasterEggs).sorted(),
            easterEggClaimed = state.easterEggClaimed,
            lastChecklistClearBonusDate = state.lastChecklistClearBonusDate,
            todoRemindersEnabled = state.todoRemindersEnabled,
            workouts = state.workouts,
            wellnessLogs = state.wellnessLogs,
            goals = state.goals,
            stepLog = state.stepLog,
            foodLogs = state.foodLogs,
            nutritionGoal = state.nutritionGoal,
            supplementStack = state.supplementStack,
            supplementStackCustomized = state.supplementStackCustomized,
            supplementLogs = state.supplementLogs,
            trainingProfile = state.trainingProfile,
            customExercises = state.customExercises,
            customSplits = state.customSplits,
            activeSessionDraft = state.activeSessionDraft,
            proState = state.proState,
            aacharyaWaitlist = state.aacharyaWaitlist,
            aacharyaWaitlistAtEpochMs = state.aacharyaWaitlistAtEpochMs
        )
        syncWidgetsAndAlerts()
        viewModelScope.launch {
            repository.saveWorkspace(snapshot)
        }
    }

    private fun syncWidgetsAndAlerts() {
        val state = _uiState.value
        val today = DateUtils.localDateKey()
        val todaysMeals = state.foodLogs.filter { it.date == today }
        val calories = todaysMeals.sumOf { it.calories }
        val protein = todaysMeals.sumOf { it.protein }
        val carbs = todaysMeals.sumOf { it.carbs }
        val fats = todaysMeals.sumOf { it.fats }
        val calorieTarget = state.nutritionGoal?.targetCalories ?: 2200
        val todayWellness = state.wellnessLogs.firstOrNull { it.date == today }
        val waterLiters = todayWellness?.effectiveWaterLiters ?: 0.0
        val waterTargetLiters = todayWellness?.effectiveWaterTargetLiters
            ?: state.customization.dailyWaterTargetLiters.coerceIn(0.5, 10.0)

        val custom = state.customization
        val effectiveWidgetAccentKey = if (custom.widgetAccentKey == AppCustomization.WIDGET_ACCENT_MATCH_APP) {
            custom.accentKey
        } else {
            custom.widgetAccentKey
        }
        val effectiveWidgetCustomHex = if (custom.widgetAccentKey == AppCustomization.WIDGET_ACCENT_MATCH_APP) {
            custom.customAccentHex
        } else {
            custom.widgetCustomHex
        }

        VeeryaWidgetStore.saveAndRefresh(
            context = appContext,
            steps = state.stepLog.steps,
            stepTarget = state.stepLog.target,
            calories = calories,
            calorieTarget = calorieTarget,
            protein = protein,
            carbs = carbs,
            fats = fats,
            waterLiters = waterLiters,
            waterTargetLiters = waterTargetLiters,
            surfaceStyle = custom.widgetSurfaceStyle,
            accentKey = effectiveWidgetAccentKey,
            customAccentHex = effectiveWidgetCustomHex,
            opacity = custom.widgetOpacity,
            customLabel = custom.widgetCustomLabel,
            zenMode = custom.zenMode,
            topPriority = custom.widgetTopPriority,
            activeUserId = currentUserId,
            showMacros = custom.widgetShowMacros,
            showQuickActions = custom.widgetShowQuickActions,
            showProgressBar = custom.widgetShowProgressBar,
            showRankBadge = custom.widgetShowRankBadge,
            todoTasks = state.todoTasks,
            todoXp = state.todoXp,
            todoRemindersEnabled = state.todoRemindersEnabled
        )

        if (state.customization.stepAlertsEnabled &&
            state.stepLog.steps >= state.stepLog.target &&
            state.stepLog.target > 0 &&
            state.customization.stepMilestoneAlertDate != today
        ) {
            val sent = VeeryaNotificationManager.showStepGoalReached(
                context = appContext,
                currentSteps = state.stepLog.steps,
                stepTarget = state.stepLog.target
            )
            if (sent) {
                _uiState.update { s ->
                    s.copy(customization = s.customization.copy(stepMilestoneAlertDate = today))
                }
            }
        }

        VeeryaNotificationManager.syncTwoHourTodoReminders(
            context = appContext,
            pendingTaskTitles = state.todoTasks.filter { !it.completed }.map { it.title },
            enabled = state.todoRemindersEnabled
        )
    }

    fun navigateTo(module: ModuleName) {
        val current = _uiState.value.activePage
        if (current != module) {
            backStack.add(current)
            if (backStack.size > 20) backStack.removeAt(0)
            _uiState.update { it.copy(activePage = module) }
        }
    }

    fun navigateBack(): Boolean {
        return if (backStack.isNotEmpty()) {
            val previous = backStack.removeAt(backStack.lastIndex)
            _uiState.update { it.copy(activePage = previous) }
            true
        } else if (_uiState.value.activePage != ModuleName.Home) {
            _uiState.update { it.copy(activePage = ModuleName.Home) }
            true
        } else {
            false
        }
    }

    fun setTheme(theme: String) {
        val valid = if (theme == "light") "light" else "dark"
        _uiState.update { it.copy(theme = valid) }
        persistCurrent()
        if (FirebaseAuth.getInstance().currentUser != null) {
            viewModelScope.launch {
                cloudRepository.updateProfileFields(userId = activeUserId, theme = valid)
            }
        }
    }

    fun toggleTheme() {
        val next = if (_uiState.value.theme == "dark") "light" else "dark"
        setTheme(next)
    }

    fun syncStepsFromWidgetIfNewer() {
        val state = _uiState.value
        if (!state.isLoaded) return
        val today = DateUtils.localDateKey()
        val snapshot = VeeryaWidgetStore.readSnapshot(appContext)
        var changed = false

        val rolledOverMidnight = state.stepLog.date != today
        val currentSteps = if (rolledOverMidnight) 0 else state.stepLog.steps
        if (snapshot.dateKey == today && snapshot.steps > currentSteps) {
            val safeSteps = snapshot.steps.coerceIn(0, ProfileConstraints.MAX_DAILY_STEPS)
            val updated = state.stepLog.copy(date = today, steps = safeSteps)
            stepTracker.anchorManualSteps(safeSteps)
            _uiState.update { it.copy(stepLog = updated) }
            scheduleCloudStepSync(today, safeSteps, updated.target, "manual")
            changed = true
        } else if (rolledOverMidnight) {
            val resetLog = state.stepLog.copy(date = today, steps = 0)
            stepTracker.anchorManualSteps(0)
            _uiState.update { it.copy(stepLog = resetLog) }
            changed = true
        }

        val todayWellness = state.wellnessLogs.firstOrNull { it.date == today }
        val currentWater = todayWellness?.effectiveWaterLiters ?: 0.0
        if (snapshot.dateKey == today && snapshot.waterLiters > currentWater + 0.01) {
            val safeWater = ((snapshot.waterLiters.coerceIn(0.0, 12.0)) * 100.0).roundToInt() / 100.0
            val defaultWaterTarget = state.customization.dailyWaterTargetLiters.coerceIn(0.5, 10.0)
            val base = todayWellness ?: WellnessLog(
                date = today,
                sleepHours = state.customization.sleepTargetHours,
                waterGlasses = 0,
                mood = "Good",
                waterTargetLiters = snapshot.waterTargetLiters.coerceIn(0.5, 10.0).takeIf { it != 3.0 } ?: defaultWaterTarget
            )
            val merged = base.copy(
                date = today,
                waterLiters = safeWater,
                waterGlasses = (safeWater / 0.25).roundToInt().coerceIn(0, 48),
                waterTargetLiters = base.effectiveWaterTargetLiters
            )
            _uiState.update { s ->
                val idx = s.wellnessLogs.indexOfFirst { it.date == today }
                val updatedLogs = if (idx >= 0) {
                    s.wellnessLogs.toMutableList().apply { this[idx] = merged }
                } else {
                    (listOf(merged) + s.wellnessLogs).take(30)
                }
                s.copy(wellnessLogs = updatedLogs)
            }
            changed = true
        }

        if (changed) {
            persistCurrent()
        }
    }

    fun syncChecklistFromWidgetIfChanged() {
        val state = _uiState.value
        if (!state.isLoaded) return
        val completedIds = VeeryaWidgetStore.consumeWidgetCompletedTaskIds(appContext)
        if (completedIds.isEmpty()) return

        var newlyAwardedCount = 0
        val now = System.currentTimeMillis()
        val today = DateUtils.localDateKey()
        val updatedTasks = state.todoTasks.map { task ->
            if (task.id in completedIds && !task.completed) {
                if (!task.xpAwarded) newlyAwardedCount += 1
                task.copy(completed = true, completedAtEpochMs = now, xpAwarded = true)
            } else {
                task
            }
        }
        val anyCompletedChange = updatedTasks != state.todoTasks
        if (!anyCompletedChange) return

        val remainingPending = updatedTasks.count { !it.completed }
        val clearedAll = updatedTasks.isNotEmpty() && remainingPending == 0
        val grantClearBonus = clearedAll && state.lastChecklistClearBonusDate != today
        val earnedXp = (newlyAwardedCount * WarriorRewardRank.XP_PER_TASK) +
            if (grantClearBonus) WarriorRewardRank.XP_CLEAR_ALL_BONUS else 0
        val newXp = state.todoXp + earnedXp
        val newRank = WarriorRewardRank.rankForXp(newXp)

        _uiState.update {
            it.copy(
                todoTasks = updatedTasks,
                todoXp = newXp,
                lastChecklistClearBonusDate = if (grantClearBonus) today else it.lastChecklistClearBonusDate
            )
        }
        persistCurrent()

        if (earnedXp > 0) {
            triggerCelebration(
                title = if (grantClearBonus) "All Tasks Conquered · +$earnedXp XP" else "Widget Task Done · +$earnedXp XP",
                subtitle = "Rank: $newRank · $newXp XP total",
                section = "Checklist Reward",
                badge = if (grantClearBonus) CelebrationBadge.TROPHY else CelebrationBadge.CHECK
            )
        }
    }

    fun updateCustomization(transform: (AppCustomization) -> AppCustomization) {
        var resolvedCustom: AppCustomization? = null
        var autoSyncedIcon: AppIconBackground? = null
        _uiState.update { state ->
            val safe = transform(state.customization).sanitized()
            resolvedCustom = safe
            val nextIcon = if (state.matchAppIconToTheme) {
                val matched = AppIconBackground.matchForTheme(safe, state.isRoyalGoldIconUnlocked)
                if (matched != state.selectedAppIconBackground) {
                    autoSyncedIcon = matched
                }
                matched
            } else {
                state.selectedAppIconBackground
            }
            state.copy(
                customization = safe,
                selectedAppIconBackground = nextIcon
            )
        }
        resolvedCustom?.let { VeeryaNotificationManager.syncSchedules(appContext, it) }
        autoSyncedIcon?.let { AppIconManager.setAppIconBackground(appContext, it) }
        persistCurrent()
    }

    fun selectAppIconBackground(bg: AppIconBackground) {
        val state = _uiState.value
        if (bg == AppIconBackground.ROYAL_GOLD && !state.isRoyalGoldIconUnlocked) {
            showStatus("Reach Maharathi (${AppIconManager.ROYAL_GOLD_MIN_XP} XP) or unlock Veerya Pro for Royal Gold.")
            openPaywall("Royal Gold App Icon")
            return
        }
        val applied = AppIconManager.setAppIconBackground(appContext, bg)
        _uiState.update {
            it.copy(
                selectedAppIconBackground = bg,
                matchAppIconToTheme = false,
                statusBanner = if (applied) {
                    "App icon set to ${bg.displayName}. Your home screen updates shortly."
                } else {
                    "Saved ${bg.displayName} icon preference."
                }
            )
        }
        persistCurrent()
    }

    fun setMatchAppIconToTheme(enabled: Boolean) {
        val state = _uiState.value
        if (!enabled) {
            _uiState.update { it.copy(matchAppIconToTheme = false) }
            persistCurrent()
            return
        }
        val matched = AppIconBackground.matchForTheme(
            customization = state.customization,
            isRoyalGoldUnlocked = state.isRoyalGoldIconUnlocked
        )
        val changed = matched != state.selectedAppIconBackground
        if (changed) {
            AppIconManager.setAppIconBackground(appContext, matched)
        }
        _uiState.update {
            it.copy(
                matchAppIconToTheme = true,
                selectedAppIconBackground = matched,
                statusBanner = "App icon matched to theme (${matched.displayName})."
            )
        }
        persistCurrent()
    }

    fun setProfilePhotoFromUri(uri: Uri) {
        val previous = _uiState.value.customization.profilePhotoPath
        viewModelScope.launch {
            val savedPath = ProfilePhotoStorage.saveProfilePhotoFromUri(
                context = appContext,
                userId = currentUserId,
                sourceUri = uri,
                previousPath = previous
            )
            if (savedPath != null) {
                updateCustomization { it.copy(profilePhotoPath = savedPath) }
                showStatus("Profile photo updated from gallery.")
            } else {
                showStatus("Couldn't read selected image. Please try another photo.")
            }
        }
    }

    fun setProfilePhotoFromCrop(
        sourceBitmap: android.graphics.Bitmap,
        scale: Float,
        panXNormalized: Float,
        panYNormalized: Float
    ) {
        val previous = _uiState.value.customization.profilePhotoPath
        viewModelScope.launch {
            val savedPath = ProfilePhotoStorage.saveCroppedProfileBitmap(
                context = appContext,
                userId = currentUserId,
                sourceBitmap = sourceBitmap,
                scale = scale,
                panXNormalized = panXNormalized,
                panYNormalized = panYNormalized,
                previousPath = previous
            )
            if (savedPath != null) {
                updateCustomization { it.copy(profilePhotoPath = savedPath) }
                showStatus("Profile photo cropped & saved.")
            } else {
                showStatus("Couldn't save cropped photo. Please try again.")
            }
        }
    }

    /**
     * Syncs a completed session from TrainViewModel into global workouts, Fuel calorie burn,
     * and the 3-in-1 Unified Heatmap, then persists to disk & cloud.
     */
    fun syncCompletedTrainSession(payload: SessionSyncPayload) {
        if (payload.newWorkoutLogs.isEmpty()) return
        val totalKcal = payload.report.estimatedCaloriesBurned.coerceAtLeast(0)
        val count = payload.newWorkoutLogs.size
        val basePerLog = if (count > 0) totalKcal / count else 0
        val remainder = if (count > 0) totalKcal % count else 0

        val logsWithCalories = payload.newWorkoutLogs.mapIndexed { idx, log ->
            val share = basePerLog + if (idx == 0) remainder else 0
            log.copy(caloriesBurned = if (log.caloriesBurned > 0) log.caloriesBurned else share)
        }

        _uiState.update { state ->
            state.copy(
                workouts = logsWithCalories + state.workouts,
                activeSessionDraft = null
            )
        }
        persistCurrent()
        val hit108or1148 = logsWithCalories.any {
            EasterEggManager.isTrainSetEasterEggTrigger(it.weight, it.reps)
        }
        if (hit108or1148 && EasterEggSeal.TRAIN_HEATMAP.id !in _uiState.value.discoveredEasterEggs) {
            triggerEasterEggSeal(EasterEggSeal.TRAIN_HEATMAP)
        }
    }

    /**
     * Updates today's logged workouts with an AI-estimated total calorie burn so Fuel and
     * Train Share Cards immediately reflect the Gemini physiological estimate.
     */
    fun updateTodayWorkoutCaloriesBurned(totalKcal: Int) {
        val safeTotal = totalKcal.coerceAtLeast(0)
        val todayKey = DateUtils.localDateKey()
        val currentWorkouts = _uiState.value.workouts
        val todayIndices = currentWorkouts.indices.filter { currentWorkouts[it].date == todayKey }
        if (todayIndices.isEmpty()) return

        val count = todayIndices.size
        val basePerLog = safeTotal / count
        val remainder = safeTotal % count
        val updated = currentWorkouts.toMutableList()
        todayIndices.forEachIndexed { pos, idx ->
            val share = basePerLog + if (pos == 0) remainder else 0
            updated[idx] = updated[idx].copy(caloriesBurned = share)
        }

        _uiState.update { state ->
            state.copy(workouts = updated)
        }
        persistCurrent()
    }

    fun removeProfilePhoto() {
        val previous = _uiState.value.customization.profilePhotoPath
        ProfilePhotoStorage.deleteProfilePhoto(appContext, previous)
        updateCustomization { it.copy(profilePhotoPath = "") }
        showStatus("Profile photo removed.")
    }

    fun sendTestThreeHourAlert() {
        syncWidgetsAndAlerts()
        val snapshot = VeeryaWidgetStore.readSnapshot(appContext)
        val rotation = listOf(RhythmCategory.HYDRATION, RhythmCategory.STEPS, RhythmCategory.MEAL)
        val idx = VeeryaNotificationManager.readRhythmRotationIndex(appContext) % rotation.size
        val category = rotation[idx]
        VeeryaNotificationManager.saveRhythmRotationIndex(appContext, (idx + 1) % rotation.size)
        val posted = VeeryaNotificationManager.showSmartRhythmCheckIn(
            context = appContext,
            category = category,
            snapshot = snapshot
        )
        showStatus(
            if (posted) "Rhythm check-in sent with quick actions."
            else "Allow notification permission to receive alerts."
        )
    }

    fun sendTestFoodAlert() {
        val today = DateUtils.localDateKey()
        val calories = _uiState.value.foodLogs.filter { it.date == today }.sumOf { it.calories }
        val target = _uiState.value.nutritionGoal?.targetCalories ?: 2200
        val posted = VeeryaNotificationManager.showFoodReminder(appContext, calories, target)
        showStatus(
            if (posted) "Meal alert sent."
            else "Allow notification permission to receive alerts."
        )
    }

    fun sendTestStepAlert() {
        val log = _uiState.value.stepLog
        val posted = VeeryaNotificationManager.showStepReminder(appContext, log.steps, log.target)
        showStatus(
            if (posted) "Step alert sent."
            else "Allow notification permission to receive alerts."
        )
    }

    fun pinHydrationWidget() {
        syncWidgetsAndAlerts()
        val requested = VeeryaWidgetStore.requestPinHydrationWidget(appContext)
        showStatus(
            if (requested) "Confirm on your home screen to pin Veerya Hydration widget."
            else "Long-press your home screen → Widgets → Veerya Hydration to add."
        )
    }

    fun pinPriorityWidget() {
        syncWidgetsAndAlerts()
        val requested = VeeryaWidgetStore.requestPinPriorityWidget(appContext)
        showStatus(
            if (requested) "Confirm on your home screen to pin Veerya Priority Hub widget."
            else "Long-press your home screen → Widgets → Veerya Priority Hub to add."
        )
    }

    fun pinStepsWidget() {
        syncWidgetsAndAlerts()
        val requested = VeeryaWidgetStore.requestPinStepsWidget(appContext)
        showStatus(
            if (requested) "Confirm on your home screen to pin Veerya Steps widget."
            else "Long-press your home screen → Widgets → Veerya Steps to add."
        )
    }

    fun pinFuelWidget() {
        syncWidgetsAndAlerts()
        val requested = VeeryaWidgetStore.requestPinFuelWidget(appContext)
        showStatus(
            if (requested) "Confirm on your home screen to pin Veerya Fuel & Steps widget."
            else "Long-press your home screen → Widgets → Veerya Fuel & Steps to add."
        )
    }

    fun pinChecklistWidget() {
        syncWidgetsAndAlerts()
        val requested = VeeryaWidgetStore.requestPinChecklistWidget(appContext)
        showStatus(
            if (requested) "Confirm on your home screen to pin Veerya Checklist widget."
            else "Long-press your home screen → Widgets → Veerya Checklist to add."
        )
    }

    fun addCustomExercise(item: CustomExerciseItem) {
        if (!_uiState.value.isProEffective) {
            openPaywall("Custom Exercise Builder")
            return
        }
        val cleanName = item.name.trim().take(60)
        if (cleanName.isBlank()) return
        val normalized = item.copy(
            id = item.id.ifBlank { UUID.randomUUID().toString() },
            name = cleanName
        )
        _uiState.update { state ->
            state.copy(
                customExercises = (listOf(normalized) + state.customExercises.filterNot { it.id == normalized.id }).take(60),
                statusBanner = "Added \"$cleanName\" to Exercise Library."
            )
        }
        persistCurrent()
    }

    fun deleteCustomExercise(id: String) {
        _uiState.update { state ->
            state.copy(customExercises = state.customExercises.filterNot { it.id == id })
        }
        persistCurrent()
    }

    fun updateProfileSettings(displayName: String, primaryGoal: String, dailyStepTarget: Int) {
        val safeName = ProfileConstraints.sanitizeDisplayName(displayName)
        val safeGoal = ProfileConstraints.sanitizeGoal(primaryGoal)
        val safeTarget = dailyStepTarget.coerceIn(
            ProfileConstraints.MIN_STEP_TARGET,
            ProfileConstraints.MAX_STEP_TARGET
        )
        _uiState.update { state ->
            val currentProfile = state.userProfile ?: UserProfile(id = activeUserId, uid = activeUserId)
            state.copy(
                userProfile = currentProfile.copy(
                    displayName = safeName,
                    primaryGoal = safeGoal,
                    dailyStepTarget = safeTarget.toLong()
                ),
                stepLog = state.stepLog.copy(target = safeTarget),
                statusBanner = "Profile customization saved."
            )
        }
        persistCurrent()
        if (FirebaseAuth.getInstance().currentUser != null) {
            viewModelScope.launch {
                cloudRepository.updateProfileFields(
                    userId = activeUserId,
                    displayName = safeName,
                    primaryGoal = safeGoal,
                    dailyStepTarget = safeTarget
                )
            }
        }
    }

    fun toggleTask(taskName: String) {
        val prevCount = _uiState.value.completedTasks.size
        var nextCount = prevCount
        _uiState.update { state ->
            val updated = if (taskName in state.completedTasks) {
                state.completedTasks.filterNot { it == taskName }
            } else {
                state.completedTasks + taskName
            }
            nextCount = updated.size
            state.copy(completedTasks = updated)
        }
        persistCurrent()
        if (prevCount < 5 && nextCount >= 5) {
            triggerCelebration(
                title = "All Rituals Done",
                subtitle = "5 / 5 daily anchors complete",
                section = "Home Rituals",
                badge = CelebrationBadge.FLAME
            )
        }
    }

    fun addTodoTask(title: String, note: String = "") {
        val cleanTitle = title.trim().take(120)
        if (cleanTitle.isEmpty()) return
        val cleanNote = note.trim().take(200)
        val task = TodoTask(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            note = cleanNote,
            completed = false,
            createdAtEpochMs = System.currentTimeMillis()
        )
        _uiState.update { state ->
            state.copy(
                todoTasks = listOf(task) + state.todoTasks,
                statusBanner = if (state.todoRemindersEnabled) {
                    "Task added · 2h reminder active"
                } else {
                    "Task added to checklist"
                }
            )
        }
        persistCurrent()
    }

    fun toggleTodoTask(id: String) {
        val stateBefore = _uiState.value
        val target = stateBefore.todoTasks.firstOrNull { it.id == id } ?: return
        val markingComplete = !target.completed
        val today = DateUtils.localDateKey()
        val xpDeltaForTask = when {
            markingComplete && !target.xpAwarded -> WarriorRewardRank.XP_PER_TASK
            !markingComplete && target.xpAwarded -> -WarriorRewardRank.XP_PER_TASK
            else -> 0
        }
        val updatedTasks = stateBefore.todoTasks.map { task ->
            if (task.id == id) {
                task.copy(
                    completed = markingComplete,
                    completedAtEpochMs = if (markingComplete) System.currentTimeMillis() else null,
                    xpAwarded = markingComplete
                )
            } else {
                task
            }
        }
        val remainingPending = updatedTasks.count { !it.completed }
        val clearedAllNow = markingComplete && updatedTasks.isNotEmpty() && remainingPending == 0
        val grantClearBonus = clearedAllNow && stateBefore.lastChecklistClearBonusDate != today
        val clearBonusXp = if (grantClearBonus) WarriorRewardRank.XP_CLEAR_ALL_BONUS else 0
        val totalAwarded = (xpDeltaForTask.coerceAtLeast(0)) + clearBonusXp
        val newTotalXp = (stateBefore.todoXp + xpDeltaForTask + clearBonusXp).coerceAtLeast(0)
        val newRank = WarriorRewardRank.rankForXp(newTotalXp)

        _uiState.update { state ->
            state.copy(
                todoTasks = updatedTasks,
                todoXp = newTotalXp,
                lastChecklistClearBonusDate = if (grantClearBonus) today else state.lastChecklistClearBonusDate
            )
        }
        persistCurrent()

        if (markingComplete && totalAwarded > 0) {
            if (clearedAllNow && EasterEggSeal.CHARYA_STREAK.id !in _uiState.value.discoveredEasterEggs) {
                triggerEasterEggSeal(EasterEggSeal.CHARYA_STREAK)
            }
            if (grantClearBonus) {
                triggerCelebration(
                    title = "All Tasks Conquered · +$totalAwarded XP",
                    subtitle = "Rank: $newRank · $newTotalXp XP total",
                    section = "Checklist Reward",
                    badge = CelebrationBadge.TROPHY
                )
            } else {
                triggerCelebration(
                    title = "Task Complete · +$totalAwarded XP",
                    subtitle = "${target.title} · $newRank ($newTotalXp XP)",
                    section = "Checklist Reward",
                    badge = CelebrationBadge.CHECK
                )
            }
        }
    }

    fun deleteTodoTask(id: String) {
        _uiState.update { state ->
            state.copy(todoTasks = state.todoTasks.filterNot { it.id == id })
        }
        persistCurrent()
    }

    fun restoreTodoTask(task: TodoTask) {
        _uiState.update { state ->
            if (state.todoTasks.any { it.id == task.id }) state
            else state.copy(todoTasks = listOf(task) + state.todoTasks)
        }
        persistCurrent()
    }

    fun setTodoRemindersEnabled(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(
                todoRemindersEnabled = enabled,
                statusBanner = if (enabled) {
                    "2-hour checklist reminders enabled"
                } else {
                    "2-hour checklist reminders paused"
                }
            )
        }
        persistCurrent()
    }

    fun addHabit(
        title: String,
        category: String,
        schedule: HabitSchedule,
        windowMonths: Int = 4,
        reminderEnabled: Boolean = false,
        reminderHour: Int = 9,
        reminderMinute: Int = 0,
        targetDays: Int = 30,
        dailyFocusMinutes: Int = 30,
        completionPlan: String = "",
        day1Tasks: List<String> = emptyList()
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val safeTargetDays = targetDays.coerceIn(1, 365)
        val cleanDay1Items = day1Tasks
            .map { it.trim().take(120) }
            .filter { it.isNotEmpty() }
            .take(15)
            .map { taskText ->
                CharyaChecklistItem(
                    id = UUID.randomUUID().toString(),
                    text = taskText,
                    isDone = false
                )
            }
        val initialPlans = if (cleanDay1Items.isNotEmpty()) {
            listOf(CharyaDayPlan(dayNumber = 1, items = cleanDay1Items))
        } else {
            emptyList()
        }
        val habit = Habit(
            id = UUID.randomUUID().toString(),
            title = clean,
            category = category,
            schedule = schedule,
            completions = emptyList(),
            windowMonths = windowMonths.takeIf { it in setOf(1, 2, 4) } ?: 4,
            reminderEnabled = reminderEnabled,
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            targetDays = safeTargetDays,
            dailyFocusMinutes = dailyFocusMinutes.coerceIn(5, 240),
            completionPlan = completionPlan.trim().take(240),
            currentUnlockedDay = 1,
            dayPlans = initialPlans
        )
        _uiState.update { it.copy(habits = it.habits + habit) }
        VeeryaNotificationManager.syncCharyaReminders(appContext, _uiState.value.habits)
        persistCurrent()
    }

    fun updateHabit(
        id: String,
        title: String,
        category: String,
        schedule: HabitSchedule,
        windowMonths: Int,
        reminderEnabled: Boolean,
        reminderHour: Int,
        reminderMinute: Int,
        targetDays: Int? = null,
        dailyFocusMinutes: Int? = null,
        completionPlan: String? = null
    ) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                habits = state.habits.map { habit ->
                    if (habit.id != id) habit
                    else {
                        val nextTarget = (targetDays ?: habit.safeTargetDays).coerceIn(1, 365)
                        habit.copy(
                            title = clean,
                            category = category,
                            schedule = schedule,
                            windowMonths = windowMonths.takeIf { it in setOf(1, 2, 4) } ?: 4,
                            reminderEnabled = reminderEnabled,
                            reminderHour = reminderHour.coerceIn(0, 23),
                            reminderMinute = reminderMinute.coerceIn(0, 59),
                            targetDays = nextTarget,
                            dailyFocusMinutes = (dailyFocusMinutes ?: habit.safeDailyFocusMinutes).coerceIn(5, 240),
                            completionPlan = (completionPlan ?: habit.completionPlan).trim().take(240),
                            currentUnlockedDay = habit.currentUnlockedDay.coerceIn(1, nextTarget)
                        )
                    }
                }
            )
        }
        VeeryaNotificationManager.syncCharyaReminders(appContext, _uiState.value.habits)
        persistCurrent()
    }

    fun toggleCharyaChecklistItem(habitId: String, dayNumber: Int, itemId: String) {
        val today = DateUtils.localDateKey()
        var blockedFutureDay = false
        _uiState.update { state ->
            state.copy(
                habits = state.habits.map { habit ->
                    if (habit.id != habitId) habit
                    else if (dayNumber > habit.effectiveUnlockedDay(today)) {
                        blockedFutureDay = true
                        habit
                    } else {
                        val existing = habit.planForDay(dayNumber)
                        val updatedPlan = existing.copy(
                            items = existing.items.map { item ->
                                if (item.id == itemId) item.copy(isDone = !item.isDone) else item
                            }
                        )
                        val otherPlans = habit.dayPlans.filterNot { it.dayNumber == dayNumber }
                        habit.copy(
                            dayPlans = (otherPlans + updatedPlan).sortedBy { it.dayNumber }
                        )
                    }
                }
            )
        }
        if (blockedFutureDay) {
            showStatus("Day $dayNumber unlocks tomorrow. You can plan tasks ahead, and check them off tomorrow.")
            return
        }
        persistCurrent()
    }

    fun addCharyaDayTask(habitId: String, dayNumber: Int, text: String) {
        val clean = text.trim().take(120)
        if (clean.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                habits = state.habits.map { habit ->
                    if (habit.id != habitId) habit
                    else {
                        val existing = habit.planForDay(dayNumber)
                        if (existing.items.size >= 20) habit
                        else {
                            val newItem = CharyaChecklistItem(
                                id = UUID.randomUUID().toString(),
                                text = clean,
                                isDone = false
                            )
                            val updatedPlan = existing.copy(items = existing.items + newItem)
                            val otherPlans = habit.dayPlans.filterNot { it.dayNumber == dayNumber }
                            habit.copy(
                                dayPlans = (otherPlans + updatedPlan).sortedBy { it.dayNumber }
                            )
                        }
                    }
                }
            )
        }
        persistCurrent()
    }

    fun deleteCharyaDayTask(habitId: String, dayNumber: Int, itemId: String) {
        _uiState.update { state ->
            state.copy(
                habits = state.habits.map { habit ->
                    if (habit.id != habitId) habit
                    else {
                        val existing = habit.planForDay(dayNumber)
                        val updatedPlan = existing.copy(
                            items = existing.items.filterNot { it.id == itemId }
                        )
                        val otherPlans = habit.dayPlans.filterNot { it.dayNumber == dayNumber }
                        habit.copy(
                            dayPlans = (otherPlans + updatedPlan).sortedBy { it.dayNumber }
                        )
                    }
                }
            )
        }
        persistCurrent()
    }

    fun applyCharyaDayTemplate(habitId: String, dayNumber: Int, tasks: List<String>) {
        val cleaned = tasks.map { it.trim().take(120) }.filter { it.isNotEmpty() }.take(10)
        if (cleaned.isEmpty()) return
        _uiState.update { state ->
            state.copy(
                habits = state.habits.map { habit ->
                    if (habit.id != habitId) habit
                    else {
                        val existing = habit.planForDay(dayNumber)
                        val existingTexts = existing.items.map { it.text.lowercase() }.toSet()
                        val toAppend = cleaned
                            .filter { it.lowercase() !in existingTexts }
                            .map { CharyaChecklistItem(id = UUID.randomUUID().toString(), text = it, isDone = false) }
                        val updatedPlan = existing.copy(items = (existing.items + toAppend).take(20))
                        val otherPlans = habit.dayPlans.filterNot { it.dayNumber == dayNumber }
                        habit.copy(
                            dayPlans = (otherPlans + updatedPlan).sortedBy { it.dayNumber }
                        )
                    }
                }
            )
        }
        persistCurrent()
    }

    fun completeCharyaDay(habitId: String, dayNumber: Int) {
        val today = DateUtils.localDateKey()
        var celebratedTitle: String? = null
        var hasNextDay = false
        var blockedReason: String? = null
        _uiState.update { state ->
            state.copy(
                habits = state.habits.map { habit ->
                    if (habit.id != habitId) habit
                    else if (!habit.canCompleteDay(dayNumber, today)) {
                        blockedReason = if (habit.isDayLockedUntilTomorrow(dayNumber, today) || habit.hasCompletedAnyDayToday(today)) {
                            "Today's Charya is already complete. Day ${(habit.effectiveUnlockedDay(today) + 1).coerceAtMost(habit.safeTargetDays)} unlocks tomorrow."
                        } else {
                            "Complete the current day first before advancing to Day $dayNumber."
                        }
                        habit
                    } else {
                        val existing = habit.planForDay(dayNumber)
                        val completedPlan = existing.copy(
                            items = existing.items.map { it.copy(isDone = true) },
                            isCompleted = true,
                            completedDateKey = today
                        )
                        hasNextDay = dayNumber < habit.safeTargetDays
                        val nextCompletions = if (today in habit.completions) {
                            habit.completions
                        } else {
                            (habit.completions + today).distinct().sorted()
                        }
                        val otherPlans = habit.dayPlans.filterNot { it.dayNumber == dayNumber }
                        celebratedTitle = habit.title
                        habit.copy(
                            completions = nextCompletions,
                            currentUnlockedDay = dayNumber.coerceIn(1, habit.safeTargetDays),
                            dayPlans = (otherPlans + completedPlan).sortedBy { it.dayNumber }
                        )
                    }
                }
            )
        }
        if (blockedReason != null) {
            showStatus(blockedReason!!)
            return
        }
        VeeryaNotificationManager.syncCharyaReminders(appContext, _uiState.value.habits)
        persistCurrent()
        celebratedTitle?.let { title ->
            triggerCelebration(
                title = "Day $dayNumber Complete!",
                subtitle = if (hasNextDay) {
                    "$title · Day ${dayNumber + 1} unlocks tomorrow"
                } else {
                    "$title · Milestone achieved"
                },
                section = "Charya",
                badge = CelebrationBadge.FLAME,
                showShareStoryCta = true
            )
        }
    }

    fun moveHabit(id: String, direction: Int) {
        if (direction == 0) return
        _uiState.update { state ->
            val list = state.habits.toMutableList()
            val idx = list.indexOfFirst { it.id == id }
            if (idx == -1) return@update state
            val targetIdx = (idx + direction).coerceIn(0, list.lastIndex)
            if (targetIdx == idx) return@update state
            val item = list.removeAt(idx)
            list.add(targetIdx, item)
            state.copy(habits = list)
        }
        persistCurrent()
    }

    fun deleteHabit(id: String) {
        _uiState.update { it.copy(habits = it.habits.filterNot { h -> h.id == id }) }
        VeeryaNotificationManager.syncCharyaReminders(appContext, _uiState.value.habits)
        persistCurrent()
    }

    fun restoreHabit(habit: Habit) {
        _uiState.update { state ->
            if (state.habits.any { it.id == habit.id }) state
            else state.copy(habits = state.habits + habit)
        }
        VeeryaNotificationManager.syncCharyaReminders(appContext, _uiState.value.habits)
        persistCurrent()
    }

    fun toggleHabit(id: String) {
        toggleHabitOnDate(id = id, dateKey = DateUtils.localDateKey())
    }

    fun toggleHabitOnDate(id: String, dateKey: String) {
        val today = DateUtils.localDateKey()
        val isToday = dateKey == today
        val todayDow = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1 // 0=Sun..6=Sat
        val beforeHabits = _uiState.value.habits
        val targetBefore = beforeHabits.firstOrNull { it.id == id }
        val wasDoneOnDate = targetBefore != null && dateKey in targetBefore.completions

        var updatedHabits: List<Habit> = beforeHabits
        _uiState.update { state ->
            updatedHabits = state.habits.map { habit ->
                if (habit.id != id) {
                    habit
                } else {
                    val alreadyDone = dateKey in habit.completions
                    val newCompletions = if (alreadyDone) {
                        habit.completions.filterNot { it == dateKey }
                    } else {
                        (habit.completions + dateKey).distinct().sorted()
                    }
                    habit.copy(completions = newCompletions)
                }
            }
            state.copy(habits = updatedHabits)
        }
        persistCurrent()

        if (isToday && !wasDoneOnDate && targetBefore != null) {
            val scheduledToday = updatedHabits.filter { h ->
                h.schedule.isDaily || h.schedule.isWeekly || (h.schedule.isSelectedDays && todayDow in h.schedule.safeDays)
            }
            val allScheduledDoneNow = scheduledToday.isNotEmpty() && scheduledToday.all { today in it.completions }
            if (allScheduledDoneNow) {
                if (EasterEggSeal.CHARYA_STREAK.id !in _uiState.value.discoveredEasterEggs) {
                    triggerEasterEggSeal(EasterEggSeal.CHARYA_STREAK)
                }
                triggerCelebration(
                    title = "Charya Complete",
                    subtitle = "${scheduledToday.size} / ${scheduledToday.size} habits done today",
                    section = "Charya",
                    badge = CelebrationBadge.FLAME,
                    showShareStoryCta = true
                )
            } else if (targetBefore.schedule.isWeekly) {
                val weekDates = DateUtils.currentWeekKeys().toSet()
                val prevWeekCount = targetBefore.completions.count { it in weekDates }
                val nextHabit = updatedHabits.firstOrNull { it.id == id }
                val nextWeekCount = nextHabit?.completions?.count { it in weekDates } ?: prevWeekCount
                val target = targetBefore.schedule.safeTarget
                if (prevWeekCount < target && nextWeekCount >= target) {
                    triggerCelebration(
                        title = "Weekly Target Hit",
                        subtitle = "${targetBefore.title} · $target× this week",
                        section = "Charya",
                        badge = CelebrationBadge.CHECK
                    )
                }
            }
        }
    }

    fun updateBodyWeightKg(weightKg: Double) {
        logBodyWeight(weightKg = weightKg, targetWeightKg = null)
    }

    fun logBodyWeight(weightKg: Double, targetWeightKg: Double? = null) {
        val safeWeight = if (weightKg.isFinite()) {
            weightKg.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG)
        } else {
            return
        }
        val rounded = kotlin.math.round(safeWeight * 10.0) / 10.0
        val roundedTarget = targetWeightKg
            ?.takeIf { it.isFinite() && it in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG }
            ?.let { kotlin.math.round(it * 10.0) / 10.0 }
        val todayKey = DateUtils.localDateKey()
        updateCustomization { cur ->
            val nextHistory = (cur.weightHistory.filterNot { it.dateKey == todayKey } +
                BodyWeightEntry(dateKey = todayKey, weightKg = rounded))
                .sortedBy { it.dateKey }
                .takeLast(120)
            cur.copy(
                bodyWeightKg = rounded,
                targetWeightKg = roundedTarget ?: cur.targetWeightKg,
                weightHistory = nextHistory
            )
        }
        val displayStr = if (rounded % 1.0 == 0.0) rounded.toInt().toString() else rounded.toString()
        showStatus("Logged $displayStr kg")
    }

    fun updateBodyMetrics(
        gender: String,
        ageYears: Int,
        heightCm: Double,
        weightKg: Double
    ) {
        val safeWeight = if (weightKg.isFinite()) {
            weightKg.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG)
        } else {
            _uiState.value.customization.bodyWeightKg
        }
        val roundedWeight = kotlin.math.round(safeWeight * 10.0) / 10.0
        val safeGender = if (gender in AppCustomization.ALLOWED_GENDERS) gender else ""
        val safeAge = if (ageYears in 13..100) ageYears else 0
        val safeHeight = if (heightCm.isFinite() && heightCm in 100.0..250.0) {
            kotlin.math.round(heightCm * 10.0) / 10.0
        } else {
            0.0
        }
        updateCustomization {
            it.copy(
                gender = safeGender,
                ageYears = safeAge,
                heightCm = safeHeight,
                bodyWeightKg = roundedWeight
            )
        }
        showStatus("Body profile saved")
    }

    fun addWorkout(
        exercise: String,
        sets: Int,
        reps: Int,
        weight: Double,
        discipline: String = _uiState.value.trainingProfile.discipline,
        holdSeconds: Int = 0,
        completedAllSets: Boolean = false,
        durationMinutes: Int = 0,
        activityCategory: String = WorkoutActivityCategory.STRENGTH
    ): Boolean {
        val clean = exercise.trim()
        if (clean.isEmpty()) return false
        val stateBefore = _uiState.value
        val currentIndex = TrainingIntelligence.buildExerciseRecordIndex(stateBefore.workouts)
        val safeWeight = if (weight.isFinite()) weight.coerceIn(0.0, 2000.0) else 0.0
        val safeSets = sets.coerceIn(
            WorkoutConstraints.MIN_SETS_PER_EXERCISE,
            WorkoutConstraints.MAX_SETS_PER_EXERCISE
        )
        val safeReps = reps.coerceIn(1, 500)
        val safeHold = holdSeconds.coerceIn(0, 7200)
        val safeCategory = if (activityCategory in WorkoutActivityCategory.ALL) {
            activityCategory
        } else {
            WorkoutActivityCategory.STRENGTH
        }
        val beatPr = safeCategory == WorkoutActivityCategory.STRENGTH && TrainingIntelligence.isNewPr(
            exerciseName = clean,
            weightKg = safeWeight,
            reps = safeReps,
            holdSeconds = safeHold,
            index = currentIndex
        )
        val resolvedDiscipline = if (discipline in TrainingDiscipline.MODES) {
            discipline
        } else {
            TrainingIntelligence.inferDiscipline(
                WorkoutLog("", DateUtils.localDateKey(), clean, safeSets, safeReps, safeWeight, "", safeHold)
            )
        }
        val effectiveDuration = TrainingIntelligence.estimateWorkoutDurationMinutes(
            sets = safeSets,
            holdSeconds = safeHold,
            explicitDurationMinutes = durationMinutes,
            activityCategory = safeCategory
        )
        val burnedKcal = TrainingIntelligence.calculateWorkoutCaloriesBurned(
            bodyWeightKg = stateBefore.customization.bodyWeightKg,
            durationMinutes = effectiveDuration,
            sets = safeSets,
            activityCategory = safeCategory,
            discipline = resolvedDiscipline
        )
        val workout = WorkoutLog(
            id = UUID.randomUUID().toString(),
            date = DateUtils.localDateKey(),
            exercise = clean,
            sets = safeSets,
            reps = safeReps,
            weight = safeWeight,
            discipline = resolvedDiscipline,
            holdSeconds = safeHold,
            durationMinutes = effectiveDuration,
            activityCategory = safeCategory,
            caloriesBurned = burnedKcal
        )
        _uiState.update { state ->
            state.copy(
                workouts = listOf(workout) + state.workouts,
                statusBanner = if (beatPr) "New Personal Record on $clean!" else state.statusBanner
            )
        }
        persistCurrent()
        if (beatPr) {
            triggerCelebration(
                title = "New Personal Record",
                subtitle = clean,
                section = "Train PR",
                badge = CelebrationBadge.TROPHY
            )
        } else if (completedAllSets) {
            val detail = if (safeHold > 0) "${workout.sets} × ${safeHold}s" else "${workout.sets} × $safeReps"
            triggerCelebration(
                title = "All Sets Complete",
                subtitle = "$clean · $detail",
                section = "Train",
                badge = CelebrationBadge.WORKOUT
            )
        }
        return beatPr
    }

    fun deleteWorkout(id: String) {
        _uiState.update { it.copy(workouts = it.workouts.filterNot { w -> w.id == id }) }
        persistCurrent()
    }

    fun restoreWorkout(log: WorkoutLog) {
        _uiState.update { state ->
            if (state.workouts.any { it.id == log.id }) state
            else state.copy(workouts = listOf(log) + state.workouts)
        }
        persistCurrent()
    }

    fun completeTrainingOnboarding(draftProfile: TrainingProfile) {
        val immediatePlan = TrainingIntelligence.buildDeterministicWeeklySplit(draftProfile)
        _uiState.update {
            it.copy(
                trainingProfile = immediatePlan,
                isGeneratingSplitPlan = true
            )
        }
        persistCurrent()

        viewModelScope.launch {
            try {
                val aiRefined = aiService.generatePersonalizedWeeklySplit(draftProfile)
                _uiState.update {
                    it.copy(
                        trainingProfile = aiRefined.copy(
                            lastCompletedSplitDay = it.trainingProfile.lastCompletedSplitDay
                        ),
                        isGeneratingSplitPlan = false,
                        statusBanner = "Personalized ${aiRefined.discipline} split ready."
                    )
                }
                persistCurrent()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Using deterministic weekly split fallback: ${e.message}")
                }
                _uiState.update {
                    it.copy(
                        isGeneratingSplitPlan = false,
                        statusBanner = "Your ${immediatePlan.discipline} split is ready."
                    )
                }
            }
        }
    }

    fun switchTrainingDiscipline(newDiscipline: String) {
        if (newDiscipline !in TrainingDiscipline.MODES) return
        val current = _uiState.value.trainingProfile
        if (current.discipline == newDiscipline && current.weeklySplit.isNotEmpty()) return
        val updatedDraft = current.copy(
            discipline = newDiscipline,
            onboardingCompleted = true
        )
        val rebuilt = TrainingIntelligence.buildDeterministicWeeklySplit(updatedDraft)
        _uiState.update {
            it.copy(
                trainingProfile = rebuilt,
                statusBanner = "Switched to $newDiscipline mode."
            )
        }
        persistCurrent()
    }

    fun updateVariationsPerSession(count: Int) {
        val clamped = count.coerceIn(3, 8)
        val current = _uiState.value.trainingProfile
        if (current.variationsPerSession == clamped) return
        val updatedDraft = current.copy(variationsPerSession = clamped)
        val updatedProfile = if (current.weeklySplit.isNotEmpty()) {
            TrainingIntelligence.buildDeterministicWeeklySplit(updatedDraft).copy(
                lastCompletedSplitDay = current.lastCompletedSplitDay,
                lastCompletedSplitDate = current.lastCompletedSplitDate,
                completedSplitDayIndexToday = current.completedSplitDayIndexToday,
                bonusUnlockedDate = current.bonusUnlockedDate
            )
        } else {
            updatedDraft
        }
        _uiState.update {
            it.copy(
                trainingProfile = updatedProfile,
                statusBanner = "$clamped variations per session."
            )
        }
        persistCurrent()
    }

    fun logCustomWorkoutActivity(
        name: String,
        category: String,
        sets: Int,
        reps: Int,
        weightKg: Double,
        durationMinutes: Int,
        saveForReuse: Boolean
    ) {
        val clean = name.trim().take(60)
        if (clean.isEmpty()) return
        val stateBefore = _uiState.value
        val safeCategory = if (category in WorkoutActivityCategory.ALL) category else WorkoutActivityCategory.SPORTS_CUSTOM
        val isTimedCardioOnly = safeCategory != WorkoutActivityCategory.STRENGTH && sets <= 0
        val safeSets = if (isTimedCardioOnly) {
            0
        } else {
            sets.coerceIn(WorkoutConstraints.MIN_SETS_PER_EXERCISE, WorkoutConstraints.MAX_SETS_PER_EXERCISE)
        }
        val safeReps = if (isTimedCardioOnly) 0 else reps.coerceIn(1, 500)
        val safeWeight = if (weightKg.isFinite()) weightKg.coerceIn(0.0, 2000.0) else 0.0
        val effectiveDuration = TrainingIntelligence.estimateWorkoutDurationMinutes(
            sets = safeSets.coerceAtLeast(1),
            explicitDurationMinutes = durationMinutes,
            activityCategory = safeCategory
        )
        val discipline = when (safeCategory) {
            WorkoutActivityCategory.STRENGTH -> stateBefore.trainingProfile.discipline
            else -> TrainingDiscipline.CALISTHENICS
        }
        val burnedKcal = TrainingIntelligence.calculateWorkoutCaloriesBurned(
            bodyWeightKg = stateBefore.customization.bodyWeightKg,
            durationMinutes = effectiveDuration,
            sets = safeSets,
            activityCategory = safeCategory,
            discipline = discipline
        )
        val today = DateUtils.localDateKey()
        val workoutLog = WorkoutLog(
            id = UUID.randomUUID().toString(),
            date = today,
            exercise = clean,
            sets = safeSets,
            reps = safeReps,
            weight = safeWeight,
            discipline = discipline,
            holdSeconds = 0,
            durationMinutes = effectiveDuration,
            activityCategory = safeCategory,
            caloriesBurned = burnedKcal
        )
        val optionalTemplate = if (saveForReuse) {
            CustomExerciseItem(
                id = UUID.randomUUID().toString(),
                name = clean,
                discipline = discipline,
                primaryMuscle = if (safeCategory == WorkoutActivityCategory.STRENGTH) "Full Body" else "Cardio",
                equipmentType = if (safeWeight > 0.0) "Free Weights" else "Bodyweight",
                defaultSets = safeSets.coerceIn(
                    WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                    WorkoutConstraints.MAX_SETS_PER_EXERCISE
                ),
                defaultReps = safeReps.coerceIn(1, 100),
                defaultWeightKg = safeWeight
            )
        } else null

        _uiState.update { state ->
            val updatedCustom = if (optionalTemplate != null &&
                state.customExercises.none { it.name.equals(clean, ignoreCase = true) }
            ) {
                listOf(optionalTemplate) + state.customExercises
            } else {
                state.customExercises
            }
            state.copy(
                workouts = listOf(workoutLog) + state.workouts,
                customExercises = updatedCustom,
                statusBanner = "Logged $clean · ~$burnedKcal kcal burned."
            )
        }
        persistCurrent()
    }

    fun finishWorkoutSession(sessionTitle: String? = null, advanceSplitDay: Boolean = false) {
        val stateBefore = _uiState.value
        val today = DateUtils.localDateKey()
        val bw = stateBefore.customization.bodyWeightKg
        val todayLogged = stateBefore.workouts.filter { it.date == today }

        val activeDay = TrainingIntelligence.nextScheduledSplitDay(stateBefore.trainingProfile)
        val resolvedTitle = sessionTitle?.takeIf { it.isNotBlank() }
            ?: activeDay?.dayTitle
            ?: "Training Session"

        val entriesForSummary = if (advanceSplitDay && activeDay != null && activeDay.exercises.isNotEmpty()) {
            // Log any split exercises not already logged today so a morning custom activity never skips split credit
            val loggedNamesLower = todayLogged.map { it.exercise.trim().lowercase() }.toSet()
            val missingSplitExercises = activeDay.exercises.filter { ex ->
                ex.name.trim().lowercase() !in loggedNamesLower
            }
            val generatedLogs = missingSplitExercises.map { ex ->
                val clampedSets = ex.sets.coerceIn(
                    WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                    WorkoutConstraints.MAX_SETS_PER_EXERCISE
                )
                val duration = TrainingIntelligence.estimateWorkoutDurationMinutes(
                    sets = clampedSets,
                    holdSeconds = ex.holdSeconds,
                    activityCategory = WorkoutActivityCategory.STRENGTH
                )
                val kcal = TrainingIntelligence.calculateWorkoutCaloriesBurned(
                    bodyWeightKg = bw,
                    durationMinutes = duration,
                    sets = clampedSets,
                    activityCategory = WorkoutActivityCategory.STRENGTH,
                    discipline = activeDay.discipline
                )
                WorkoutLog(
                    id = UUID.randomUUID().toString(),
                    date = today,
                    exercise = ex.name,
                    sets = clampedSets,
                    reps = ex.reps.coerceAtLeast(1),
                    weight = 0.0,
                    discipline = activeDay.discipline,
                    holdSeconds = ex.holdSeconds.coerceAtLeast(0),
                    durationMinutes = duration,
                    activityCategory = WorkoutActivityCategory.STRENGTH,
                    caloriesBurned = kcal
                )
            }
            if (generatedLogs.isNotEmpty()) {
                _uiState.update { state ->
                    state.copy(workouts = generatedLogs + state.workouts)
                }
            }
            generatedLogs + todayLogged
        } else {
            todayLogged
        }

        if (advanceSplitDay) {
            _uiState.update { state ->
                val count = state.trainingProfile.weeklySplit.size.coerceAtLeast(1)
                val completedIndex = state.trainingProfile.displayedSplitDayIndex(today)
                val nextCompleted = (completedIndex + 1) % count
                state.copy(
                    trainingProfile = state.trainingProfile.copy(
                        lastCompletedSplitDay = nextCompleted,
                        lastCompletedSplitDate = today,
                        completedSplitDayIndexToday = completedIndex,
                        bonusUnlockedDate = ""
                    )
                )
            }
        }

        if (entriesForSummary.isEmpty()) {
            showStatus("Log at least one exercise or custom workout to view your Session Summary.")
            return
        }

        val summary = TrainingIntelligence.buildSessionSummary(
            sessionTitle = resolvedTitle,
            entries = entriesForSummary,
            bodyWeightKg = bw
        )
        _uiState.update { state ->
            state.copy(
                activeWorkoutSessionSummary = summary,
                activeGuidedWorkout = null,
                statusBanner = "Session complete · ${summary.totalCaloriesBurned} kcal burned synced to Fuel."
            )
        }
        persistCurrent()
    }

    fun unlockBonusSplitSessionToday(startGuidedImmediately: Boolean = false) {
        val today = DateUtils.localDateKey()
        _uiState.update { state ->
            state.copy(
                trainingProfile = state.trainingProfile.copy(
                    bonusUnlockedDate = today
                )
            )
        }
        persistCurrent()
        if (startGuidedImmediately) {
            val nextDay = TrainingIntelligence.nextScheduledSplitDay(_uiState.value.trainingProfile, today)
            if (nextDay != null && nextDay.exercises.isNotEmpty()) {
                startGuidedWorkoutSession(
                    dayTitle = nextDay.dayTitle,
                    dayNumber = nextDay.dayNumber,
                    discipline = nextDay.discipline,
                    exercises = nextDay.exercises,
                    isSplitDaySession = true
                )
            }
        }
    }

    fun startGuidedWorkoutSession(
        dayTitle: String,
        dayNumber: Int,
        discipline: String,
        exercises: List<SplitExerciseItem>,
        startIndex: Int = 0,
        isSplitDaySession: Boolean = true
    ) {
        if (exercises.isEmpty()) return
        val today = DateUtils.localDateKey()
        val todayLoggedKeys = _uiState.value.workouts
            .filter { it.date == today }
            .map { TrainingIntelligence.normalizeExerciseKey(it.exercise) }
            .toSet()

        val initialCompletedMap = mutableMapOf<Int, Set<Int>>()
        val initialLoggedIndices = mutableSetOf<Int>()
        exercises.forEachIndexed { idx, ex ->
            if (TrainingIntelligence.normalizeExerciseKey(ex.name) in todayLoggedKeys) {
                val sets = ex.sets.coerceIn(
                    WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                    WorkoutConstraints.MAX_SETS_PER_EXERCISE
                )
                initialCompletedMap[idx] = (0 until sets).toSet()
                initialLoggedIndices.add(idx)
            }
        }
        val firstOpenIndex = startIndex.coerceIn(0, exercises.lastIndex).let { requested ->
            if (requested !in initialLoggedIndices) requested
            else exercises.indices.firstOrNull { it !in initialLoggedIndices } ?: requested
        }

        _uiState.update { state ->
            state.copy(
                activeGuidedWorkout = ActiveGuidedWorkoutState(
                    dayTitle = dayTitle,
                    dayNumber = dayNumber,
                    discipline = discipline,
                    exercises = exercises,
                    currentExerciseIndex = firstOpenIndex,
                    currentSetIndex = 0,
                    completedSetsByExercise = initialCompletedMap,
                    loggedExerciseIndices = initialLoggedIndices,
                    startedAtEpochMs = System.currentTimeMillis(),
                    restEndEpochMs = 0L,
                    restTotalSeconds = exercises[firstOpenIndex].restSeconds.coerceIn(15, 240),
                    pendingNextExerciseIndex = firstOpenIndex,
                    pendingNextSetIndex = 0,
                    isSplitDaySession = isSplitDaySession,
                    isMinimized = false
                )
            )
        }
    }

    fun completeActiveWorkoutSet(
        reps: Int,
        weightKg: Double,
        holdSeconds: Int
    ) {
        val current = _uiState.value.activeGuidedWorkout ?: return
        val exIndex = current.currentExerciseIndex
        val ex = current.exercises.getOrNull(exIndex) ?: return
        val totalSetsForEx = ex.sets.coerceIn(
            WorkoutConstraints.MIN_SETS_PER_EXERCISE,
            WorkoutConstraints.MAX_SETS_PER_EXERCISE
        )
        val existingDone = current.completedSetsByExercise[exIndex].orEmpty()
        val setToMark = current.currentSetIndex.coerceIn(0, totalSetsForEx - 1)
        val updatedDone = existingDone + setToMark
        val updatedCompletedMap = current.completedSetsByExercise + (exIndex to updatedDone)
        var updatedLoggedIndices = current.loggedExerciseIndices

        val allSetsForCurrentDone = updatedDone.size >= totalSetsForEx
        if (allSetsForCurrentDone && exIndex !in updatedLoggedIndices) {
            addWorkout(
                exercise = ex.name,
                sets = totalSetsForEx,
                reps = reps.coerceAtLeast(1),
                weight = weightKg.coerceAtLeast(0.0),
                discipline = current.discipline,
                holdSeconds = holdSeconds.coerceAtLeast(0),
                completedAllSets = false
            )
            updatedLoggedIndices = updatedLoggedIndices + exIndex
        }

        // Determine next set or next exercise in the continuous flow
        if (!allSetsForCurrentDone) {
            val nextSet = (0 until totalSetsForEx).firstOrNull { it !in updatedDone } ?: (totalSetsForEx - 1)
            val restSec = ex.restSeconds.coerceIn(15, 240)
            _uiState.update { state ->
                state.copy(
                    activeGuidedWorkout = current.copy(
                        completedSetsByExercise = updatedCompletedMap,
                        loggedExerciseIndices = updatedLoggedIndices,
                        restTotalSeconds = restSec,
                        restEndEpochMs = System.currentTimeMillis() + restSec * 1000L,
                        pendingNextExerciseIndex = exIndex,
                        pendingNextSetIndex = nextSet
                    )
                )
            }
        } else {
            val nextExerciseIndex = current.exercises.indices.firstOrNull { idx ->
                idx > exIndex && idx !in updatedLoggedIndices
            } ?: current.exercises.indices.firstOrNull { idx ->
                idx !in updatedLoggedIndices
            }

            if (nextExerciseIndex != null) {
                val restSec = ex.restSeconds.coerceIn(20, 240)
                _uiState.update { state ->
                    state.copy(
                        activeGuidedWorkout = current.copy(
                            completedSetsByExercise = updatedCompletedMap,
                            loggedExerciseIndices = updatedLoggedIndices,
                            restTotalSeconds = restSec,
                            restEndEpochMs = System.currentTimeMillis() + restSec * 1000L,
                            pendingNextExerciseIndex = nextExerciseIndex,
                            pendingNextSetIndex = 0
                        )
                    )
                }
            } else {
                // Entire workout day is complete! Lock today's split day and display Frosted Glass celebration summary.
                _uiState.update { state -> state.copy(activeGuidedWorkout = null) }
                finishWorkoutSession(
                    sessionTitle = current.dayTitle,
                    advanceSplitDay = current.isSplitDaySession
                )
            }
        }
    }

    fun advanceActiveWorkoutAfterRest() {
        _uiState.update { state ->
            val current = state.activeGuidedWorkout ?: return@update state
            val nextExIdx = current.pendingNextExerciseIndex.coerceIn(0, current.exercises.lastIndex)
            val nextExSets = current.exercises[nextExIdx].sets.coerceIn(
                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                WorkoutConstraints.MAX_SETS_PER_EXERCISE
            )
            val nextSetIdx = current.pendingNextSetIndex.coerceIn(0, nextExSets - 1)
            state.copy(
                activeGuidedWorkout = current.copy(
                    currentExerciseIndex = nextExIdx,
                    currentSetIndex = nextSetIdx,
                    restEndEpochMs = 0L
                )
            )
        }
    }

    fun skipActiveWorkoutRest() {
        advanceActiveWorkoutAfterRest()
    }

    fun extendActiveWorkoutRest(extraSeconds: Int = 15) {
        _uiState.update { state ->
            val current = state.activeGuidedWorkout ?: return@update state
            val now = System.currentTimeMillis()
            val base = maxOf(now, current.restEndEpochMs)
            val addedMs = extraSeconds * 1000L
            state.copy(
                activeGuidedWorkout = current.copy(
                    restEndEpochMs = base + addedMs,
                    restTotalSeconds = (current.restTotalSeconds + extraSeconds).coerceAtMost(360)
                )
            )
        }
    }

    fun jumpToActiveWorkoutExercise(index: Int) {
        _uiState.update { state ->
            val current = state.activeGuidedWorkout ?: return@update state
            val targetIdx = index.coerceIn(0, current.exercises.lastIndex)
            val targetSets = current.exercises[targetIdx].sets.coerceIn(
                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                WorkoutConstraints.MAX_SETS_PER_EXERCISE
            )
            val doneSet = current.completedSetsByExercise[targetIdx].orEmpty()
            val nextSet = (0 until targetSets).firstOrNull { it !in doneSet } ?: 0
            state.copy(
                activeGuidedWorkout = current.copy(
                    currentExerciseIndex = targetIdx,
                    currentSetIndex = nextSet,
                    pendingNextExerciseIndex = targetIdx,
                    pendingNextSetIndex = nextSet,
                    restEndEpochMs = 0L,
                    isMinimized = false
                )
            )
        }
    }

    fun setActiveWorkoutMinimized(minimized: Boolean) {
        _uiState.update { state ->
            val current = state.activeGuidedWorkout ?: return@update state
            state.copy(activeGuidedWorkout = current.copy(isMinimized = minimized))
        }
    }

    // ------------------------------------------------------------------------
    // Train Module v2: KG/LBS Toggle, Custom Split Builder & Crash-Safe Active Session
    // ------------------------------------------------------------------------

    fun setWeightUnit(unit: String) {
        val normalized = if (unit.equals("lbs", ignoreCase = true)) "lbs" else "kg"
        updateCustomization { it.copy(weightUnit = normalized) }
    }

    fun saveCustomWorkoutSplit(split: CustomWorkoutSplit) {
        val cleanName = split.name.trim().take(48)
        if (cleanName.isEmpty() || split.exercises.isEmpty()) return
        val normalized = split.copy(
            id = split.id.ifBlank { UUID.randomUUID().toString() },
            name = cleanName,
            focusLabel = split.focusLabel.trim().ifBlank { "Custom" }.take(24)
        )
        _uiState.update { state ->
            val exists = state.customSplits.any { it.id == normalized.id }
            val nextList = if (exists) {
                state.customSplits.map { if (it.id == normalized.id) normalized else it }
            } else {
                listOf(normalized) + state.customSplits
            }
            state.copy(customSplits = nextList.take(30))
        }
        persistCurrent()
        showStatus("Saved split: $cleanName")
    }

    fun deleteCustomWorkoutSplit(id: String) {
        _uiState.update { state ->
            state.copy(customSplits = state.customSplits.filterNot { it.id == id })
        }
        persistCurrent()
    }

    fun startNewActiveSession(
        title: String,
        splitType: String,
        exercises: List<CuratedExercise>
    ) {
        if (exercises.isEmpty()) return
        val state = _uiState.value
        val unit = state.customization.weightUnit
        val history = state.workouts

        val exerciseDrafts = exercises.map { ex ->
            val target = ProgressionEngine.computeDoubleProgressionTarget(
                exercise = ex,
                displayName = ex.name,
                history = history,
                unit = unit
            )
            // Always initialize with 5 sets for the Optional 5-Set Execution Zone (3-5 optimal)
            val sets = (1..5).map { setNum ->
                ActiveSetLogDraft(
                    setNumber = setNum,
                    weightKg = target.suggestedWeightKg,
                    reps = target.suggestedReps,
                    completed = false,
                    isPr = false,
                    estimated1RmKg = ProgressionEngine.estimatedOneRepMaxKg(target.suggestedWeightKg, target.suggestedReps)
                )
            }
            ActiveSessionExerciseDraft(
                slotId = UUID.randomUUID().toString(),
                baseExerciseId = ex.id,
                displayName = ex.name,
                primaryMuscleKey = ex.primaryMuscle.name,
                secondaryMuscleKeys = ex.secondaryMuscles.map { it.name },
                isCompound = ex.isCompound,
                metValue = ex.metValue,
                minReps = ex.minReps,
                maxReps = ex.maxReps,
                restSeconds = 90,
                sets = sets
            )
        }

        val draft = ActiveSessionDraft(
            sessionId = UUID.randomUUID().toString(),
            title = title.trim().ifBlank { "Training Session" }.take(48),
            splitType = splitType.ifBlank { "Auto" },
            startedAtEpochMs = System.currentTimeMillis(),
            restEndEpochMs = 0L,
            restDurationSec = 90,
            exercises = exerciseDrafts
        )
        _uiState.update { it.copy(activeSessionDraft = draft, completedSessionSummary = null) }
        persistCurrent()
    }

    fun startActiveSessionFromCustomSplit(split: CustomWorkoutSplit) {
        val state = _uiState.value
        val unit = state.customization.weightUnit
        val history = state.workouts

        val exerciseDrafts = split.exercises.mapNotNull { item ->
            val curated = TrainCatalog36.byId(item.exerciseId) ?: TrainCatalog36.findByName(item.name)
            val displayName = item.name.ifBlank { curated?.name ?: return@mapNotNull null }
            val target = if (curated != null) {
                ProgressionEngine.computeDoubleProgressionTarget(curated, displayName, history, unit)
            } else null
            val initialWeightKg = target?.suggestedWeightKg ?: curated?.defaultWeightKg ?: 20.0
            val initialReps = target?.suggestedReps ?: item.minReps
            val setCount = item.sets.coerceIn(3, 8).coerceAtLeast(5)
            ActiveSessionExerciseDraft(
                slotId = UUID.randomUUID().toString(),
                baseExerciseId = curated?.id ?: item.exerciseId,
                displayName = displayName,
                primaryMuscleKey = curated?.primaryMuscle?.name ?: item.primaryMuscleKey,
                secondaryMuscleKeys = curated?.secondaryMuscles?.map { it.name }.orEmpty(),
                isCompound = curated?.isCompound ?: true,
                metValue = curated?.metValue ?: 5.5,
                minReps = item.minReps,
                maxReps = item.maxReps,
                restSeconds = item.restSeconds.coerceIn(30, 240),
                sets = (1..setCount).map { setNum ->
                    ActiveSetLogDraft(
                        setNumber = setNum,
                        weightKg = initialWeightKg,
                        reps = initialReps,
                        completed = false,
                        isPr = false,
                        estimated1RmKg = ProgressionEngine.estimatedOneRepMaxKg(initialWeightKg, initialReps)
                    )
                }
            )
        }
        if (exerciseDrafts.isEmpty()) return
        val draft = ActiveSessionDraft(
            sessionId = UUID.randomUUID().toString(),
            title = split.name,
            splitType = split.focusLabel,
            startedAtEpochMs = System.currentTimeMillis(),
            restEndEpochMs = 0L,
            restDurationSec = 90,
            exercises = exerciseDrafts
        )
        _uiState.update { it.copy(activeSessionDraft = draft, completedSessionSummary = null) }
        persistCurrent()
    }

    fun updateDraftSetValues(slotId: String, setNumber: Int, weightKg: Double, reps: Int) {
        val safeWeight = if (weightKg.isFinite()) weightKg.coerceIn(0.0, 1000.0) else 0.0
        val safeReps = reps.coerceIn(1, 200)
        val history = _uiState.value.workouts
        _uiState.update { state ->
            val draft = state.activeSessionDraft ?: return@update state
            val updatedExercises = draft.exercises.map { ex ->
                if (ex.slotId != slotId) ex
                else {
                    val priorBest = ex.sets
                        .filter { it.completed && it.setNumber != setNumber }
                        .maxOfOrNull { it.estimated1RmKg } ?: 0.0
                    ex.copy(
                        sets = ex.sets.map { set ->
                            if (set.setNumber != setNumber) set
                            else {
                                val est1Rm = ProgressionEngine.estimatedOneRepMaxKg(safeWeight, safeReps)
                                val isPr = set.completed && ProgressionEngine.isNewPersonalRecord(
                                    exerciseName = ex.displayName,
                                    weightKg = safeWeight,
                                    reps = safeReps,
                                    history = history,
                                    sessionPriorBest1RmKg = priorBest
                                )
                                set.copy(
                                    weightKg = safeWeight,
                                    reps = safeReps,
                                    estimated1RmKg = est1Rm,
                                    isPr = isPr
                                )
                            }
                        }
                    )
                }
            }
            state.copy(activeSessionDraft = draft.copy(exercises = updatedExercises))
        }
        persistCurrent()
    }

    fun swipeCompleteDraftSet(slotId: String, setNumber: Int) {
        val state = _uiState.value
        val draft = state.activeSessionDraft ?: return
        val history = state.workouts
        var completedExerciseName = ""
        var restSecToStart = 90

        val updatedExercises = draft.exercises.map { ex ->
            if (ex.slotId != slotId) ex
            else {
                completedExerciseName = ex.displayName
                restSecToStart = ex.restSeconds.coerceIn(30, 240)
                val priorBest = ex.sets
                    .filter { it.completed && it.setNumber != setNumber }
                    .maxOfOrNull { it.estimated1RmKg } ?: 0.0
                ex.copy(
                    sets = ex.sets.map { set ->
                        if (set.setNumber != setNumber) set
                        else {
                            val est1Rm = ProgressionEngine.estimatedOneRepMaxKg(set.weightKg, set.reps)
                            val isPr = ProgressionEngine.isNewPersonalRecord(
                                exerciseName = ex.displayName,
                                weightKg = set.weightKg,
                                reps = set.reps,
                                history = history,
                                sessionPriorBest1RmKg = priorBest
                            )
                            set.copy(
                                completed = true,
                                estimated1RmKg = est1Rm,
                                isPr = isPr
                            )
                        }
                    }
                )
            }
        }

        val restEnd = System.currentTimeMillis() + restSecToStart * 1000L
        val updatedDraft = draft.copy(
            exercises = updatedExercises,
            restEndEpochMs = restEnd,
            restDurationSec = restSecToStart
        )
        _uiState.update { it.copy(activeSessionDraft = updatedDraft) }
        persistCurrent()

        if (completedExerciseName.isNotBlank()) {
            RestTimerNotifier.showRestCountdown(
                context = appContext,
                exerciseName = completedExerciseName,
                endEpochMs = restEnd
            )
        }
    }

    fun uncompleteDraftSet(slotId: String, setNumber: Int) {
        _uiState.update { state ->
            val draft = state.activeSessionDraft ?: return@update state
            val updated = draft.exercises.map { ex ->
                if (ex.slotId != slotId) ex
                else ex.copy(
                    sets = ex.sets.map { s ->
                        if (s.setNumber == setNumber) s.copy(completed = false, isPr = false) else s
                    }
                )
            }
            state.copy(activeSessionDraft = draft.copy(exercises = updated))
        }
        persistCurrent()
    }

    fun addExtraSetToDraftExercise(slotId: String) {
        _uiState.update { state ->
            val draft = state.activeSessionDraft ?: return@update state
            val updated = draft.exercises.map { ex ->
                if (ex.slotId != slotId || ex.sets.size >= 8) ex
                else {
                    val last = ex.sets.lastOrNull()
                    val nextNum = (last?.setNumber ?: ex.sets.size) + 1
                    ex.copy(
                        sets = ex.sets + ActiveSetLogDraft(
                            setNumber = nextNum,
                            weightKg = last?.weightKg ?: 20.0,
                            reps = last?.reps ?: ex.minReps,
                            completed = false,
                            isPr = false,
                            estimated1RmKg = last?.estimated1RmKg ?: 0.0
                        )
                    )
                }
            }
            state.copy(activeSessionDraft = draft.copy(exercises = updated))
        }
        persistCurrent()
    }

    /**
     * In-Session Only Variation Swapper:
     * Updates the exercise displayName strictly inside the live ActiveSessionDraft
     * without mutating any saved CustomWorkoutSplit or template.
     */
    fun swapDraftExerciseVariation(slotId: String, newVariationName: String) {
        val clean = newVariationName.trim().take(60)
        if (clean.isEmpty()) return
        val state = _uiState.value
        val unit = state.customization.weightUnit
        val history = state.workouts

        _uiState.update { s ->
            val draft = s.activeSessionDraft ?: return@update s
            val updated = draft.exercises.map { ex ->
                if (ex.slotId != slotId) ex
                else {
                    val curated = TrainCatalog36.byId(ex.baseExerciseId) ?: TrainCatalog36.findByName(clean)
                    val target = if (curated != null) {
                        ProgressionEngine.computeDoubleProgressionTarget(curated, clean, history, unit)
                    } else null
                    ex.copy(
                        displayName = clean,
                        sets = ex.sets.map { set ->
                            if (set.completed) set
                            else set.copy(
                                weightKg = target?.suggestedWeightKg ?: set.weightKg,
                                reps = target?.suggestedReps ?: set.reps
                            )
                        }
                    )
                }
            }
            s.copy(activeSessionDraft = draft.copy(exercises = updated))
        }
        persistCurrent()
    }

    fun adjustDraftRestSeconds(deltaSec: Int) {
        val draft = _uiState.value.activeSessionDraft ?: return
        val now = System.currentTimeMillis()
        val base = maxOf(now, draft.restEndEpochMs)
        val nextEnd = (base + deltaSec * 1000L).coerceAtLeast(now)
        val nextDuration = ((nextEnd - now) / 1000L).toInt().coerceIn(0, 360)
        _uiState.update { state ->
            state.copy(
                activeSessionDraft = draft.copy(
                    restEndEpochMs = if (nextDuration > 0) nextEnd else 0L,
                    restDurationSec = maxOf(draft.restDurationSec, nextDuration)
                )
            )
        }
        persistCurrent()
        if (nextDuration > 0) {
            val activeExName = draft.exercises.firstOrNull { ex -> ex.sets.any { !it.completed } }?.displayName
                ?: draft.title
            RestTimerNotifier.showRestCountdown(appContext, activeExName, nextEnd)
        } else {
            RestTimerNotifier.cancel(appContext)
        }
    }

    fun skipDraftRest() {
        _uiState.update { state ->
            val draft = state.activeSessionDraft ?: return@update state
            state.copy(activeSessionDraft = draft.copy(restEndEpochMs = 0L))
        }
        RestTimerNotifier.cancel(appContext)
        persistCurrent()
    }

    fun discardActiveSessionDraft() {
        RestTimerNotifier.cancel(appContext)
        _uiState.update { it.copy(activeSessionDraft = null) }
        persistCurrent()
    }

    /**
     * Completes the live ActiveSessionDraft:
     * 1. Logs every exercise with >= 1 completed set into WorkoutLog (normalized in kg).
     * 2. Calculates MET-based calories burned and syncs directly into Fuel & Unified Heatmap.
     * 3. Clears activeSessionDraft, cancels lock-screen rest timer, and launches frosted-glass SessionSummaryModal.
     */
    fun finishActiveSessionDraft() {
        val state = _uiState.value
        val draft = state.activeSessionDraft ?: return
        RestTimerNotifier.cancel(appContext)

        val today = DateUtils.localDateKey()
        val elapsedMin = (((System.currentTimeMillis() - draft.startedAtEpochMs) / 60_000L).toInt()).coerceIn(5, 240)
        val bodyWeightKg = state.customization.bodyWeightKg

        val activeExercises = draft.exercises.filter { ex -> ex.sets.any { it.completed } }
        if (activeExercises.isEmpty()) {
            _uiState.update { it.copy(activeSessionDraft = null) }
            persistCurrent()
            showStatus("No completed sets logged")
            return
        }

        val avgMet = activeExercises.map { it.metValue }.average().takeIf { it.isFinite() } ?: 5.5
        val totalCaloriesBurned = MetCalorieCalculator.calculateSessionCalories(
            averageMet = avgMet,
            bodyWeightKg = bodyWeightKg,
            durationMinutes = elapsedMin
        )
        val totalCompletedSets = activeExercises.sumOf { ex -> ex.sets.count { it.completed } }.coerceAtLeast(1)

        val newWorkoutLogs = mutableListOf<WorkoutLog>()
        val summaryRows = mutableListOf<SessionSummaryExerciseRow>()
        var totalVolumeKg = 0.0
        var totalPrCount = 0

        activeExercises.forEach { ex ->
            val doneSets = ex.sets.filter { it.completed }
            val topSet = doneSets.maxByOrNull { it.estimated1RmKg } ?: doneSets.first()
            val exVolume = doneSets.sumOf { (if (it.weightKg > 0.0) it.weightKg else bodyWeightKg * 0.5) * it.reps }
            val exHitPr = doneSets.any { it.isPr }
            if (exHitPr) totalPrCount += doneSets.count { it.isPr }
            totalVolumeKg += exVolume

            val proportionalCalories = ((doneSets.size.toDouble() / totalCompletedSets.toDouble()) * totalCaloriesBurned)
                .roundToInt().coerceAtLeast(8)
            val proportionalMinutes = ((doneSets.size.toDouble() / totalCompletedSets.toDouble()) * elapsedMin)
                .roundToInt().coerceAtLeast(2)

            newWorkoutLogs += WorkoutLog(
                id = UUID.randomUUID().toString(),
                date = today,
                exercise = ex.displayName,
                sets = doneSets.size.coerceIn(1, 8),
                reps = topSet.reps.coerceAtLeast(1),
                weight = topSet.weightKg.coerceAtLeast(0.0),
                discipline = state.trainingProfile.discipline,
                durationMinutes = proportionalMinutes,
                activityCategory = WorkoutActivityCategory.STRENGTH,
                caloriesBurned = proportionalCalories
            )

            summaryRows += SessionSummaryExerciseRow(
                exerciseName = ex.displayName,
                completedSets = doneSets.size,
                topWeightKg = topSet.weightKg,
                topReps = topSet.reps,
                volumeKg = exVolume,
                hitPr = exHitPr
            )
        }

        val todayFoods = state.foodLogs.filter { it.date == today }
        val proteinTarget = (state.nutritionGoal?.targetProtein ?: 150).coerceAtLeast(40)
        val calorieTarget = (state.nutritionGoal?.targetCalories ?: 2200).coerceAtLeast(1000)
        val todayProtein = todayFoods.sumOf { it.protein }
        val todayCals = todayFoods.sumOf { it.calories }
        val fuelDone = todayFoods.isNotEmpty() && (
            todayProtein >= (proteinTarget * 0.80).toInt() ||
                todayCals in (calorieTarget * 0.80).toInt()..(calorieTarget * 1.15).toInt()
            )
        val todayDow = DateUtils.dayOfWeekJs()
        val scheduledHabits = state.habits.filter {
            com.example.data.DomainLogic.isScheduledToday(it.schedule, todayDow, includeWeekly = false)
        }
        val charyaDone = if (scheduledHabits.isNotEmpty()) {
            scheduledHabits.all { today in it.completions }
        } else {
            state.habits.any { today in it.completions }
        }

        val summaryPayload = SessionSummaryPayload(
            sessionTitle = draft.title,
            durationMinutes = elapsedMin,
            totalSets = totalCompletedSets,
            totalVolumeKg = totalVolumeKg,
            caloriesBurned = totalCaloriesBurned,
            prCount = totalPrCount,
            exerciseRows = summaryRows,
            trainDone = true,
            fuelDone = fuelDone,
            charyaDone = charyaDone
        )

        _uiState.update { s ->
            s.copy(
                workouts = newWorkoutLogs + s.workouts,
                activeSessionDraft = null,
                completedSessionSummary = summaryPayload,
                trainingProfile = s.trainingProfile.copy(
                    lastCompletedSplitDate = today
                )
            )
        }
        persistCurrent()
    }

    fun dismissCompletedSessionSummary() {
        _uiState.update { it.copy(completedSessionSummary = null) }
    }

    fun finishActiveGuidedWorkoutEarly() {
        val current = _uiState.value.activeGuidedWorkout ?: return
        _uiState.update { state -> state.copy(activeGuidedWorkout = null) }
        finishWorkoutSession(
            sessionTitle = current.dayTitle,
            advanceSplitDay = current.isSplitDaySession
        )
    }

    fun cancelActiveGuidedWorkout() {
        _uiState.update { state -> state.copy(activeGuidedWorkout = null) }
    }

    fun dismissWorkoutSessionSummary() {
        _uiState.update { it.copy(activeWorkoutSessionSummary = null) }
    }

    fun advanceCompletedSplitDay() {
        finishWorkoutSession(advanceSplitDay = true)
    }

    fun swapSplitExercise(dayNumber: Int, exerciseIndex: Int) {
        _uiState.update { state ->
            val updatedDays = state.trainingProfile.weeklySplit.map { day ->
                if (day.dayNumber != dayNumber) {
                    day
                } else {
                    val updatedExercises = day.exercises.mapIndexed { idx, ex ->
                        if (idx == exerciseIndex && ex.swapOption.isNotBlank()) {
                            ex.copy(name = ex.swapOption, swapOption = ex.name)
                        } else {
                            ex
                        }
                    }
                    day.copy(exercises = updatedExercises)
                }
            }
            state.copy(
                trainingProfile = state.trainingProfile.copy(weeklySplit = updatedDays)
            )
        }
        persistCurrent()
    }

    fun generateAiWorkout(
        focus: String,
        equipment: String,
        level: String,
        customNotes: String,
        discipline: String = _uiState.value.trainingProfile.discipline
    ) {
        if (_uiState.value.aiWorkoutState is AiWorkoutState.Loading) return
        val allowed = consumeSmartUseOrGate("Smart Session Builder") {
            generateAiWorkout(focus, equipment, level, customNotes, discipline)
        }
        if (!allowed) return
        val recentWorkouts = _uiState.value.workouts
        val variationsTarget = _uiState.value.trainingProfile.variationsPerSession.coerceIn(3, 8)
        viewModelScope.launch {
            _uiState.update { it.copy(aiWorkoutState = AiWorkoutState.Loading) }
            try {
                val plan = aiService.generateWorkoutPlan(
                    focus = focus,
                    equipment = equipment,
                    level = level,
                    customNotes = customNotes,
                    recentWorkouts = recentWorkouts,
                    discipline = discipline,
                    variationsPerSession = variationsTarget
                )
                _uiState.update { it.copy(aiWorkoutState = AiWorkoutState.Success(plan)) }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Workout generation timed out after fallback attempt", e)
                _uiState.update {
                    it.copy(
                        aiWorkoutState = AiWorkoutState.Error(
                            "Session build timed out. Check your connection and try again."
                        )
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Workout generation failed", e)
                _uiState.update {
                    it.copy(
                        aiWorkoutState = AiWorkoutState.Error(
                            e.localizedMessage ?: "Failed to build workout session."
                        )
                    )
                }
            }
        }
    }

    fun logGeneratedExercises(
        exercises: List<GeneratedExercise>,
        discipline: String = _uiState.value.trainingProfile.discipline
    ) {
        if (exercises.isEmpty()) return
        val today = DateUtils.localDateKey()
        val bw = _uiState.value.customization.bodyWeightKg
        val newLogs = exercises.map { ex ->
            val clampedSets = ex.sets.coerceIn(
                WorkoutConstraints.MIN_SETS_PER_EXERCISE,
                WorkoutConstraints.MAX_SETS_PER_EXERCISE
            )
            val duration = TrainingIntelligence.estimateWorkoutDurationMinutes(
                sets = clampedSets,
                holdSeconds = ex.holdSeconds.coerceAtLeast(0),
                activityCategory = WorkoutActivityCategory.STRENGTH
            )
            val kcal = TrainingIntelligence.calculateWorkoutCaloriesBurned(
                bodyWeightKg = bw,
                durationMinutes = duration,
                sets = clampedSets,
                activityCategory = WorkoutActivityCategory.STRENGTH,
                discipline = discipline
            )
            WorkoutLog(
                id = UUID.randomUUID().toString(),
                date = today,
                exercise = ex.name.trim().ifEmpty { "Exercise" },
                sets = clampedSets,
                reps = ex.reps.coerceAtLeast(1),
                weight = ex.suggestedWeightKg.coerceAtLeast(0.0),
                discipline = discipline,
                holdSeconds = ex.holdSeconds.coerceAtLeast(0),
                durationMinutes = duration,
                activityCategory = WorkoutActivityCategory.STRENGTH,
                caloriesBurned = kcal
            )
        }
        _uiState.update {
            it.copy(
                workouts = newLogs + it.workouts,
                statusBanner = if (newLogs.size == 1) {
                    "Logged ${newLogs.firstOrNull()?.exercise ?: "exercise"}."
                } else {
                    "Logged ${newLogs.size} exercises to workout history."
                }
            )
        }
        persistCurrent()
        if (newLogs.size >= 2) {
            triggerCelebration(
                title = "Session Complete",
                subtitle = "${newLogs.size} variations logged",
                section = "Train",
                badge = CelebrationBadge.WORKOUT
            )
        }
    }

    fun calculateFoodNutritionWithAi(foodQuery: String, mealType: String) {
        val clean = foodQuery.trim()
        val currentState = _uiState.value
        if (currentState.aiFoodState is AiFoodState.Loading) return
        if (!currentState.isProEffective && currentState.proState.remainingFoodEstimates() <= 0) {
            _uiState.update {
                it.copy(
                    statusBanner = "All ${ProEntitlementState.FREE_FOOD_ESTIMATE_LIMIT} free macro estimates used · Upgrade to Veerya Pro for unlimited estimates"
                )
            }
            openPaywall("Unlimited Fuel Macro Estimates")
            return
        }
        if (clean.isEmpty()) return
        val activeGoal = currentState.nutritionGoal
        viewModelScope.launch {
            _uiState.update { it.copy(aiFoodState = AiFoodState.Loading) }
            try {
                val estimate = aiService.estimateFoodNutrition(
                    foodQuery = clean,
                    mealType = mealType,
                    activeGoal = activeGoal
                )
                val shouldConsumeFreeCredit = !_uiState.value.isProEffective
                _uiState.update { state ->
                    val updatedPro = if (shouldConsumeFreeCredit) {
                        state.proState.copy(
                            foodEstimateUsesCount = state.proState.foodEstimateUsesCount.coerceAtLeast(0) + 1
                        )
                    } else {
                        state.proState
                    }
                    state.copy(
                        proState = updatedPro,
                        aiFoodState = AiFoodState.Success(estimate)
                    )
                }
                if (shouldConsumeFreeCredit) {
                    persistCurrent()
                }
            } catch (e: TimeoutCancellationException) {
                Log.w(TAG, "Food macro estimation timed out; using offline macro fallback", e)
                val fallback = LocalNutritionEstimator.estimate(clean, mealType)
                _uiState.update {
                    it.copy(
                        aiFoodState = AiFoodState.Success(fallback),
                        statusBanner = "Estimated via offline macro catalog (AI timed out)"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Cloud AI food estimate failed; using offline macro fallback", e)
                val fallback = LocalNutritionEstimator.estimate(clean, mealType)
                _uiState.update {
                    it.copy(
                        aiFoodState = AiFoodState.Success(fallback),
                        statusBanner = "Estimated via offline macro catalog"
                    )
                }
            }
        }
    }

    fun clearAiFoodState() {
        _uiState.update { it.copy(aiFoodState = AiFoodState.Idle) }
    }

    fun saveWellnessLog(
        sleepHours: Double,
        waterLiters: Double,
        waterTargetLiters: Double,
        mood: String,
        notes: String,
        bedtimeMinutes: Int? = null,
        wakeTimeMinutes: Int? = null,
        sleepSource: String = "Manual"
    ) {
        val today = DateUtils.localDateKey()
        val existing = _uiState.value.wellnessLogs.firstOrNull { it.date == today }
        val safeLiters = ((waterLiters.coerceIn(0.0, 12.0)) * 100.0).roundToInt() / 100.0
        val safeTarget = ((waterTargetLiters.coerceIn(0.5, 10.0)) * 10.0).roundToInt() / 10.0
        val equivalentGlasses = (safeLiters / 0.25).roundToInt().coerceIn(0, 48)
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = _uiState.value.customization.sleepTargetHours,
            waterGlasses = 0,
            mood = "Good",
            waterTargetLiters = safeTarget
        )
        val log = base.copy(
            date = today,
            sleepHours = ((sleepHours.coerceIn(0.0, 24.0)) * 10.0).roundToInt() / 10.0,
            waterGlasses = equivalentGlasses,
            mood = mood,
            notes = notes.trim().take(300),
            waterLiters = safeLiters,
            waterTargetLiters = safeTarget,
            bedtimeMinutes = bedtimeMinutes,
            wakeTimeMinutes = wakeTimeMinutes,
            sleepSource = sleepSource.ifBlank { "Manual" }
        )
        _uiState.update { s ->
            s.copy(customization = s.customization.copy(dailyWaterTargetLiters = safeTarget))
        }
        upsertTodayWellness(log)
        if (safeLiters > 0.0) {
            VeeryaWidgetStore.recordCategoryLogged(appContext, RhythmCategory.HYDRATION.name)
        }
    }

    fun logWaterPour(deltaLiters: Double, targetLiters: Double? = null) {
        val today = DateUtils.localDateKey()
        val state = _uiState.value
        val existing = state.wellnessLogs.firstOrNull { it.date == today }
        val prevLiters = existing?.effectiveWaterLiters ?: 0.0
        val defaultTarget = state.customization.dailyWaterTargetLiters.coerceIn(0.5, 10.0)
        val resolvedTarget = (targetLiters ?: existing?.effectiveWaterTargetLiters ?: defaultTarget).coerceIn(0.5, 10.0)
        val nextLiters = (((prevLiters + deltaLiters).coerceIn(0.0, 12.0)) * 100.0).roundToInt() / 100.0
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = state.customization.sleepTargetHours,
            waterGlasses = 0,
            mood = "Good",
            waterTargetLiters = resolvedTarget
        )
        val log = base.copy(
            date = today,
            waterGlasses = (nextLiters / 0.25).roundToInt().coerceIn(0, 48),
            waterLiters = nextLiters,
            waterTargetLiters = ((resolvedTarget * 10.0).roundToInt() / 10.0)
        )
        upsertTodayWellness(log)
        if (deltaLiters > 0.0) {
            VeeryaWidgetStore.recordCategoryLogged(appContext, RhythmCategory.HYDRATION.name)
        }
    }

    fun updateWaterTargetLiters(targetLiters: Double) {
        val today = DateUtils.localDateKey()
        val state = _uiState.value
        val existing = state.wellnessLogs.firstOrNull { it.date == today }
        val safeTarget = ((targetLiters.coerceIn(0.5, 10.0)) * 10.0).roundToInt() / 10.0
        val currentLiters = existing?.effectiveWaterLiters ?: 0.0
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = state.customization.sleepTargetHours,
            waterGlasses = 0,
            mood = "Good",
            waterTargetLiters = safeTarget
        )
        val log = base.copy(
            date = today,
            waterGlasses = (currentLiters / 0.25).roundToInt().coerceIn(0, 48),
            waterLiters = currentLiters,
            waterTargetLiters = safeTarget
        )
        _uiState.update { s ->
            s.copy(customization = s.customization.copy(dailyWaterTargetLiters = safeTarget))
        }
        upsertTodayWellness(log)
    }

    fun applySyncedSleep(
        durationHours: Double,
        bedtimeMinutes: Int,
        wakeTimeMinutes: Int,
        sourceLabel: String
    ) {
        val today = DateUtils.localDateKey()
        val state = _uiState.value
        val existing = state.wellnessLogs.firstOrNull { it.date == today }
        val currentLiters = existing?.effectiveWaterLiters ?: 0.0
        val currentTarget = existing?.effectiveWaterTargetLiters
            ?: state.customization.dailyWaterTargetLiters.coerceIn(0.5, 10.0)
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = state.customization.sleepTargetHours,
            waterGlasses = 0,
            mood = "Good",
            waterTargetLiters = currentTarget
        )
        val log = base.copy(
            date = today,
            sleepHours = ((durationHours.coerceIn(0.5, 24.0)) * 10.0).roundToInt() / 10.0,
            waterGlasses = (currentLiters / 0.25).roundToInt().coerceIn(0, 48),
            waterLiters = currentLiters,
            waterTargetLiters = currentTarget,
            bedtimeMinutes = bedtimeMinutes,
            wakeTimeMinutes = wakeTimeMinutes,
            sleepSource = sourceLabel
        )
        upsertTodayWellness(log)
        showStatus("${log.sleepHours}h · $sourceLabel")
    }

    fun applySyncedWatchVitals(vitals: com.example.health.SyncedWatchVitals) {
        val today = DateUtils.localDateKey()
        val state = _uiState.value
        val existing = state.wellnessLogs.firstOrNull { it.date == today }
        val currentLiters = existing?.effectiveWaterLiters ?: 0.0
        val currentTarget = existing?.effectiveWaterTargetLiters
            ?: state.customization.dailyWaterTargetLiters.coerceIn(0.5, 10.0)
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = vitals.sleepHours ?: state.customization.sleepTargetHours,
            waterGlasses = (currentLiters / 0.25).roundToInt().coerceIn(0, 48),
            mood = "Good",
            waterLiters = currentLiters,
            waterTargetLiters = currentTarget
        )
        val log = base.copy(
            date = today,
            sleepHours = vitals.sleepHours ?: base.sleepHours,
            bedtimeMinutes = vitals.bedtimeMinutes ?: base.bedtimeMinutes,
            wakeTimeMinutes = vitals.wakeTimeMinutes ?: base.wakeTimeMinutes,
            sleepSource = if (vitals.sleepHours != null) vitals.sourceLabel else base.sleepSource,
            heartRateBpm = vitals.heartRateBpm ?: base.heartRateBpm,
            restingHeartRateBpm = vitals.restingHeartRateBpm ?: base.restingHeartRateBpm,
            spo2Percent = vitals.spo2Percent ?: base.spo2Percent,
            hrvRmssdMs = vitals.hrvRmssdMs ?: base.hrvRmssdMs,
            respiratoryRateRpm = vitals.respiratoryRateRpm ?: base.respiratoryRateRpm,
            deepSleepMinutes = vitals.deepSleepMinutes ?: base.deepSleepMinutes,
            remSleepMinutes = vitals.remSleepMinutes ?: base.remSleepMinutes,
            lightSleepMinutes = vitals.lightSleepMinutes ?: base.lightSleepMinutes,
            vitalsSource = vitals.sourceLabel,
            vitalsSyncedAtEpochMs = vitals.syncedAtEpochMs
        )
        upsertTodayWellness(log)
        showStatus("Synced · ${vitals.sourceLabel}")
    }

    fun saveManualWatchVitals(
        heartRateBpm: Int?,
        restingHeartRateBpm: Int?,
        spo2Percent: Double?,
        hrvRmssdMs: Double?,
        respiratoryRateRpm: Double?
    ) {
        val today = DateUtils.localDateKey()
        val existing = _uiState.value.wellnessLogs.firstOrNull { it.date == today }
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = 7.5,
            waterGlasses = 0,
            mood = "Good"
        )
        val log = base.copy(
            date = today,
            heartRateBpm = heartRateBpm?.coerceIn(30, 220),
            restingHeartRateBpm = restingHeartRateBpm?.coerceIn(30, 140),
            spo2Percent = spo2Percent?.coerceIn(70.0, 100.0)?.let { (it * 10.0).roundToInt() / 10.0 },
            hrvRmssdMs = hrvRmssdMs?.coerceIn(5.0, 250.0)?.let { (it * 10.0).roundToInt() / 10.0 },
            respiratoryRateRpm = respiratoryRateRpm?.coerceIn(6.0, 45.0)?.let { (it * 10.0).roundToInt() / 10.0 },
            vitalsSource = "Manual",
            vitalsSyncedAtEpochMs = System.currentTimeMillis()
        )
        upsertTodayWellness(log)
        showStatus("Vitals saved")
    }

    fun saveMorningRecoveryCheckIn(
        energy: Int?,
        soreness: Int?,
        stress: Int?
    ) {
        val today = DateUtils.localDateKey()
        val existing = _uiState.value.wellnessLogs.firstOrNull { it.date == today }
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = 7.5,
            waterGlasses = 0,
            mood = "Good"
        )
        val log = base.copy(
            date = today,
            morningEnergy = energy?.coerceIn(1, 3),
            muscleSoreness = soreness?.coerceIn(1, 3),
            stressLevel = stress?.coerceIn(1, 3)
        )
        upsertTodayWellness(log)
    }

    fun logVagalPulseCheck(
        restingHrBpm: Int?,
        recoveryFeel: String
    ) {
        val today = DateUtils.localDateKey()
        val stateBefore = _uiState.value
        val existing = stateBefore.wellnessLogs.firstOrNull { it.date == today }
        val alreadyAwardedToday = existing?.vagalCheckCompletedDate == today
        val base = existing ?: WellnessLog(
            date = today,
            sleepHours = 7.5,
            waterGlasses = 0,
            mood = "Good"
        )
        val safeRhr = restingHrBpm?.coerceIn(35, 140)
        val mappedStress = when (recoveryFeel) {
            "Calm" -> 1
            "Balanced" -> 2
            "Wired" -> 3
            else -> base.stressLevel
        }
        val log = base.copy(
            date = today,
            restingHeartRateBpm = safeRhr ?: base.restingHeartRateBpm,
            heartRateBpm = safeRhr ?: base.heartRateBpm,
            stressLevel = mappedStress,
            vitalsSource = base.vitalsSource.ifBlank { "Vagal Check" },
            vitalsSyncedAtEpochMs = System.currentTimeMillis(),
            vagalCheckCompletedDate = today,
            vagalSessionsCount = base.vagalSessionsCount + 1
        )
        upsertTodayWellness(log)

        if (!alreadyAwardedToday) {
            val bonusXp = WarriorRewardRank.XP_VAGAL_PULSE_CHECK
            val newTotalXp = stateBefore.todoXp + bonusXp
            val newRank = WarriorRewardRank.rankForXp(newTotalXp)
            _uiState.update { it.copy(todoXp = newTotalXp) }
            persistCurrent()
            triggerCelebration(
                title = "Vagal Reset Complete · +$bonusXp XP",
                subtitle = buildString {
                    if (safeRhr != null) append("RHR $safeRhr bpm · ")
                    append("Rank: $newRank ($newTotalXp XP)")
                },
                section = "Check Vitals",
                badge = CelebrationBadge.CHECK
            )
        } else {
            showStatus(
                if (safeRhr != null) "Vagal check saved · RHR $safeRhr bpm"
                else "Vagal recovery session logged"
            )
        }
    }

    private fun upsertTodayWellness(log: WellnessLog) {
        val stateBefore = _uiState.value
        val existing = stateBefore.wellnessLogs.firstOrNull { it.date == log.date }
        val prevWater = existing?.effectiveWaterLiters ?: 0.0
        val nextWater = log.effectiveWaterLiters
        val waterTarget = log.effectiveWaterTargetLiters
        val prevSleep = existing?.sleepHours ?: 0.0
        val nextSleep = log.sleepHours
        val sleepTarget = stateBefore.customization.sleepTargetHours

        _uiState.update { state ->
            val index = state.wellnessLogs.indexOfFirst { it.date == log.date }
            val updated = if (index >= 0) {
                state.wellnessLogs.toMutableList().apply { this[index] = log }
            } else {
                (listOf(log) + state.wellnessLogs).take(30)
            }
            state.copy(wellnessLogs = updated)
        }
        persistCurrent()

        if (prevWater < waterTarget && nextWater >= waterTarget) {
            triggerCelebration(
                title = "Hydration Complete",
                subtitle = "${String.format(java.util.Locale.US, "%.1f", nextWater)}L / ${String.format(java.util.Locale.US, "%.1f", waterTarget)}L",
                section = "Wellness",
                badge = CelebrationBadge.WATER
            )
        } else if (prevSleep < sleepTarget && nextSleep >= sleepTarget && existing != null) {
            triggerCelebration(
                title = "Sleep Target Hit",
                subtitle = "${nextSleep}h restorative sleep",
                section = "Wellness",
                badge = CelebrationBadge.SLEEP
            )
        }
    }

    fun addGoal(title: String, category: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val goal = LearningGoal(
            id = UUID.randomUUID().toString(),
            title = clean,
            category = category,
            progress = 0,
            completed = false
        )
        _uiState.update { it.copy(goals = listOf(goal) + it.goals) }
        persistCurrent()
    }

    fun updateGoal(id: String, progress: Int) {
        val clamped = progress.coerceIn(0, 100)
        val existing = _uiState.value.goals.firstOrNull { it.id == id }
        val prevProgress = existing?.progress ?: 0
        _uiState.update { state ->
            val updated = state.goals.map { g ->
                if (g.id == id) g.copy(progress = clamped, completed = clamped >= 100) else g
            }
            state.copy(goals = updated)
        }
        persistCurrent()
        if (existing != null && prevProgress < 100 && clamped >= 100) {
            triggerCelebration(
                title = "Goal Achieved",
                subtitle = existing.title,
                section = "Grow · 100%",
                badge = CelebrationBadge.GOAL
            )
        }
    }

    fun deleteGoal(id: String) {
        _uiState.update { it.copy(goals = it.goals.filterNot { g -> g.id == id }) }
        persistCurrent()
    }

    fun restoreGoal(goal: LearningGoal) {
        _uiState.update { state ->
            if (state.goals.any { it.id == goal.id }) state
            else state.copy(goals = listOf(goal) + state.goals)
        }
        persistCurrent()
    }

    fun saveSteps(steps: Int, target: Int) {
        val today = DateUtils.localDateKey()
        val prevLog = _uiState.value.stepLog
        val prevTodaySteps = if (prevLog.date == today) prevLog.steps else 0
        val safeSteps = steps.coerceIn(0, ProfileConstraints.MAX_DAILY_STEPS)
        val safeTarget = target.coerceIn(
            ProfileConstraints.MIN_STEP_TARGET,
            ProfileConstraints.MAX_STEP_TARGET
        )
        val updated = StepLog(
            date = today,
            steps = safeSteps,
            target = safeTarget
        )
        stepTracker.anchorManualSteps(safeSteps)
        VeeryaWidgetStore.recordCategoryLogged(appContext, RhythmCategory.STEPS.name)
        _uiState.update { it.copy(stepLog = updated, statusBanner = "Steps updated.") }
        persistCurrent()
        if (prevTodaySteps < safeTarget && safeSteps >= safeTarget && safeTarget > 0) {
            triggerCelebration(
                title = "Step Target Hit",
                subtitle = "$safeSteps / $safeTarget steps",
                section = "Steps",
                badge = CelebrationBadge.STEPS
            )
        }
        scheduleCloudStepSync(today, safeSteps, safeTarget, "manual")
        if (FirebaseAuth.getInstance().currentUser != null) {
            viewModelScope.launch {
                cloudRepository.updateProfileFields(
                    userId = activeUserId,
                    dailyStepTarget = safeTarget
                )
            }
        }
    }

    fun addFood(
        name: String,
        calories: Int,
        protein: Int,
        carbs: Int,
        fats: Int,
        mealType: String
    ) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val today = DateUtils.localDateKey()
        val stateBefore = _uiState.value
        val todaysBefore = stateBefore.foodLogs.filter { it.date == today }
        val prevCals = todaysBefore.sumOf { it.calories }
        val prevProtein = todaysBefore.sumOf { it.protein }
        val goal = stateBefore.nutritionGoal

        val log = FoodLog(
            id = UUID.randomUUID().toString(),
            date = today,
            name = clean,
            calories = calories.coerceIn(0, 25000),
            protein = protein.coerceIn(0, 1000),
            carbs = carbs.coerceIn(0, 2000),
            fats = fats.coerceIn(0, 1000),
            mealType = mealType
        )
        VeeryaWidgetStore.recordCategoryLogged(appContext, RhythmCategory.MEAL.name)
        _uiState.update { it.copy(foodLogs = listOf(log) + it.foodLogs) }
        persistCurrent()

        val nextCals = prevCals + log.calories
        if (
            EasterEggSeal.FUEL_MACROS.id !in stateBefore.discoveredEasterEggs &&
            EasterEggManager.isFuelMealEasterEggTrigger(
                proteinGrams = log.protein,
                mealCalories = log.calories,
                dailyTotalCalories = nextCals
            )
        ) {
            triggerEasterEggSeal(EasterEggSeal.FUEL_MACROS)
        }

        if (goal != null) {
            val nextProtein = prevProtein + log.protein
            if (goal.targetProtein > 0 && prevProtein < goal.targetProtein && nextProtein >= goal.targetProtein) {
                triggerCelebration(
                    title = "Protein Target Hit",
                    subtitle = "${nextProtein}g / ${goal.targetProtein}g protein",
                    section = "Fuel",
                    badge = CelebrationBadge.NUTRITION
                )
            } else if (goal.targetCalories > 0 && prevCals < goal.targetCalories && nextCals >= goal.targetCalories) {
                triggerCelebration(
                    title = "Calorie Target Hit",
                    subtitle = "$nextCals / ${goal.targetCalories} kcal",
                    section = "Fuel",
                    badge = CelebrationBadge.NUTRITION
                )
            }
        }
    }

    fun deleteFood(id: String) {
        _uiState.update { it.copy(foodLogs = it.foodLogs.filterNot { f -> f.id == id }) }
        persistCurrent()
    }

    fun restoreFood(entry: FoodLog) {
        _uiState.update { state ->
            if (state.foodLogs.any { it.id == entry.id }) state
            else state.copy(foodLogs = listOf(entry) + state.foodLogs)
        }
        persistCurrent()
    }

    fun updateNutritionGoal(goal: NutritionGoal) {
        _uiState.update { it.copy(nutritionGoal = goal) }
        persistCurrent()
    }

    fun toggleSupplementTaken(supplementId: String) {
        val state = _uiState.value
        val item = state.supplementStack.firstOrNull { it.id == supplementId } ?: return
        val today = DateUtils.localDateKey()
        val existingToday = state.supplementLogs.firstOrNull {
            it.date == today && it.supplementId == supplementId
        }

        if (existingToday != null) {
            // Untake supplement and cleanly revert any linked Fuel macro or Hydration entry
            val linkedFoodId = existingToday.linkedFoodLogId
            val linkedWater = existingToday.linkedWaterDeltaLiters
            _uiState.update { cur ->
                cur.copy(
                    supplementLogs = cur.supplementLogs.filterNot { it.id == existingToday.id },
                    foodLogs = if (linkedFoodId != null) {
                        cur.foodLogs.filterNot { it.id == linkedFoodId }
                    } else {
                        cur.foodLogs
                    }
                )
            }
            if (linkedWater > 0.0) {
                logWaterPour(-linkedWater)
            }
            persistCurrent()
        } else {
            var createdFoodLog: FoodLog? = null
            if (item.autoSyncMacros && (item.calories > 0 || item.proteinGrams > 0)) {
                createdFoodLog = FoodLog(
                    id = UUID.randomUUID().toString(),
                    date = today,
                    name = "${item.name} (${item.dosageLabel.substringBefore("·").trim()})",
                    calories = item.calories.coerceIn(0, 3000),
                    protein = item.proteinGrams.coerceIn(0, 200),
                    carbs = item.carbsGrams.coerceIn(0, 400),
                    fats = item.fatsGrams.coerceIn(0, 200),
                    mealType = "Snack"
                )
            }
            val waterDelta = if (item.autoSyncMacros && item.hydrationLiters > 0.0) {
                item.hydrationLiters.coerceIn(0.0, 2.0)
            } else {
                0.0
            }
            val newLog = SupplementLog(
                id = UUID.randomUUID().toString(),
                date = today,
                supplementId = item.id,
                takenAtEpochMs = System.currentTimeMillis(),
                linkedFoodLogId = createdFoodLog?.id,
                linkedWaterDeltaLiters = waterDelta
            )

            _uiState.update { cur ->
                cur.copy(
                    supplementLogs = listOf(newLog) + cur.supplementLogs,
                    foodLogs = if (createdFoodLog != null) {
                        listOf(createdFoodLog) + cur.foodLogs
                    } else {
                        cur.foodLogs
                    }
                )
            }
            if (waterDelta > 0.0) {
                logWaterPour(waterDelta)
            }
            persistCurrent()

            // Celebrate when all supplements in today's stack are completed
            val after = _uiState.value
            val todayTakenIds = after.supplementLogs.filter { it.date == today }.map { it.supplementId }.toSet()
            if (after.supplementStack.isNotEmpty() && after.supplementStack.all { it.id in todayTakenIds }) {
                triggerCelebration(
                    title = "Daily Stack Complete",
                    subtitle = "${after.supplementStack.size}/${after.supplementStack.size} supplements logged today",
                    section = "Fuel",
                    badge = CelebrationBadge.NUTRITION
                )
            }
        }
    }

    fun addCustomSupplement(item: SupplementItem) {
        val cleanName = item.name.trim()
        if (cleanName.isEmpty()) return
        val sanitized = sanitizeSupplementItem(item)
        _uiState.update { cur ->
            cur.copy(
                supplementStack = cur.supplementStack + sanitized,
                supplementStackCustomized = true
            )
        }
        VeeryaNotificationManager.syncSupplementReminders(appContext, _uiState.value.supplementStack)
        persistCurrent()
    }

    fun updateSupplement(item: SupplementItem) {
        val cleanName = item.name.trim()
        if (cleanName.isEmpty()) return
        val sanitized = sanitizeSupplementItem(item)
        _uiState.update { cur ->
            val exists = cur.supplementStack.any { it.id == sanitized.id }
            val nextStack = if (exists) {
                cur.supplementStack.map { existing ->
                    if (existing.id == sanitized.id) sanitized else existing
                }
            } else {
                cur.supplementStack + sanitized
            }
            cur.copy(
                supplementStack = nextStack,
                supplementStackCustomized = true
            )
        }
        VeeryaNotificationManager.syncSupplementReminders(appContext, _uiState.value.supplementStack)
        persistCurrent()
    }

    fun moveSupplement(supplementId: String, direction: Int) {
        if (direction == 0) return
        _uiState.update { cur ->
            val list = cur.supplementStack.toMutableList()
            val idx = list.indexOfFirst { it.id == supplementId }
            val targetIdx = idx + direction
            if (idx !in list.indices || targetIdx !in list.indices) return@update cur
            val moved = list.removeAt(idx)
            list.add(targetIdx, moved)
            cur.copy(
                supplementStack = list,
                supplementStackCustomized = true
            )
        }
        persistCurrent()
    }

    private fun sanitizeSupplementItem(item: SupplementItem): SupplementItem {
        return item.copy(
            id = item.id.ifBlank { UUID.randomUUID().toString() },
            name = item.name.trim().take(60),
            dosageLabel = item.dosageLabel.trim().ifBlank { "1 serving" }.take(50),
            timing = item.timing.trim().ifBlank { com.example.data.SupplementTiming.ANYTIME }.take(32),
            calories = item.calories.coerceIn(0, 3000),
            proteinGrams = item.proteinGrams.coerceIn(0, 200),
            carbsGrams = item.carbsGrams.coerceIn(0, 400),
            fatsGrams = item.fatsGrams.coerceIn(0, 200),
            hydrationLiters = item.hydrationLiters.coerceIn(0.0, 3.0),
            reminderEnabled = item.reminderEnabled,
            reminderHour = item.reminderHour.coerceIn(0, 23),
            reminderMinute = item.reminderMinute.coerceIn(0, 59)
        )
    }

    fun updateSupplementReminder(
        supplementId: String,
        enabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        _uiState.update { cur ->
            cur.copy(
                supplementStack = cur.supplementStack.map { item ->
                    if (item.id != supplementId) item
                    else item.copy(
                        reminderEnabled = enabled,
                        reminderHour = hour.coerceIn(0, 23),
                        reminderMinute = minute.coerceIn(0, 59)
                    )
                },
                supplementStackCustomized = true
            )
        }
        VeeryaNotificationManager.syncSupplementReminders(appContext, _uiState.value.supplementStack)
        persistCurrent()
    }

    fun deleteSupplement(supplementId: String) {
        _uiState.update { cur ->
            cur.copy(
                supplementStack = cur.supplementStack.filterNot { it.id == supplementId },
                supplementStackCustomized = true
            )
        }
        VeeryaNotificationManager.syncSupplementReminders(appContext, _uiState.value.supplementStack)
        persistCurrent()
    }

    fun restoreDefaultSupplements() {
        _uiState.update { cur ->
            val existingIds = cur.supplementStack.map { it.id }.toSet()
            val missingDefaults = DefaultSupplements.defaults().filterNot { it.id in existingIds }
            cur.copy(
                supplementStack = cur.supplementStack + missingDefaults,
                supplementStackCustomized = true
            )
        }
        VeeryaNotificationManager.syncSupplementReminders(appContext, _uiState.value.supplementStack)
        persistCurrent()
    }

    fun buildBackupJson(): String {
        val state = _uiState.value
        val workspace = PersistedWorkspace(
            theme = state.theme,
            customization = state.customization,
            selectedAppIconBackground = state.selectedAppIconBackground.key,
            matchAppIconToTheme = state.matchAppIconToTheme,
            habits = state.habits,
            completedTasks = state.completedTasks,
            todoTasks = state.todoTasks,
            todoXp = state.todoXp,
            tapasyaUnlocked = state.tapasyaUnlocked,
            discoveredEasterEggs = EasterEggManager.sanitizeDiscoveredSeals(state.discoveredEasterEggs).sorted(),
            easterEggClaimed = state.easterEggClaimed,
            todoRemindersEnabled = state.todoRemindersEnabled,
            workouts = state.workouts,
            wellnessLogs = state.wellnessLogs,
            goals = state.goals,
            stepLog = state.stepLog,
            foodLogs = state.foodLogs,
            nutritionGoal = state.nutritionGoal,
            supplementStack = state.supplementStack,
            supplementStackCustomized = state.supplementStackCustomized,
            supplementLogs = state.supplementLogs,
            trainingProfile = state.trainingProfile,
            customExercises = state.customExercises,
            aacharyaWaitlist = state.aacharyaWaitlist,
            aacharyaWaitlistAtEpochMs = state.aacharyaWaitlistAtEpochMs
        )
        return repository.exportBackupJson(workspace)
    }

    fun importBackupJson(rawJson: String): Boolean {
        val currentState = _uiState.value
        val parsed = repository.parseBackupJson(
            rawJson = rawJson,
            currentTheme = currentState.theme,
            currentCustomization = currentState.customization,
            currentAppIconBackground = currentState.selectedAppIconBackground.key,
            currentMatchAppIconToTheme = currentState.matchAppIconToTheme
        )
        return parsed.fold(
            onSuccess = { imported ->
                stepTracker.anchorManualSteps(imported.stepLog.steps)
                val restoredRawIcon = AppIconBackground.fromKey(imported.selectedAppIconBackground)
                val royalGoldUnlocked = AppIconManager.isRoyalGoldUnlocked(
                    isPro = currentState.isProEffective,
                    todoXp = imported.todoXp
                )
                val restoredIcon = if (restoredRawIcon == AppIconBackground.ROYAL_GOLD && !royalGoldUnlocked) {
                    AppIconBackground.OBSIDIAN
                } else {
                    restoredRawIcon
                }
                if (restoredIcon != currentState.selectedAppIconBackground) {
                    AppIconManager.setAppIconBackground(appContext, restoredIcon)
                }
                val mergedClaimed = currentState.easterEggClaimed ||
                    easterEggDeviceGuard.isClaimedOnDevice() ||
                    imported.easterEggClaimed
                val mergedSeals = EasterEggManager.sanitizeDiscoveredSeals(
                    currentState.discoveredEasterEggs +
                        imported.discoveredEasterEggs +
                        easterEggDeviceGuard.loadDiscoveredSealsOnDevice() +
                        if (currentState.tapasyaUnlocked || imported.tapasyaUnlocked) listOf(EasterEggSeal.HOME_EMBLEM.id) else emptyList()
                )
                if (mergedClaimed) {
                    easterEggDeviceGuard.markClaimedOnDevice()
                }
                if (mergedSeals.isNotEmpty()) {
                    easterEggDeviceGuard.saveDiscoveredSealsOnDevice(mergedSeals)
                }
                _uiState.update {
                    it.copy(
                        theme = imported.theme,
                        customization = imported.customization,
                        selectedAppIconBackground = restoredIcon,
                        matchAppIconToTheme = imported.matchAppIconToTheme,
                        habits = imported.habits,
                        completedTasks = imported.completedTasks,
                        todoTasks = imported.todoTasks,
                        todoXp = imported.todoXp,
                        tapasyaUnlocked = it.tapasyaUnlocked || imported.tapasyaUnlocked || EasterEggSeal.HOME_EMBLEM.id in mergedSeals,
                        discoveredEasterEggs = mergedSeals,
                        easterEggClaimed = mergedClaimed,
                        todoRemindersEnabled = imported.todoRemindersEnabled,
                        workouts = imported.workouts,
                        wellnessLogs = imported.wellnessLogs,
                        goals = imported.goals,
                        stepLog = imported.stepLog,
                        foodLogs = imported.foodLogs,
                        nutritionGoal = imported.nutritionGoal,
                        supplementStack = imported.supplementStack,
                        supplementStackCustomized = imported.supplementStackCustomized,
                        supplementLogs = imported.supplementLogs,
                        trainingProfile = imported.trainingProfile,
                        customExercises = imported.customExercises,
                        aacharyaWaitlist = it.aacharyaWaitlist || imported.aacharyaWaitlist,
                        aacharyaWaitlistAtEpochMs = it.aacharyaWaitlistAtEpochMs ?: imported.aacharyaWaitlistAtEpochMs,
                        statusBanner = "Backup restored successfully."
                    )
                }
                VeeryaNotificationManager.syncSchedules(appContext, imported.customization)
                VeeryaNotificationManager.syncCharyaReminders(appContext, imported.habits)
                VeeryaNotificationManager.syncSupplementReminders(appContext, imported.supplementStack)
                persistCurrent()
                true
            },
            onFailure = {
                _uiState.update { it.copy(statusBanner = "Invalid backup file.") }
                false
            }
        )
    }

    fun showStatus(message: String) {
        _uiState.update { it.copy(statusBanner = message) }
    }

    fun clearStatus() {
        _uiState.update { it.copy(statusBanner = null) }
    }

    /**
     * Awards a one-time +50 Warrior XP Tapasya Mode Easter egg bonus when the user taps
     * the top geometric V emblem 7 times within 2.5 seconds. Returns true if the bonus
     * was freshly awarded on this trigger, or false if already claimed previously.
     */
    fun unlockTapasyaMode(): Boolean {
        val current = _uiState.value
        val wasTapasyaUnlocked = current.tapasyaUnlocked
        triggerEasterEggSeal(EasterEggSeal.HOME_EMBLEM)
        return !wasTapasyaUnlocked
    }

    /**
     * Records discovery of one of the 5 hidden v1.1 Easter egg seals.
     * Grants a one-time 15-day Pro reward + celebration modal when all 5 seals are broken
     * and [easterEggClaimed] is false (enforced across local storage, device prefs, and backup import).
     */
    fun triggerEasterEggSeal(seal: EasterEggSeal, showRepeatNotice: Boolean = true): Boolean {
        val current = _uiState.value
        val effectiveClaimed = current.easterEggClaimed || easterEggDeviceGuard.isClaimedOnDevice()
        val evaluation = EasterEggManager.evaluateDiscovery(
            currentSeals = current.discoveredEasterEggs,
            seal = seal,
            easterEggClaimed = effectiveClaimed
        )

        val bonusXp = if (seal == EasterEggSeal.HOME_EMBLEM && !current.tapasyaUnlocked) {
            WarriorRewardRank.XP_TAPASYA_BONUS
        } else {
            0
        }
        val nextTapasya = current.tapasyaUnlocked || seal == EasterEggSeal.HOME_EMBLEM

        val (nextPro, freshlyClaimed) = if (evaluation.shouldGrantProReward) {
            EasterEggManager.applyFifteenDayProReward(
                currentPro = current.proState,
                easterEggClaimed = effectiveClaimed
            )
        } else {
            current.proState to false
        }
        val finalClaimed = effectiveClaimed || freshlyClaimed

        if (finalClaimed) {
            easterEggDeviceGuard.markClaimedOnDevice()
        }
        easterEggDeviceGuard.saveDiscoveredSealsOnDevice(evaluation.discoveredSeals)

        _uiState.update { state ->
            state.copy(
                todoXp = state.todoXp + bonusXp,
                tapasyaUnlocked = nextTapasya,
                discoveredEasterEggs = evaluation.discoveredSeals,
                easterEggClaimed = finalClaimed,
                proState = nextPro,
                showAllSealsCelebrationModal = state.showAllSealsCelebrationModal || freshlyClaimed,
                statusBanner = if (evaluation.isNewSeal || showRepeatNotice) {
                    "${evaluation.statusMessage} (${evaluation.discoveredCount}/${evaluation.totalSeals} Seals Found)"
                } else {
                    state.statusBanner
                }
            )
        }
        persistCurrent()
        return evaluation.isNewSeal
    }

    fun dismissAllSealsCelebrationModal() {
        _uiState.update { it.copy(showAllSealsCelebrationModal = false) }
    }

    fun dismissCelebration() {
        _uiState.update { state ->
            val next = state.celebrationQueue.firstOrNull()
            val remaining = if (state.celebrationQueue.isNotEmpty()) {
                state.celebrationQueue.drop(1)
            } else {
                emptyList()
            }
            state.copy(
                activeCelebration = next,
                celebrationQueue = remaining
            )
        }
    }

    private fun triggerCelebration(
        title: String,
        subtitle: String,
        section: String,
        badge: CelebrationBadge,
        showShareStoryCta: Boolean = false
    ) {
        val event = TargetCelebrationEvent(
            id = System.nanoTime(),
            title = title,
            subtitle = subtitle,
            section = section,
            badge = badge,
            showShareStoryCta = showShareStoryCta
        )
        _uiState.update { state ->
            val alreadyActive = state.activeCelebration?.let {
                it.title == event.title && it.section == event.section
            } == true
            val alreadyQueued = state.celebrationQueue.any {
                it.title == event.title && it.section == event.section
            }
            if (alreadyActive || alreadyQueued) {
                state
            } else if (state.activeCelebration == null) {
                state.copy(activeCelebration = event)
            } else {
                state.copy(celebrationQueue = (state.celebrationQueue + event).takeLast(10))
            }
        }
    }

    fun clearAllData() {
        val currentTheme = _uiState.value.theme
        val currentCustom = _uiState.value.customization
        val currentPro = _uiState.value.proState
        val currentIcon = _uiState.value.selectedAppIconBackground.key
        val currentMatchIcon = _uiState.value.matchAppIconToTheme
        val preservedClaimed = _uiState.value.easterEggClaimed || easterEggDeviceGuard.isClaimedOnDevice()
        val preservedSeals = EasterEggManager.sanitizeDiscoveredSeals(
            _uiState.value.discoveredEasterEggs + easterEggDeviceGuard.loadDiscoveredSealsOnDevice()
        ).sorted()
        viewModelScope.launch {
            val empty = repository.clearAllStorage(
                currentTheme = currentTheme,
                currentCustomization = currentCustom,
                currentProState = currentPro,
                currentAppIconBackground = currentIcon,
                currentMatchAppIconToTheme = currentMatchIcon,
                currentEasterEggClaimed = preservedClaimed,
                currentDiscoveredEasterEggs = preservedSeals
            )
            stepTracker.anchorManualSteps(0)
            _uiState.update {
                it.copy(
                    habits = empty.habits,
                    completedTasks = empty.completedTasks,
                    todoTasks = empty.todoTasks,
                    todoXp = empty.todoXp,
                    tapasyaUnlocked = empty.tapasyaUnlocked,
                    lastChecklistClearBonusDate = "",
                    workouts = empty.workouts,
                    wellnessLogs = empty.wellnessLogs,
                    goals = empty.goals,
                    stepLog = empty.stepLog,
                    foodLogs = empty.foodLogs,
                    nutritionGoal = empty.nutritionGoal,
                    trainingProfile = empty.trainingProfile,
                    customExercises = empty.customExercises,
                    activeWorkoutSessionSummary = null,
                    aiWorkoutState = AiWorkoutState.Idle,
                    aiFoodState = AiFoodState.Idle,
                    statusBanner = "All personal data cleared."
                )
            }
            VeeryaNotificationManager.cancelTwoHourTodoReminders(appContext)
        }
    }
}

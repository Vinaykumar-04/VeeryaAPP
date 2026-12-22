package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveSessionDraft
import com.example.data.ActiveSessionExerciseDraft
import com.example.data.ActiveSetLogDraft
import com.example.data.AnatomicalMuscle
import com.example.data.CuratedExercise
import com.example.data.CustomSplitExercise
import com.example.data.CustomWorkoutSplit
import com.example.data.DateUtils
import com.example.data.TrainCatalog36
import com.example.data.WorkoutLog
import com.example.data.train.TrainProgramEntity
import com.example.data.train.TrainRoomRepository
import com.example.data.train.TrainSessionEntity
import com.example.data.train.TrainSetEntity
import com.example.domain.BlueprintExerciseSpec
import com.example.domain.MetCalorieCalculator
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgramBlueprint
import com.example.domain.ProgressionEngine
import com.example.domain.SessionProgramBuilder
import com.example.domain.SessionWizardAnswers
import com.example.domain.SetMilestoneCelebration
import com.example.domain.WizardSplit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

enum class TrainDestination {
    HOME,
    SESSION_BUILDER,
    ANATOMY_HEATMAP,
    EXERCISE_LIBRARY,
    SPLITS_CUSTOMIZER,
    WORKOUT_HISTORY,
    ACTIVE_SESSION,
    SESSION_COMPLETE
}

data class SessionCompleteReport(
    val sessionId: String,
    val title: String,
    val splitType: String,
    val durationMinutes: Int,
    val totalWorkingSets: Int,
    val totalWarmUpSets: Int,
    val totalVolumeKg: Double,
    val prCount: Int,
    val prExerciseNames: List<String>,
    val estimatedCaloriesBurned: Int,
    val workedMuscles: List<AnatomicalMuscle>,
    val syncedToFuel: Boolean = true,
    val syncedToUnifiedHeatmap: Boolean = true,
    val isAiCalorieEstimate: Boolean = false,
    val isManualCalorieOverride: Boolean = false,
    val aiCalorieIntensity: String = "",
    val aiCalorieBreakdown: String = "",
    val aiCalorieLoading: Boolean = false,
    val aiCalorieError: String? = null,
    val milestoneWeightsKg: List<Int> = emptyList(),
    val congratulatoryLine: String = "",
    val savedRoutineExercises: List<CustomSplitExercise> = emptyList()
)

data class SessionSyncPayload(
    val newWorkoutLogs: List<WorkoutLog>,
    val report: SessionCompleteReport
)

data class TrainUiState(
    val destination: TrainDestination = TrainDestination.HOME,
    val activeProgram: ProgramBlueprint? = null,
    val savedPrograms: List<ProgramBlueprint> = emptyList(),
    val wizardAnswers: SessionWizardAnswers = SessionWizardAnswers(),
    val wizardStepIndex: Int = 0, // 0..10 = 11 questions, 11 = customizable blueprint summary
    val draftBlueprint: ProgramBlueprint? = null,
    val activeSession: ActiveSessionDraft? = null,
    val activeExerciseIndex: Int = 0,
    val selectedSetIndex: Int = 0,
    val completedReport: SessionCompleteReport? = null,
    val workouts: List<WorkoutLog> = emptyList(),
    val customSplits: List<CustomWorkoutSplit> = emptyList(),
    val weightUnit: String = "kg",
    val bodyWeightKg: Double = 70.0,
    val muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot> = emptyMap(),
    val feedbackMessage: String? = null,
    val latestMilestoneCelebration: SetMilestoneCelebration? = null,
    val isEstimatingTodayAiCalories: Boolean = false,
    val todayCaloriesAiEstimated: Boolean = false,
    val todayAiCalorieError: String? = null
)

/**
 * Dedicated ViewModel for the redesigned Train module.
 * Coordinates Room persistence (when repository is supplied), 10-question SessionBuilder wizard,
 * ultra-minimal ActiveSession runner (3-6 working sets, Set 1 W warm-up exclusion, isolated
 * in-session variation swaps, HIIT rounds), 3D Anatomy Heatmap telemetry, Gemini AI calorie
 * estimation (AI-first with manual override fallback), and completion sync into VeeryaViewModel
 * (Fuel calories & 3-in-1 Unified Heatmap).
 */
class TrainViewModel(
    private val roomRepository: TrainRoomRepository? = null,
    private val aiServiceFactory: () -> com.example.ai.VeeryaAiService = { com.example.ai.VeeryaAiService() }
) : ViewModel() {

    private val aiService: com.example.ai.VeeryaAiService by lazy { aiServiceFactory() }

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _uiState = MutableStateFlow(
        TrainUiState(
            muscleReadiness = ProgressionEngine.computeMuscleReadinessSnapshots(emptyList())
        )
    )
    val uiState: StateFlow<TrainUiState> = _uiState.asStateFlow()

    private var lastDiscardedSessionId: String? = null
    private var lastCompletedExerciseSummary: List<String> = emptyList()
    private var lastCompletedActivityKey: String = "moderately_active"
    private var lastCompletedIsHiit: Boolean = false

    init {
        observeRoomIfAvailable()
    }

    private fun observeRoomIfAvailable() {
        val repo = roomRepository ?: return
        viewModelScope.launch {
            repo.programs
                .catch { /* Preserve in-memory fallback offline if Room emits transient error */ }
                .collect { entities ->
                    val blueprints = entities.mapNotNull { entity -> entity.toBlueprintOrNull(json) }
                    val active = entities.firstOrNull { it.isActive }?.toBlueprintOrNull(json)
                        ?: blueprints.firstOrNull()
                    _uiState.update { state ->
                        val activityKey = active?.activityLevelKey ?: state.wizardAnswers.activityLevelKey
                        state.copy(
                            savedPrograms = blueprints,
                            activeProgram = active ?: state.activeProgram,
                            muscleReadiness = ProgressionEngine.computeMuscleReadinessSnapshots(
                                workouts = state.workouts,
                                activityLevelKey = activityKey
                            )
                        )
                    }
                }
        }
        viewModelScope.launch {
            repo.inProgressSession
                .catch { /* Keep session runner crash-free if Room stream errors */ }
                .collect { entity ->
                    if (entity != null &&
                        entity.sessionId != lastDiscardedSessionId &&
                        _uiState.value.activeSession == null &&
                        entity.draftJson.isNotBlank()
                    ) {
                        val restored = runCatching {
                            json.decodeFromString<ActiveSessionDraft>(entity.draftJson)
                        }.getOrNull()
                        if (restored != null) {
                            _uiState.update { it.copy(activeSession = restored) }
                        }
                    }
                }
        }
    }

    /** Called by VeeryaApp whenever global workspace state updates (workouts, customSplits, Settings weightUnit/bodyWeight). */
    fun bindExternalContext(
        workouts: List<WorkoutLog>,
        customSplits: List<CustomWorkoutSplit>,
        weightUnit: String,
        bodyWeightKg: Double
    ) {
        _uiState.update { state ->
            val activityKey = state.activeProgram?.activityLevelKey ?: state.wizardAnswers.activityLevelKey
            state.copy(
                workouts = workouts,
                customSplits = customSplits,
                weightUnit = if (weightUnit.equals("lbs", ignoreCase = true)) "lbs" else "kg",
                bodyWeightKg = bodyWeightKg.coerceIn(35.0, 200.0),
                muscleReadiness = ProgressionEngine.computeMuscleReadinessSnapshots(
                    workouts = workouts,
                    activityLevelKey = activityKey
                )
            )
        }
    }

    fun navigateTo(destination: TrainDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun navigateBackToHome() {
        _uiState.update { it.copy(destination = TrainDestination.HOME) }
    }

    fun clearFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    // ═══════════════════════ 10-QUESTION SESSION BUILDER WIZARD ═══════════════════════

    fun openSessionBuilder() {
        _uiState.update {
            it.copy(
                destination = TrainDestination.SESSION_BUILDER,
                wizardStepIndex = 0,
                draftBlueprint = null
            )
        }
    }

    fun updateWizardAnswers(transform: (SessionWizardAnswers) -> SessionWizardAnswers) {
        _uiState.update { state ->
            val nextAnswers = transform(state.wizardAnswers)
            state.copy(wizardAnswers = nextAnswers)
        }
    }

    fun advanceWizardStep() {
        _uiState.update { state ->
            if (state.wizardStepIndex < 10) {
                state.copy(wizardStepIndex = state.wizardStepIndex + 1)
            } else {
                val blueprint = SessionProgramBuilder.buildBlueprint(state.wizardAnswers)
                state.copy(
                    wizardStepIndex = 11,
                    draftBlueprint = blueprint
                )
            }
        }
    }

    fun previousWizardStep() {
        _uiState.update { state ->
            if (state.wizardStepIndex > 0) {
                state.copy(wizardStepIndex = state.wizardStepIndex - 1)
            } else {
                state.copy(destination = TrainDestination.HOME)
            }
        }
    }

    fun updateDraftBlueprintName(name: String) {
        _uiState.update { state ->
            val bp = state.draftBlueprint ?: return@update state
            state.copy(draftBlueprint = bp.copy(name = name.take(40)))
        }
    }

    fun updateDraftBlueprintExercise(
        slotId: String,
        displayName: String? = null,
        setCount: Int? = null,
        minReps: Int? = null,
        maxReps: Int? = null,
        restSeconds: Int? = null,
        includeSetOneWarmUp: Boolean? = null
    ) {
        _uiState.update { state ->
            val bp = state.draftBlueprint ?: return@update state
            val updated = bp.exercises.map { spec ->
                if (spec.slotId != slotId) {
                    spec
                } else {
                    val safeMin = (minReps ?: spec.minReps).coerceIn(1, 50)
                    val safeMax = (maxReps ?: spec.maxReps).coerceIn(safeMin, 60)
                    spec.copy(
                        displayName = displayName?.trim()?.ifBlank { spec.displayName } ?: spec.displayName,
                        setCount = setCount?.let {
                            ProgressionEngine.clampSetCountForRole(it, spec.isPrimaryMuscle)
                        } ?: spec.setCount,
                        minReps = safeMin,
                        maxReps = safeMax,
                        restSeconds = (restSeconds ?: spec.restSeconds).coerceIn(15, 240),
                        includeSetOneWarmUp = includeSetOneWarmUp ?: spec.includeSetOneWarmUp
                    )
                }
            }
            state.copy(draftBlueprint = bp.copy(exercises = updated))
        }
    }

    fun activateDraftBlueprint(onSyncCustomSplit: ((CustomWorkoutSplit) -> Unit)? = null) {
        val blueprint = _uiState.value.draftBlueprint
            ?: SessionProgramBuilder.buildBlueprint(_uiState.value.wizardAnswers)
        val sanitized = blueprint.copy(
            name = blueprint.name.trim().ifBlank { "Veerya Training Program" },
            exercises = blueprint.exercises.map { spec ->
                spec.copy(setCount = ProgressionEngine.clampSetCountForRole(spec.setCount, spec.isPrimaryMuscle))
            }
        )

        _uiState.update { state ->
            val updatedSaved = listOf(sanitized) + state.savedPrograms.filterNot { it.id == sanitized.id }
            state.copy(
                activeProgram = sanitized,
                savedPrograms = updatedSaved,
                draftBlueprint = null,
                destination = TrainDestination.HOME,
                muscleReadiness = ProgressionEngine.computeMuscleReadinessSnapshots(
                    workouts = state.workouts,
                    activityLevelKey = sanitized.activityLevelKey
                ),
                feedbackMessage = "Program activated: ${sanitized.name}"
            )
        }

        // Persist to Room
        roomRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveAndActivateProgram(sanitized.toEntity(json))
            }
        }

        // Also mirror into CustomWorkoutSplit so Splits & Customizer stays unified
        onSyncCustomSplit?.invoke(sanitized.toCustomWorkoutSplit())
    }

    fun activateQuickSplitPreset(split: WizardSplit, onSyncCustomSplit: ((CustomWorkoutSplit) -> Unit)? = null) {
        val answers = _uiState.value.wizardAnswers.copy(splitKey = split.key)
        val blueprint = SessionProgramBuilder.buildBlueprint(answers)
        _uiState.update { it.copy(wizardAnswers = answers, draftBlueprint = blueprint) }
        activateDraftBlueprint(onSyncCustomSplit)
    }

    // ═══════════════════════ ACTIVE SESSION RUNNER ═══════════════════════

    fun startTodaySession() {
        val state = _uiState.value
        if (state.activeSession != null) {
            _uiState.update { it.copy(destination = TrainDestination.ACTIVE_SESSION) }
            return
        }

        val program = state.activeProgram
        val draft = if (program != null && program.exercises.isNotEmpty()) {
            buildSessionDraftFromBlueprint(program, state.workouts, state.weightUnit)
        } else {
            val auto = ProgressionEngine.generateRecoveryAwareAutoSplit(
                workouts = state.workouts,
                fatigueMap = ProgressionEngine.compute72HourMuscleFatigue(
                    workouts = state.workouts,
                    activityLevelKey = state.wizardAnswers.activityLevelKey
                )
            )
            buildSessionDraftFromExercises(
                title = auto.title,
                splitType = auto.splitType,
                exercises = auto.exercises,
                history = state.workouts,
                weightUnit = state.weightUnit,
                goalKey = state.wizardAnswers.goalKey,
                activityLevelKey = state.wizardAnswers.activityLevelKey
            )
        }

        _uiState.update {
            it.copy(
                activeSession = draft,
                activeExerciseIndex = 0,
                selectedSetIndex = 0,
                destination = TrainDestination.ACTIVE_SESSION
            )
        }
        persistActiveSessionToRoom(draft)
    }

    fun startSessionForMuscle(muscle: AnatomicalMuscle) {
        val state = _uiState.value
        val candidates = TrainCatalog36.forAnatomicalMuscle(muscle).take(5)
        if (candidates.isEmpty()) return
        val draft = buildSessionDraftFromExercises(
            title = "${muscle.label} Focus Session",
            splitType = muscle.label,
            exercises = candidates,
            history = state.workouts,
            weightUnit = state.weightUnit,
            goalKey = state.activeProgram?.goalKey ?: state.wizardAnswers.goalKey,
            activityLevelKey = state.activeProgram?.activityLevelKey ?: state.wizardAnswers.activityLevelKey
        )
        _uiState.update {
            it.copy(
                activeSession = draft,
                activeExerciseIndex = 0,
                selectedSetIndex = 0,
                destination = TrainDestination.ACTIVE_SESSION
            )
        }
        persistActiveSessionToRoom(draft)
    }

    fun startSessionFromCustomSplit(split: CustomWorkoutSplit) {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val exerciseDrafts = split.exercises.mapIndexed { idx, ex ->
            val catalog = TrainCatalog36.byId(ex.exerciseId) ?: TrainCatalog36.findByName(ex.name)
            val displayName = ex.name
            val lastPerf = resolveLastSessionPerformance(displayName, state.workouts)
            val safeSets = ProgressionEngine.clampSetCount(ex.sets)
            val setWeightKg = lastPerf?.first ?: 0.0
            val setReps = lastPerf?.second ?: 0
            ActiveSessionExerciseDraft(
                slotId = "slot_${now}_$idx",
                baseExerciseId = catalog?.id ?: ex.exerciseId,
                displayName = displayName,
                primaryMuscleKey = catalog?.primaryMuscle?.name ?: ex.primaryMuscleKey,
                secondaryMuscleKeys = catalog?.secondaryMuscles?.map { it.name }.orEmpty(),
                isCompound = catalog?.isCompound ?: true,
                metValue = catalog?.metValue ?: 5.5,
                minReps = ex.minReps,
                maxReps = ex.maxReps,
                restSeconds = ex.restSeconds,
                sets = (1..safeSets).map { setNum ->
                    ActiveSetLogDraft(
                        setNumber = setNum,
                        weightKg = setWeightKg,
                        reps = setReps,
                        completed = false,
                        isWarmUp = false
                    )
                }
            )
        }
        if (exerciseDrafts.isEmpty()) return
        val draft = ActiveSessionDraft(
            sessionId = "sess_$now",
            title = split.name,
            splitType = split.focusLabel,
            startedAtEpochMs = now,
            restDurationSec = exerciseDrafts.first().restSeconds,
            exercises = exerciseDrafts,
            goalKey = state.activeProgram?.goalKey ?: state.wizardAnswers.goalKey,
            activityLevelKey = state.activeProgram?.activityLevelKey ?: state.wizardAnswers.activityLevelKey
        )
        _uiState.update {
            it.copy(
                activeSession = draft,
                activeExerciseIndex = 0,
                selectedSetIndex = 0,
                destination = TrainDestination.ACTIVE_SESSION
            )
        }
        persistActiveSessionToRoom(draft)
    }

    fun startSessionFromCustomPlan(
        planName: String,
        splitType: String,
        exercises: List<com.example.domain.CustomPlanExerciseSpec>
    ) {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        val exerciseDrafts = exercises.mapIndexed { idx, ex ->
            val catalog = TrainCatalog36.byId(ex.exerciseId) ?: TrainCatalog36.findByName(ex.name)
            val lastPerf = resolveLastSessionPerformance(ex.name, state.workouts)
            val safeSets = ProgressionEngine.clampSetCount(ex.sets)
            val setWeightKg = lastPerf?.first ?: 0.0
            val setReps = lastPerf?.second ?: 0
            ActiveSessionExerciseDraft(
                slotId = "slot_plan_${now}_$idx",
                baseExerciseId = catalog?.id ?: ex.exerciseId,
                displayName = ex.name,
                primaryMuscleKey = catalog?.primaryMuscle?.name ?: ex.primaryMuscleKey,
                secondaryMuscleKeys = catalog?.secondaryMuscles?.map { it.name }.orEmpty(),
                isCompound = catalog?.isCompound ?: true,
                metValue = catalog?.metValue ?: 5.0,
                minReps = ex.minReps.coerceIn(1, 50),
                maxReps = ex.maxReps.coerceIn(ex.minReps.coerceIn(1, 50), 60),
                restSeconds = ex.restSeconds.coerceIn(30, 300),
                sets = (1..safeSets).map { setNum ->
                    ActiveSetLogDraft(
                        setNumber = setNum,
                        weightKg = setWeightKg,
                        reps = setReps,
                        completed = false,
                        isWarmUp = false
                    )
                }
            )
        }
        if (exerciseDrafts.isEmpty()) return
        val draft = ActiveSessionDraft(
            sessionId = "sess_plan_$now",
            title = planName,
            splitType = splitType.ifBlank { "Custom" },
            startedAtEpochMs = now,
            restDurationSec = exerciseDrafts.first().restSeconds,
            exercises = exerciseDrafts,
            goalKey = state.activeProgram?.goalKey ?: state.wizardAnswers.goalKey,
            activityLevelKey = state.activeProgram?.activityLevelKey ?: state.wizardAnswers.activityLevelKey
        )
        _uiState.update {
            it.copy(
                activeSession = draft,
                activeExerciseIndex = 0,
                selectedSetIndex = 0,
                destination = TrainDestination.ACTIVE_SESSION
            )
        }
        persistActiveSessionToRoom(draft)
    }

    fun startSingleExerciseQuickSession(exercise: CuratedExercise) {
        val state = _uiState.value
        val draft = buildSessionDraftFromExercises(
            title = "${exercise.name} Session",
            splitType = exercise.filterGroup.label,
            exercises = listOf(exercise),
            history = state.workouts,
            weightUnit = state.weightUnit,
            goalKey = state.activeProgram?.goalKey ?: state.wizardAnswers.goalKey,
            activityLevelKey = state.activeProgram?.activityLevelKey ?: state.wizardAnswers.activityLevelKey
        )
        _uiState.update {
            it.copy(
                activeSession = draft,
                activeExerciseIndex = 0,
                selectedSetIndex = 0,
                destination = TrainDestination.ACTIVE_SESSION
            )
        }
        persistActiveSessionToRoom(draft)
    }

    fun resumeActiveSession() {
        if (_uiState.value.activeSession != null) {
            _uiState.update { it.copy(destination = TrainDestination.ACTIVE_SESSION) }
        }
    }

    fun minimizeActiveSession() {
        _uiState.update { it.copy(destination = TrainDestination.HOME) }
    }

    fun discardActiveSession() {
        val id = _uiState.value.activeSession?.sessionId
        if (id != null) {
            lastDiscardedSessionId = id
        }
        _uiState.update {
            it.copy(
                activeSession = null,
                activeExerciseIndex = 0,
                selectedSetIndex = 0,
                destination = TrainDestination.HOME,
                feedbackMessage = "Session discarded"
            )
        }
        if (id != null) {
            roomRepository?.let { repo ->
                viewModelScope.launch {
                    runCatching { repo.discardSession(id) }
                }
            }
        }
    }

    fun selectExerciseIndex(index: Int) {
        val draft = _uiState.value.activeSession ?: return
        val clamped = index.coerceIn(0, (draft.exercises.lastIndex).coerceAtLeast(0))
        val targetExercise = draft.exercises.getOrNull(clamped)
        val firstIncomplete = targetExercise?.sets?.indexOfFirst { !it.completed }?.takeIf { it >= 0 } ?: 0
        _uiState.update {
            it.copy(
                activeExerciseIndex = clamped,
                selectedSetIndex = firstIncomplete
            )
        }
    }

    fun selectSetIndex(setIndex: Int) {
        val draft = _uiState.value.activeSession ?: return
        val ex = draft.exercises.getOrNull(_uiState.value.activeExerciseIndex) ?: return
        val clamped = setIndex.coerceIn(0, (ex.sets.lastIndex).coerceAtLeast(0))
        _uiState.update { it.copy(selectedSetIndex = clamped) }
    }

    /**
     * Updates Weight (stored normalized in kg) and Reps for the specified set.
     * For non-warm-up sets, automatically carries forward the entered values to all
     * subsequent UNCOMPLETED sets in the same exercise so Set 2+ inherit Set 1,
     * while leaving already-completed sets untouched and allowing manual overrides on any set.
     */
    fun updateSetValues(slotId: String, setNumber: Int, weightKg: Double, reps: Int) {
        val safeWeight = weightKg.coerceIn(0.0, 1000.0)
        val safeReps = reps.coerceIn(0, 200)
        mutateActiveSession { draft ->
            draft.copy(
                exercises = draft.exercises.map { ex ->
                    if (ex.slotId != slotId) {
                        ex
                    } else {
                        val editedSet = ex.sets.firstOrNull { it.setNumber == setNumber }
                        val shouldCarryForward = editedSet != null && !editedSet.isWarmUp
                        ex.copy(
                            sets = ex.sets.map { s ->
                                when {
                                    s.setNumber == setNumber -> s.copy(weightKg = safeWeight, reps = safeReps)
                                    shouldCarryForward && s.setNumber > setNumber && !s.completed ->
                                        s.copy(weightKg = safeWeight, reps = safeReps)
                                    else -> s
                                }
                            }
                        )
                    }
                }
            )
        }
    }

    /**
     * Toggles the optional Warm-Up (`W`) tag on Set 1 ONLY.
     * Warm-up sets are strictly excluded from 1RM PR badges and double progression calculations.
     */
    fun toggleSetOneWarmUp(slotId: String) {
        mutateActiveSession { draft ->
            draft.copy(
                exercises = draft.exercises.map { ex ->
                    if (ex.slotId != slotId) ex
                    else ex.copy(
                        sets = ex.sets.map { s ->
                            if (s.setNumber == 1) {
                                val nextWarmUp = !s.isWarmUp
                                s.copy(
                                    isWarmUp = nextWarmUp,
                                    isPr = if (nextWarmUp) false else s.isPr,
                                    milestoneKg = if (nextWarmUp) null else s.milestoneKg
                                )
                            } else s
                        }
                    )
                }
            )
        }
    }

    fun clearMilestoneCelebration() {
        _uiState.update { it.copy(latestMilestoneCelebration = null) }
    }

    fun completeSet(slotId: String, setNumber: Int): Boolean {
        val state = _uiState.value
        val draft = state.activeSession ?: return false
        val exercise = draft.exercises.firstOrNull { it.slotId == slotId } ?: return false
        val targetSet = exercise.sets.firstOrNull { it.setNumber == setNumber } ?: return false

        if (targetSet.reps <= 0) {
            _uiState.update { it.copy(feedbackMessage = "Enter reps before logging Set $setNumber") }
            return false
        }

        val priorWorkingSets = exercise.sets.filter { it.completed && !it.isWarmUp && it.setNumber != setNumber }
        val priorSessionBest1Rm = priorWorkingSets
            .maxOfOrNull { ProgressionEngine.estimatedOneRepMaxKg(it.weightKg, it.reps) }
            ?: 0.0
        val priorSessionBestWeight = priorWorkingSets
            .maxOfOrNull { it.weightKg }
            ?: 0.0

        val celebration = ProgressionEngine.detectSetMilestoneCelebration(
            exerciseName = exercise.displayName,
            weightKg = targetSet.weightKg,
            reps = targetSet.reps,
            history = state.workouts,
            sessionPriorBest1RmKg = priorSessionBest1Rm,
            sessionPriorBestWeightKg = priorSessionBestWeight,
            isWarmUp = targetSet.isWarmUp,
            weightUnit = state.weightUnit
        )
        val isPr = celebration?.isPr == true
        val est1Rm = if (targetSet.isWarmUp) 0.0
        else ProgressionEngine.estimatedOneRepMaxKg(targetSet.weightKg, targetSet.reps)

        val now = System.currentTimeMillis()
        val restSec = if (draft.isHiitMode) draft.hiitRestSeconds else exercise.restSeconds.coerceIn(20, 240)

        mutateActiveSession { current ->
            current.copy(
                restDurationSec = restSec,
                restEndEpochMs = now + restSec * 1000L,
                exercises = current.exercises.map { ex ->
                    if (ex.slotId != slotId) {
                        ex
                    } else {
                        ex.copy(
                            sets = ex.sets.map { s ->
                                when {
                                    s.setNumber == setNumber -> s.copy(
                                        completed = true,
                                        isPr = isPr,
                                        estimated1RmKg = est1Rm,
                                        milestoneKg = celebration?.milestoneKg
                                    )
                                    !targetSet.isWarmUp && s.setNumber > setNumber && !s.completed && s.reps == 0 && s.weightKg == 0.0 ->
                                        s.copy(weightKg = targetSet.weightKg, reps = targetSet.reps)
                                    else -> s
                                }
                            }
                        )
                    }
                }
            )
        }

        // Auto-select next incomplete set in the active exercise
        val updatedEx = _uiState.value.activeSession?.exercises?.firstOrNull { it.slotId == slotId }
        val nextSetIdx = updatedEx?.sets?.indexOfFirst { !it.completed }
        _uiState.update { cur ->
            cur.copy(
                selectedSetIndex = if (nextSetIdx != null && nextSetIdx >= 0) nextSetIdx else cur.selectedSetIndex,
                latestMilestoneCelebration = celebration
            )
        }

        val previousBestWeight = exercise.sets
            .filter { it.completed && !it.isWarmUp && it.setNumber != setNumber }
            .maxOfOrNull { it.weightKg } ?: 0.0
        val milestone = com.example.domain.MilestoneDetector.evaluateWorkingSet(
            exerciseName = exercise.displayName,
            weightKg = targetSet.weightKg,
            reps = targetSet.reps,
            isWarmUp = targetSet.isWarmUp,
            previousBestWeightKg = if (isPr) previousBestWeight else maxOf(previousBestWeight, targetSet.weightKg),
            weightUnit = state.weightUnit
        )
        if (milestone != null) {
            _uiState.update { it.copy(feedbackMessage = milestone.badgeLabel) }
        }
        return isPr
    }

    fun uncompleteSet(slotId: String, setNumber: Int) {
        mutateActiveSession { draft ->
            draft.copy(
                exercises = draft.exercises.map { ex ->
                    if (ex.slotId != slotId) ex
                    else ex.copy(
                        sets = ex.sets.map { s ->
                            if (s.setNumber == setNumber) {
                                s.copy(completed = false, isPr = false, estimated1RmKg = 0.0, milestoneKg = null)
                            } else s
                        }
                    )
                }
            )
        }
        _uiState.update { it.copy(latestMilestoneCelebration = null) }
    }

    /** Adds a working set up to the strict MAX_WORKING_SETS (6) cap. */
    fun addSet(slotId: String): Boolean {
        val draft = _uiState.value.activeSession ?: return false
        val exercise = draft.exercises.firstOrNull { it.slotId == slotId } ?: return false
        if (exercise.sets.size >= ProgressionEngine.MAX_WORKING_SETS) {
            _uiState.update { it.copy(feedbackMessage = "Max ${ProgressionEngine.MAX_WORKING_SETS} sets per exercise") }
            return false
        }
        val last = exercise.sets.lastOrNull()
        val nextNum = (last?.setNumber ?: 0) + 1
        val newSet = ActiveSetLogDraft(
            setNumber = nextNum,
            weightKg = last?.weightKg ?: 0.0,
            reps = last?.reps ?: 0,
            completed = false,
            isWarmUp = false
        )
        mutateActiveSession { current ->
            current.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.slotId != slotId) ex
                    else ex.copy(sets = ex.sets + newSet)
                }
            )
        }
        _uiState.update { it.copy(selectedSetIndex = nextNum - 1) }
        return true
    }

    /**
     * Removes the last set ONLY if the exercise has > role minimum sets
     * (3 for primary exercises, 2 for secondary/lighter exercises).
     */
    fun removeLastSet(slotId: String): Boolean {
        val draft = _uiState.value.activeSession ?: return false
        val exercise = draft.exercises.firstOrNull { it.slotId == slotId } ?: return false
        val minRoleSets = ProgressionEngine.minSetsForRole(exercise.isPrimaryMuscle)
        if (exercise.sets.size <= minRoleSets) {
            val lockMsg = if (exercise.isPrimaryMuscle) {
                ProgressionEngine.MIN_SETS_LOCK_MESSAGE
            } else {
                ProgressionEngine.MIN_SECONDARY_SETS_LOCK_MESSAGE
            }
            _uiState.update { it.copy(feedbackMessage = lockMsg) }
            return false
        }
        mutateActiveSession { current ->
            current.copy(
                exercises = current.exercises.map { ex ->
                    if (ex.slotId != slotId) ex
                    else ex.copy(sets = ex.sets.dropLast(1))
                }
            )
        }
        val nextLast = (exercise.sets.size - 2).coerceAtLeast(0)
        _uiState.update { it.copy(selectedSetIndex = it.selectedSetIndex.coerceAtMost(nextLast)) }
        return true
    }

    /**
     * Swaps an exercise's variation for TODAY'S SESSION ONLY.
     * Strictly isolated: never mutates `activeProgram`, `savedPrograms`, or `customSplits`.
     * Prefills uncompleted sets with the swapped variation's last-logged Weight & Reps if available.
     */
    fun swapActiveExerciseVariation(slotId: String, newVariationName: String) {
        val cleanName = newVariationName.trim()
        if (cleanName.isBlank()) return
        val matchedCatalog = TrainCatalog36.findByName(cleanName)
        val lastPerf = resolveLastSessionPerformance(cleanName, _uiState.value.workouts)
        mutateActiveSession { draft ->
            draft.copy(
                exercises = draft.exercises.map { ex ->
                    if (ex.slotId != slotId) {
                        ex
                    } else {
                        val updatedSets = if (lastPerf != null) {
                            ex.sets.map { s ->
                                if (!s.completed && !s.isWarmUp) {
                                    s.copy(weightKg = lastPerf.first, reps = lastPerf.second)
                                } else s
                            }
                        } else {
                            ex.sets
                        }
                        ex.copy(
                            displayName = cleanName,
                            baseExerciseId = matchedCatalog?.id ?: ex.baseExerciseId,
                            sets = updatedSets
                        )
                    }
                }
            )
        }
        _uiState.update { it.copy(feedbackMessage = "Swapped for today only: $cleanName") }
    }

    /**
     * Checks whether the current exercise satisfies its minimum working sets before advancing on swipe-left.
     */
    fun completedWorkingSetsCount(exercise: ActiveSessionExerciseDraft): Int {
        return exercise.sets.count { it.completed && !it.isWarmUp }
    }

    fun advanceToNextExercise(forceUnderMinimum: Boolean = false): Boolean {
        val state = _uiState.value
        val draft = state.activeSession ?: return false
        val currentEx = draft.exercises.getOrNull(state.activeExerciseIndex) ?: return false
        val workingDone = completedWorkingSetsCount(currentEx)
        val minRequired = ProgressionEngine.minSetsForRole(currentEx.isPrimaryMuscle)
        if (!forceUnderMinimum && workingDone < minRequired) {
            _uiState.update {
                it.copy(feedbackMessage = "Complete at least $minRequired working sets before moving on ($workingDone/$minRequired done)")
            }
            return false
        }
        val nextIndex = state.activeExerciseIndex + 1
        return if (nextIndex <= draft.exercises.lastIndex) {
            selectExerciseIndex(nextIndex)
            true
        } else {
            false
        }
    }

    fun adjustRestSeconds(deltaSec: Int) {
        val now = System.currentTimeMillis()
        mutateActiveSession { draft ->
            val currentRemaining = draft.remainingRestSeconds(now)
            val nextRemaining = (currentRemaining + deltaSec).coerceIn(0, 300)
            if (nextRemaining == 0) {
                draft.copy(restEndEpochMs = 0L)
            } else {
                draft.copy(
                    restDurationSec = maxOf(draft.restDurationSec, nextRemaining),
                    restEndEpochMs = now + nextRemaining * 1000L
                )
            }
        }
    }

    fun skipRest() {
        mutateActiveSession { it.copy(restEndEpochMs = 0L) }
    }

    /**
     * Completes the active session, computes volume, working sets, NEW PRs (excluding warm-up W),
     * instant MET baseline calories, immediately triggers Gemini AI calorie burn estimation
     * (AI-first, with manual override fallback if offline/error), persists COMPLETED record to Room,
     * and returns a sync payload for VeeryaViewModel (Fuel calories + WorkoutLog history + Unified Heatmap).
     */
    fun finishActiveSession(
        onUpdateSyncedCalories: ((Int) -> Unit)? = null,
        onSyncToApp: ((SessionSyncPayload) -> Unit)? = null
    ): SessionSyncPayload? {
        val state = _uiState.value
        val draft = state.activeSession ?: return null
        val now = System.currentTimeMillis()
        val elapsedSeconds = ((now - draft.startedAtEpochMs) / 1000L).toInt().coerceAtLeast(60)
        val durationMinutes = (elapsedSeconds / 60.0).roundToInt().coerceAtLeast(1)
        val todayKey = DateUtils.localDateKey()

        var totalWorkingSets = 0
        var totalWarmUpSets = 0
        var totalVolumeKg = 0.0
        var prCount = 0
        val prNames = mutableListOf<String>()
        val milestoneWeightsKg = linkedSetOf<Int>()
        val workedMuscles = linkedSetOf<AnatomicalMuscle>()
        val newLogs = mutableListOf<WorkoutLog>()
        val weightedMets = mutableListOf<Double>()
        val exerciseSummaries = mutableListOf<String>()

        draft.exercises.forEachIndexed { idx, ex ->
            val completedSets = ex.sets.filter { it.completed }
            if (completedSets.isEmpty()) return@forEachIndexed

            val warmups = completedSets.filter { it.isWarmUp }
            val working = completedSets.filter { !it.isWarmUp }
            totalWarmUpSets += warmups.size
            totalWorkingSets += working.size

            val effectiveSets = working.ifEmpty { completedSets }
            effectiveSets.forEach { set ->
                totalVolumeKg += (set.weightKg.coerceAtLeast(0.0) * set.reps.coerceAtLeast(1))
            }

            val exercisePrs = working.count { it.isPr }
            if (exercisePrs > 0) {
                prCount += exercisePrs
                prNames.add(ex.displayName)
            }
            working.forEach { set ->
                val detected = set.milestoneKg ?: ProgressionEngine.detectWeightMilestoneKg(
                    weightKg = set.weightKg,
                    isWarmUp = false
                )
                if (detected != null) {
                    milestoneWeightsKg.add(detected)
                }
            }

            weightedMets.add(ex.metValue)
            runCatching { AnatomicalMuscle.valueOf(ex.primaryMuscleKey) }.getOrNull()?.let { workedMuscles.add(it) }
            ex.secondaryMuscleKeys.forEach { key ->
                runCatching { AnatomicalMuscle.valueOf(key) }.getOrNull()?.let { workedMuscles.add(it) }
            }

            val topSet = effectiveSets.maxByOrNull {
                ProgressionEngine.estimatedOneRepMaxKg(it.weightKg, it.reps)
            } ?: effectiveSets.first()

            val weightLabel = if (topSet.weightKg > 0.0) " @ ${topSet.weightKg.roundToInt()}kg" else " bodyweight"
            exerciseSummaries.add("${ex.displayName}: ${effectiveSets.size} sets x ${topSet.reps} reps$weightLabel")

            newLogs.add(
                WorkoutLog(
                    id = "w_${now}_$idx",
                    date = todayKey,
                    exercise = ex.displayName,
                    sets = effectiveSets.size.coerceAtLeast(1),
                    reps = topSet.reps.coerceAtLeast(1),
                    weight = topSet.weightKg.coerceAtLeast(0.0),
                    durationMinutes = (durationMinutes / draft.exercises.size.coerceAtLeast(1)).coerceAtLeast(5)
                )
            )
        }

        val avgMet = if (weightedMets.isEmpty()) 5.5 else weightedMets.average()
        val baselineCalories = MetCalorieCalculator.calculateSessionCalories(
            averageMet = avgMet,
            bodyWeightKg = state.bodyWeightKg,
            durationMinutes = durationMinutes,
            activityLevelKey = draft.activityLevelKey
        )

        lastCompletedExerciseSummary = exerciseSummaries.toList()
        lastCompletedActivityKey = draft.activityLevelKey
        lastCompletedIsHiit = draft.isHiitMode

        val sortedMilestones = milestoneWeightsKg.sortedDescending()
        val (_, earnedCongratulatoryLine) = ProgressionEngine.buildSessionCongratulatorySummary(
            prCount = prCount,
            prExerciseNames = prNames.distinct(),
            milestoneWeightsKg = sortedMilestones,
            totalWorkingSets = totalWorkingSets,
            totalVolumeKg = totalVolumeKg
        )

        val report = SessionCompleteReport(
            sessionId = draft.sessionId,
            title = draft.title,
            splitType = draft.splitType,
            durationMinutes = durationMinutes,
            totalWorkingSets = totalWorkingSets,
            totalWarmUpSets = totalWarmUpSets,
            totalVolumeKg = totalVolumeKg,
            prCount = prCount,
            prExerciseNames = prNames.distinct(),
            estimatedCaloriesBurned = baselineCalories,
            workedMuscles = workedMuscles.toList(),
            syncedToFuel = true,
            syncedToUnifiedHeatmap = true,
            aiCalorieLoading = true,
            milestoneWeightsKg = sortedMilestones,
            congratulatoryLine = earnedCongratulatoryLine,
            savedRoutineExercises = draft.exercises.map { ex ->
                val workingCount = ex.sets.count { !it.isWarmUp }.coerceIn(2, 8)
                CustomSplitExercise(
                    exerciseId = ex.baseExerciseId,
                    name = ex.displayName,
                    primaryMuscleKey = ex.primaryMuscleKey,
                    sets = workingCount,
                    minReps = ex.minReps.coerceIn(1, 50),
                    maxReps = ex.maxReps.coerceIn(ex.minReps.coerceAtLeast(1), 60),
                    restSeconds = ex.restSeconds.coerceIn(30, 300)
                )
            }
        )

        val payload = SessionSyncPayload(newWorkoutLogs = newLogs, report = report)

        val updatedWorkouts = newLogs + state.workouts
        _uiState.update {
            it.copy(
                activeSession = null,
                activeExerciseIndex = 0,
                selectedSetIndex = 0,
                latestMilestoneCelebration = null,
                workouts = updatedWorkouts,
                completedReport = report,
                destination = TrainDestination.SESSION_COMPLETE,
                todayCaloriesAiEstimated = false,
                todayAiCalorieError = null,
                muscleReadiness = ProgressionEngine.computeMuscleReadinessSnapshots(
                    workouts = updatedWorkouts,
                    activityLevelKey = draft.activityLevelKey
                )
            )
        }

        // Persist completed session + sets to Room
        roomRepository?.let { repo ->
            viewModelScope.launch {
                val entity = TrainSessionEntity(
                    sessionId = draft.sessionId,
                    programId = draft.programId,
                    title = draft.title,
                    splitType = draft.splitType,
                    goalKey = draft.goalKey,
                    activityLevelKey = draft.activityLevelKey,
                    isHiitMode = draft.isHiitMode,
                    startedAtEpochMs = draft.startedAtEpochMs,
                    completedAtEpochMs = now,
                    durationSeconds = elapsedSeconds,
                    status = TrainSessionEntity.STATUS_COMPLETED,
                    totalVolumeKg = totalVolumeKg,
                    totalWorkingSets = totalWorkingSets,
                    prCount = prCount,
                    estimatedCalories = baselineCalories,
                    draftJson = ""
                )
                val setEntities = draft.toSetEntities(now)
                repo.upsertSession(entity, setEntities)
            }
        }

        onSyncToApp?.invoke(payload)

        // AI-first calorie burn refinement via Firebase AI Logic (Gemini)
        requestAiCaloriesForCompletedReport(onUpdateSyncedCalories = onUpdateSyncedCalories)

        return payload
    }

    /**
     * Calls Gemini via Firebase AI Logic to refine the completed session's calorie burn.
     * Falls back transparently to the baseline MET / manual override if offline or timed out.
     */
    fun requestAiCaloriesForCompletedReport(
        onUpdateSyncedCalories: ((Int) -> Unit)? = null
    ) {
        val currentState = _uiState.value
        val report = currentState.completedReport ?: return
        _uiState.update {
            it.copy(
                completedReport = report.copy(
                    aiCalorieLoading = true,
                    aiCalorieError = null
                )
            )
        }
        viewModelScope.launch {
            try {
                val estimate = aiService.estimateWorkoutCalories(
                    sessionTitle = report.title,
                    splitType = report.splitType,
                    durationMinutes = report.durationMinutes,
                    bodyWeightKg = currentState.bodyWeightKg,
                    activityLevelKey = lastCompletedActivityKey,
                    isHiitMode = lastCompletedIsHiit,
                    exerciseSummary = lastCompletedExerciseSummary,
                    totalWorkingSets = report.totalWorkingSets,
                    totalVolumeKg = report.totalVolumeKg
                )
                val aiKcal = estimate.caloriesBurned
                _uiState.update { state ->
                    val latest = state.completedReport
                    if (latest != null && latest.sessionId == report.sessionId) {
                        state.copy(
                            completedReport = latest.copy(
                                estimatedCaloriesBurned = aiKcal,
                                isAiCalorieEstimate = true,
                                isManualCalorieOverride = false,
                                aiCalorieIntensity = estimate.intensityLabel,
                                aiCalorieBreakdown = estimate.breakdown,
                                aiCalorieLoading = false,
                                aiCalorieError = null
                            ),
                            todayCaloriesAiEstimated = true,
                            todayAiCalorieError = null
                        )
                    } else {
                        state.copy(todayCaloriesAiEstimated = true)
                    }
                }
                roomRepository?.updateSessionCalories(report.sessionId, aiKcal)
                onUpdateSyncedCalories?.invoke(aiKcal)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason = if (e is kotlinx.coroutines.TimeoutCancellationException) {
                    "AI timed out — using MET estimate. You can edit calories manually."
                } else {
                    "AI unavailable offline — using MET estimate. Tap Edit to enter manually."
                }
                _uiState.update { state ->
                    val latest = state.completedReport
                    if (latest != null && latest.sessionId == report.sessionId) {
                        state.copy(
                            completedReport = latest.copy(
                                aiCalorieLoading = false,
                                aiCalorieError = reason
                            ),
                            todayAiCalorieError = reason
                        )
                    } else {
                        state.copy(todayAiCalorieError = reason)
                    }
                }
            }
        }
    }

    /**
     * Manual calorie fallback / override when the athlete prefers to enter or adjust kcal manually.
     */
    fun overrideCompletedCaloriesManually(
        manualKcal: Int,
        onUpdateSyncedCalories: ((Int) -> Unit)? = null
    ) {
        val safeKcal = manualKcal.coerceIn(10, 5000)
        val report = _uiState.value.completedReport
        if (report != null) {
            _uiState.update { state ->
                state.copy(
                    completedReport = state.completedReport?.copy(
                        estimatedCaloriesBurned = safeKcal,
                        isAiCalorieEstimate = false,
                        isManualCalorieOverride = true,
                        aiCalorieLoading = false,
                        aiCalorieError = null
                    ),
                    todayCaloriesAiEstimated = false,
                    todayAiCalorieError = null
                )
            }
            roomRepository?.let { repo ->
                viewModelScope.launch { repo.updateSessionCalories(report.sessionId, safeKcal) }
            }
        }
        onUpdateSyncedCalories?.invoke(safeKcal)
    }

    /**
     * Triggers AI-first calorie burn estimation for today's already-logged workouts from TrainHomeScreen.
     */
    fun estimateTodayCaloriesWithAi(
        todayWorkouts: List<WorkoutLog>,
        onUpdateSyncedCalories: (Int) -> Unit,
        onMessage: (String) -> Unit = {}
    ) {
        if (todayWorkouts.isEmpty() || _uiState.value.isEstimatingTodayAiCalories) return
        val state = _uiState.value
        val totalSets = todayWorkouts.sumOf { it.sets.coerceAtLeast(1) }
        val totalVolumeKg = todayWorkouts.sumOf { it.weight.coerceAtLeast(0.0) * it.sets.coerceAtLeast(1) * it.reps.coerceAtLeast(1) }
        val durationMinutes = todayWorkouts.sumOf { it.durationMinutes.coerceAtLeast(0) }
            .let { if (it > 0) it else (totalSets * 3).coerceIn(15, 120) }
        val summaries = todayWorkouts.map { w ->
            val wt = if (w.weight > 0.0) " @ ${w.weight.roundToInt()}kg" else " bodyweight"
            "${w.exercise}: ${w.sets}x${w.reps}$wt"
        }
        val title = state.activeProgram?.name ?: "Today's Strength Session"
        val split = state.activeProgram?.splitKey ?: "${todayWorkouts.size} Movements"
        val activityKey = state.activeProgram?.activityLevelKey ?: "moderately_active"
        val isHiit = state.activeProgram?.isHiitMode == true

        _uiState.update { it.copy(isEstimatingTodayAiCalories = true, todayAiCalorieError = null) }
        viewModelScope.launch {
            try {
                val estimate = aiService.estimateWorkoutCalories(
                    sessionTitle = title,
                    splitType = split,
                    durationMinutes = durationMinutes,
                    bodyWeightKg = state.bodyWeightKg,
                    activityLevelKey = activityKey,
                    isHiitMode = isHiit,
                    exerciseSummary = summaries,
                    totalWorkingSets = totalSets,
                    totalVolumeKg = totalVolumeKg
                )
                onUpdateSyncedCalories(estimate.caloriesBurned)
                _uiState.update {
                    it.copy(
                        isEstimatingTodayAiCalories = false,
                        todayCaloriesAiEstimated = true,
                        todayAiCalorieError = null
                    )
                }
                onMessage("AI estimated ${estimate.caloriesBurned} kcal (${estimate.intensityLabel})")
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        isEstimatingTodayAiCalories = false,
                        todayAiCalorieError = "AI unavailable — tap calories in Share to edit manually."
                    )
                }
                onMessage("AI offline — using MET estimate or enter calories manually.")
            }
        }
    }

    fun dismissSessionComplete() {
        _uiState.update {
            it.copy(
                completedReport = null,
                destination = TrainDestination.HOME
            )
        }
    }

    // ═══════════════════════ INTERNAL HELPERS ═══════════════════════

    private fun mutateActiveSession(transform: (ActiveSessionDraft) -> ActiveSessionDraft) {
        var updatedDraft: ActiveSessionDraft? = null
        _uiState.update { state ->
            val current = state.activeSession ?: return@update state
            val next = transform(current)
            updatedDraft = next
            state.copy(activeSession = next)
        }
        updatedDraft?.let { persistActiveSessionToRoom(it) }
    }

    private fun persistActiveSessionToRoom(draft: ActiveSessionDraft) {
        val repo = roomRepository ?: return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val entity = TrainSessionEntity(
                sessionId = draft.sessionId,
                programId = draft.programId,
                title = draft.title,
                splitType = draft.splitType,
                goalKey = draft.goalKey,
                activityLevelKey = draft.activityLevelKey,
                isHiitMode = draft.isHiitMode,
                startedAtEpochMs = draft.startedAtEpochMs,
                completedAtEpochMs = 0L,
                durationSeconds = ((now - draft.startedAtEpochMs) / 1000L).toInt().coerceAtLeast(0),
                status = TrainSessionEntity.STATUS_IN_PROGRESS,
                totalVolumeKg = draft.exercises.sumOf { ex ->
                    ex.sets.filter { it.completed && !it.isWarmUp }.sumOf { it.weightKg * it.reps }
                },
                totalWorkingSets = draft.totalWorkingCompletedSets,
                prCount = draft.totalPrCount,
                estimatedCalories = 0,
                draftJson = json.encodeToString(draft)
            )
            repo.upsertSession(entity, draft.toSetEntities(now))
        }
    }

    /**
     * Resolves the exact (weightKg, reps) logged in the most recent completed session for [exerciseName].
     * Returns null when the user has never logged this exercise before so they can enter values manually.
     */
    private fun resolveLastSessionPerformance(
        exerciseName: String,
        history: List<WorkoutLog>
    ): Pair<Double, Int>? {
        val matches = history.filter { it.exercise.equals(exerciseName, ignoreCase = true) }
        if (matches.isEmpty()) return null
        // Preserve list order (newest prepended first) on same-date ties, while preferring newest date string
        val latest = matches.withIndex()
            .sortedWith(compareByDescending<IndexedValue<WorkoutLog>> { it.value.date }.thenBy { it.index })
            .first()
            .value
        return latest.weight.coerceAtLeast(0.0) to latest.reps.coerceAtLeast(0)
    }

    private fun buildSessionDraftFromBlueprint(
        blueprint: ProgramBlueprint,
        history: List<WorkoutLog>,
        @Suppress("UNUSED_PARAMETER") weightUnit: String
    ): ActiveSessionDraft {
        val now = System.currentTimeMillis()
        val exercises = blueprint.exercises.mapIndexed { idx, spec ->
            val lastPerf = resolveLastSessionPerformance(spec.displayName, history)
            val safeSets = ProgressionEngine.clampSetCountForRole(spec.setCount, spec.isPrimaryMuscle)
            val baseWeight = lastPerf?.first ?: 0.0
            val baseReps = lastPerf?.second ?: 0
            ActiveSessionExerciseDraft(
                slotId = "slot_${now}_$idx",
                baseExerciseId = spec.baseExerciseId,
                displayName = spec.displayName,
                primaryMuscleKey = spec.primaryMuscleKey,
                secondaryMuscleKeys = spec.secondaryMuscleKeys,
                isCompound = spec.isCompound,
                isPrimaryMuscle = spec.isPrimaryMuscle,
                metValue = spec.metValue,
                minReps = spec.minReps,
                maxReps = spec.maxReps,
                restSeconds = spec.restSeconds,
                sets = (1..safeSets).map { setNum ->
                    val isWarmUp = spec.includeSetOneWarmUp && setNum == 1
                    ActiveSetLogDraft(
                        setNumber = setNum,
                        weightKg = if (isWarmUp && baseWeight > 0.0) (baseWeight * 0.6).coerceAtLeast(2.5) else baseWeight,
                        reps = baseReps,
                        completed = false,
                        isWarmUp = isWarmUp
                    )
                }
            )
        }
        return ActiveSessionDraft(
            sessionId = "sess_$now",
            title = blueprint.name,
            splitType = WizardSplit.fromKey(blueprint.splitKey).label,
            startedAtEpochMs = now,
            restDurationSec = exercises.firstOrNull()?.restSeconds ?: 90,
            exercises = exercises,
            goalKey = blueprint.goalKey,
            activityLevelKey = blueprint.activityLevelKey,
            isHiitMode = blueprint.isHiitMode,
            hiitWorkSeconds = blueprint.hiitWorkSeconds,
            hiitRestSeconds = blueprint.hiitRestSeconds,
            programId = blueprint.id
        )
    }

    private fun buildSessionDraftFromExercises(
        title: String,
        splitType: String,
        exercises: List<CuratedExercise>,
        history: List<WorkoutLog>,
        @Suppress("UNUSED_PARAMETER") weightUnit: String,
        goalKey: String,
        activityLevelKey: String
    ): ActiveSessionDraft {
        val now = System.currentTimeMillis()
        val items = exercises.mapIndexed { idx, ex ->
            val lastPerf = resolveLastSessionPerformance(ex.name, history)
            val safeSets = ProgressionEngine.clampSetCount(ex.defaultSets)
            val baseWeight = lastPerf?.first ?: 0.0
            val baseReps = lastPerf?.second ?: 0
            ActiveSessionExerciseDraft(
                slotId = "slot_${now}_$idx",
                baseExerciseId = ex.id,
                displayName = ex.name,
                primaryMuscleKey = ex.primaryMuscle.name,
                secondaryMuscleKeys = ex.secondaryMuscles.map { it.name },
                isCompound = ex.isCompound,
                metValue = ex.metValue,
                minReps = ex.minReps,
                maxReps = ex.maxReps,
                restSeconds = ex.restSeconds,
                sets = (1..safeSets).map { setNum ->
                    ActiveSetLogDraft(
                        setNumber = setNum,
                        weightKg = baseWeight,
                        reps = baseReps,
                        completed = false,
                        isWarmUp = false
                    )
                }
            )
        }
        return ActiveSessionDraft(
            sessionId = "sess_$now",
            title = title,
            splitType = splitType,
            startedAtEpochMs = now,
            restDurationSec = items.firstOrNull()?.restSeconds ?: 90,
            exercises = items,
            goalKey = goalKey,
            activityLevelKey = activityLevelKey
        )
    }
}

private fun ActiveSessionDraft.toSetEntities(timestampMs: Long): List<TrainSetEntity> {
    return exercises.flatMap { ex ->
        ex.sets.map { s ->
            TrainSetEntity(
                sessionId = sessionId,
                exerciseSlotId = ex.slotId,
                baseExerciseId = ex.baseExerciseId,
                displayName = ex.displayName,
                primaryMuscleKey = ex.primaryMuscleKey,
                setNumber = s.setNumber,
                weightKg = s.weightKg,
                reps = s.reps,
                isWarmUp = s.isWarmUp,
                completed = s.completed,
                isPr = s.isPr,
                estimated1RmKg = s.estimated1RmKg,
                completedAtEpochMs = if (s.completed) timestampMs else 0L
            )
        }
    }
}

private fun ProgramBlueprint.toEntity(json: Json): TrainProgramEntity {
    return TrainProgramEntity(
        id = id,
        name = name,
        goalKey = goalKey,
        splitKey = splitKey,
        activityLevelKey = activityLevelKey,
        daysPerWeek = daysPerWeek,
        equipmentKey = equipmentKey,
        sessionMinutes = sessionMinutes,
        trainingAgeKey = trainingAgeKey,
        priorityFocusKey = priorityFocusKey,
        jointGuardrailsKey = jointGuardrailKey,
        warmupRestStyleKey = warmUpRestStyleKey,
        isActive = true,
        isHiitMode = isHiitMode,
        hiitWorkSeconds = hiitWorkSeconds,
        hiitRestSeconds = hiitRestSeconds,
        exercisesJson = json.encodeToString(exercises)
    )
}

private fun TrainProgramEntity.toBlueprintOrNull(json: Json): ProgramBlueprint? {
    val specs = runCatching {
        json.decodeFromString<List<BlueprintExerciseSpec>>(exercisesJson)
    }.getOrNull() ?: return null
    val activity = com.example.domain.WizardActivityLevel.fromKey(activityLevelKey)
    return ProgramBlueprint(
        id = id,
        name = name,
        goalKey = goalKey,
        splitKey = splitKey,
        activityLevelKey = activityLevelKey,
        daysPerWeek = daysPerWeek,
        equipmentKey = equipmentKey,
        sessionMinutes = sessionMinutes,
        trainingAgeKey = trainingAgeKey,
        priorityFocusKey = priorityFocusKey,
        jointGuardrailKey = jointGuardrailsKey,
        warmUpRestStyleKey = warmupRestStyleKey,
        isHiitMode = isHiitMode,
        hiitWorkSeconds = hiitWorkSeconds,
        hiitRestSeconds = hiitRestSeconds,
        recoveryDecayFactor = activity.recoveryDecayFactor,
        metMultiplier = activity.metMultiplier,
        exercises = specs
    )
}

private fun ProgramBlueprint.toCustomWorkoutSplit(): CustomWorkoutSplit {
    return CustomWorkoutSplit(
        id = id,
        name = name,
        focusLabel = WizardSplit.fromKey(splitKey).label,
        exercises = exercises.map { spec ->
            CustomSplitExercise(
                exerciseId = spec.baseExerciseId,
                name = spec.displayName,
                primaryMuscleKey = spec.primaryMuscleKey,
                sets = ProgressionEngine.clampSetCountForRole(spec.setCount, spec.isPrimaryMuscle),
                minReps = spec.minReps,
                maxReps = spec.maxReps,
                restSeconds = spec.restSeconds
            )
        }
    )
}

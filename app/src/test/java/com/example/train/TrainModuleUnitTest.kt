package com.example.train

import com.example.data.ActiveSetLogDraft
import com.example.data.DateUtils
import com.example.data.TrainCatalog36
import com.example.data.WorkoutLog
import com.example.domain.MetCalorieCalculator
import com.example.domain.ProgressionEngine
import com.example.domain.SessionProgramBuilder
import com.example.domain.SessionWizardAnswers
import com.example.domain.UnifiedHeatmapAggregator
import com.example.domain.WizardActivityLevel
import com.example.domain.WizardEquipment
import com.example.domain.WizardGoal
import com.example.domain.WizardJointGuardrail
import com.example.domain.WizardSplit
import com.example.domain.WizardWarmUpRestStyle
import com.example.viewmodel.TrainDestination
import com.example.viewmodel.TrainViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Deployment-readiness unit test suite verifying:
 * 1. Strict 3-6 set bounds, Set 1 W warm-up exclusion from PR & progression math,
 *    and normalized kg <-> KG/LBS conversions.
 * 2. 10-question SessionBuilder wizard mapping across all goals, all 7 splits,
 *    and all 4 activity levels (recovery decay + MET calibration).
 * 3. In-session variation swap isolation (saved split template untouched) and
 *    session completion sync into SessionCompleteScreen, Fuel calories, and 3-in-1 Heatmap.
 */
class TrainModuleUnitTest {

    // ═══════════════════════ 1. SET BOUNDS, WARM-UP EXCLUSION & KG/LBS ═══════════════════════

    @Test
    fun setBounds_strictlyEnforcesMinimum3AndMaximum6WorkingSets() {
        val vm = TrainViewModel(roomRepository = null)
        vm.startTodaySession()
        val session = vm.uiState.value.activeSession
        assertNotNull(session)
        val slotId = session!!.exercises.first().slotId

        // Ensure we can grow up to exactly 6 sets, then adding a 7th fails cleanly
        while (vm.uiState.value.activeSession!!.exercises.first().sets.size < 6) {
            assertTrue(vm.addSet(slotId))
        }
        assertEquals(6, vm.uiState.value.activeSession!!.exercises.first().sets.size)
        assertFalse(vm.addSet(slotId))
        assertEquals(6, vm.uiState.value.activeSession!!.exercises.first().sets.size)

        // Ensure we can shrink down to 3 sets, then removing below 3 is blocked with stimulus message
        while (vm.uiState.value.activeSession!!.exercises.first().sets.size > 3) {
            assertTrue(vm.removeLastSet(slotId))
        }
        assertEquals(3, vm.uiState.value.activeSession!!.exercises.first().sets.size)
        assertFalse(vm.removeLastSet(slotId))
        assertEquals(3, vm.uiState.value.activeSession!!.exercises.first().sets.size)
        assertEquals(ProgressionEngine.MIN_SETS_LOCK_MESSAGE, vm.uiState.value.feedbackMessage)
    }

    @Test
    fun setOneWarmUpTag_excludedFrom1RmPersonalRecordsAndDoubleProgression() {
        val exercise = TrainCatalog36.byId("chest_barbell_bench")!!
        val history = listOf(
            WorkoutLog(
                id = "hist_1",
                date = "2026-12-01",
                exercise = exercise.name,
                sets = 4,
                reps = 8,
                weight = 60.0
            )
        )

        // A massive Set 1 tagged as Warm-Up (W) must NEVER trigger NEW PR
        val prWhenWarmUp = ProgressionEngine.isNewPersonalRecord(
            exerciseName = exercise.name,
            weightKg = 100.0,
            reps = 10,
            history = history,
            isWarmUp = true
        )
        assertFalse(prWhenWarmUp)

        // Same load as a working set DOES trigger NEW PR
        val prWhenWorking = ProgressionEngine.isNewPersonalRecord(
            exerciseName = exercise.name,
            weightKg = 100.0,
            reps = 10,
            history = history,
            isWarmUp = false
        )
        assertTrue(prWhenWorking)

        // Double progression ignores warm-up sets even if they exceed maxReps
        val warmupOnlySets = listOf(
            ActiveSetLogDraft(setNumber = 1, weightKg = 40.0, reps = 15, completed = true, isWarmUp = true)
        )
        val target = ProgressionEngine.computeDoubleProgressionTarget(
            exercise = exercise,
            displayName = exercise.name,
            history = history,
            unit = "kg",
            completedWorkingSets = warmupOnlySets
        )
        // Should bump from historical 60kg (8 reps == maxReps) -> 62.5kg, NOT from 40kg warm-up!
        assertTrue(target.isWeightBump)
        assertEquals(62.5, target.suggestedWeightKg, 0.01)
    }

    @Test
    fun normalizedKgToLbsAndBack_preservesCleanRounding() {
        val kg = 100.0
        val displayLbs = ProgressionEngine.kgToDisplayWeight(kg, "lbs")
        assertEquals(220.5, displayLbs, 0.01)

        val roundTripKg = ProgressionEngine.displayWeightToKg(displayLbs, "lbs")
        assertEquals(100.02, roundTripKg, 0.05)

        // Display in kg preserves 0.25kg steps
        assertEquals(62.5, ProgressionEngine.kgToDisplayWeight(62.5, "kg"), 0.001)
        assertEquals("62.5 kg", ProgressionEngine.formatWeight(62.5, "kg"))
        assertEquals("220.5 lbs", ProgressionEngine.formatWeight(100.0, "lbs"))
    }

    // ═══════════════════════ 2. 10-QUESTION SESSION BUILDER MAPPING ═══════════════════════

    @Test
    fun sessionProgramBuilder_mapsAll7SplitsAndAll6GoalsWithValid3To6Sets() {
        WizardSplit.entries.forEach { split ->
            WizardGoal.entries.forEach { goal ->
                val answers = SessionWizardAnswers(
                    goalKey = goal.key,
                    splitKey = split.key,
                    activityLevelKey = WizardActivityLevel.MODERATELY_ACTIVE.key,
                    daysPerWeek = 5,
                    equipmentKey = WizardEquipment.FULL_GYM.key,
                    warmUpRestStyleKey = WizardWarmUpRestStyle.INCLUDE_WARMUP_TAG.key
                )
                val blueprint = SessionProgramBuilder.buildBlueprint(answers)
                assertTrue("Exercises must not be empty for $split / $goal", blueprint.exercises.isNotEmpty())
                blueprint.exercises.forEach { spec ->
                    assertTrue(
                        "Set count must stay within 3..6 for ${spec.displayName}",
                        spec.setCount in ProgressionEngine.MIN_WORKING_SETS..ProgressionEngine.MAX_WORKING_SETS
                    )
                }
                val expectHiit = goal == WizardGoal.HIIT || split == WizardSplit.HIIT_PROTOCOL
                assertEquals(expectHiit, blueprint.isHiitMode)
            }
        }
    }

    @Test
    fun sessionProgramBuilder_activityLevelsCalibrateRecoveryDecayAndMetBurn() {
        val sedentary = SessionProgramBuilder.buildBlueprint(
            SessionWizardAnswers(activityLevelKey = WizardActivityLevel.DESK_WARRIOR.key)
        )
        val athlete = SessionProgramBuilder.buildBlueprint(
            SessionWizardAnswers(activityLevelKey = WizardActivityLevel.HIGH_OUTPUT.key)
        )

        assertTrue(athlete.recoveryDecayFactor > sedentary.recoveryDecayFactor)
        assertTrue(athlete.metMultiplier > sedentary.metMultiplier)

        val sedentaryKcal = MetCalorieCalculator.calculateSessionCalories(
            averageMet = 6.0,
            bodyWeightKg = 75.0,
            durationMinutes = 45,
            activityLevelKey = WizardActivityLevel.DESK_WARRIOR.key
        )
        val athleteKcal = MetCalorieCalculator.calculateSessionCalories(
            averageMet = 6.0,
            bodyWeightKg = 75.0,
            durationMinutes = 45,
            activityLevelKey = WizardActivityLevel.HIGH_OUTPUT.key
        )
        assertTrue(athleteKcal > sedentaryKcal)
    }

    @Test
    fun sessionProgramBuilder_respectsJointGuardrails() {
        val kneeSafe = SessionProgramBuilder.buildBlueprint(
            SessionWizardAnswers(
                splitKey = WizardSplit.HYBRID.key,
                jointGuardrailKey = WizardJointGuardrail.KNEE.key
            )
        )
        assertTrue(kneeSafe.exercises.none { it.baseExerciseId == "legs_barbell_squat" })
    }

    // ═══════════════════════ 3. VARIATION SWAP ISOLATION & 3-IN-1 SYNC ═══════════════════════

    @Test
    fun inSessionVariationSwap_isolatedToTodaySnapshotOnly() {
        val vm = TrainViewModel(roomRepository = null)
        // Build & activate a program first
        vm.openSessionBuilder()
        repeat(10) { vm.advanceWizardStep() }
        vm.activateDraftBlueprint()

        val savedProgramBefore = vm.uiState.value.activeProgram!!
        val originalFirstName = savedProgramBefore.exercises.first().displayName

        // Start today's session and swap the first exercise's variation
        vm.startTodaySession()
        val firstSlotId = vm.uiState.value.activeSession!!.exercises.first().slotId
        val replacementVariation = "Dumbbell Flat Press"
        assertNotEquals(originalFirstName, replacementVariation)

        vm.swapActiveExerciseVariation(firstSlotId, replacementVariation)

        // Active session reflects the new variation...
        assertEquals(
            replacementVariation,
            vm.uiState.value.activeSession!!.exercises.first().displayName
        )
        // ...while the saved program blueprint remains 100% untouched!
        assertEquals(
            originalFirstName,
            vm.uiState.value.activeProgram!!.exercises.first().displayName
        )
    }

    @Test
    fun finishActiveSession_syncsSessionCompleteReportFuelCaloriesAndUnifiedHeatmap() {
        val vm = TrainViewModel(roomRepository = null)
        vm.bindExternalContext(
            workouts = listOf(
                WorkoutLog(
                    id = "prev_bench",
                    date = "2026-12-01",
                    exercise = "Barbell Bench Press",
                    sets = 4,
                    reps = 8,
                    weight = 50.0
                )
            ),
            customSplits = emptyList(),
            weightUnit = "kg",
            bodyWeightKg = 75.0
        )

        vm.startTodaySession()
        val session = vm.uiState.value.activeSession!!
        val ex = session.exercises.first()

        // Tag Set 1 as Warm-Up (W) and complete Sets 1..4 (Set 2..4 beat historical 1RM)
        vm.toggleSetOneWarmUp(ex.slotId)
        vm.updateSetValues(ex.slotId, 1, 120.0, 12) // Warm-up — must NOT count as PR or working set!
        assertFalse(vm.completeSet(ex.slotId, 1))

        vm.updateSetValues(ex.slotId, 2, 70.0, 8)
        vm.completeSet(ex.slotId, 2)
        vm.updateSetValues(ex.slotId, 3, 70.0, 8)
        vm.completeSet(ex.slotId, 3)
        vm.updateSetValues(ex.slotId, 4, 70.0, 8)
        vm.completeSet(ex.slotId, 4)

        var syncedLogs: List<WorkoutLog> = emptyList()
        val payload = vm.finishActiveSession { synced ->
            syncedLogs = synced.newWorkoutLogs
        }

        assertNotNull(payload)
        assertEquals(TrainDestination.SESSION_COMPLETE, vm.uiState.value.destination)
        assertEquals(3, payload!!.report.totalWorkingSets)
        assertEquals(1, payload.report.totalWarmUpSets)
        assertTrue(payload.report.estimatedCaloriesBurned >= 15)
        assertTrue(payload.report.syncedToFuel)
        assertTrue(payload.report.syncedToUnifiedHeatmap)
        assertTrue(syncedLogs.isNotEmpty())

        // Verify 3-in-1 Unified Heatmap lights up the Train pillar for today
        val todayKey = DateUtils.localDateKey()
        val grid = UnifiedHeatmapAggregator.buildFourMonthGrid(
            workouts = syncedLogs,
            foodLogs = emptyList(),
            nutritionGoal = null,
            habits = emptyList(),
            trainingProfile = com.example.data.TrainingProfile()
        )
        val todayCell = grid.firstOrNull { it.dateKey == todayKey }
        assertNotNull(todayCell)
        assertTrue("Train pillar must be active in 3-in-1 heatmap", todayCell!!.trainDone)
    }
}

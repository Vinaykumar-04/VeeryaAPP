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
        // Build & activate a program first (11 wizard steps)
        vm.openSessionBuilder()
        repeat(11) { vm.advanceWizardStep() }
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

    // ═══════════════════════ 4. MANUAL ENTRY, CARRY-FORWARD & CROSS-SESSION MEMORY ═══════════════════════

    @Test
    fun manualEntry_set1ValuesCarryForwardToSet2WhileAllowingOverride() {
        val vm = TrainViewModel(roomRepository = null)
        val bench = TrainCatalog36.byId("chest_barbell_bench")!!
        vm.startSingleExerciseQuickSession(bench)

        val initialEx = vm.uiState.value.activeSession!!.exercises.first()
        // Brand-new exercise with zero history starts at 0.0 kg / 0 reps for manual user input
        assertEquals(0.0, initialEx.sets[0].weightKg, 0.001)
        assertEquals(0, initialEx.sets[0].reps)
        assertEquals(0.0, initialEx.sets[1].weightKg, 0.001)
        assertEquals(0, initialEx.sets[1].reps)

        // Entering values in Set 1 carries forward automatically to uncompleted Set 2 and Set 3
        vm.updateSetValues(initialEx.slotId, 1, 60.0, 12)
        val afterSet1Edit = vm.uiState.value.activeSession!!.exercises.first()
        assertEquals(60.0, afterSet1Edit.sets[0].weightKg, 0.001)
        assertEquals(12, afterSet1Edit.sets[0].reps)
        assertEquals(60.0, afterSet1Edit.sets[1].weightKg, 0.001)
        assertEquals(12, afterSet1Edit.sets[1].reps)
        assertEquals(60.0, afterSet1Edit.sets[2].weightKg, 0.001)
        assertEquals(12, afterSet1Edit.sets[2].reps)

        // Complete Set 1, then override Set 2 to 65 kg × 10 reps: Set 1 stays 60×12, Set 2 & Set 3 become 65×10
        vm.completeSet(initialEx.slotId, 1)
        vm.updateSetValues(initialEx.slotId, 2, 65.0, 10)
        val afterSet2Override = vm.uiState.value.activeSession!!.exercises.first()
        assertTrue(afterSet2Override.sets[0].completed)
        assertEquals(60.0, afterSet2Override.sets[0].weightKg, 0.001)
        assertEquals(12, afterSet2Override.sets[0].reps)
        assertEquals(65.0, afterSet2Override.sets[1].weightKg, 0.001)
        assertEquals(10, afterSet2Override.sets[1].reps)
        assertEquals(65.0, afterSet2Override.sets[2].weightKg, 0.001)
        assertEquals(10, afterSet2Override.sets[2].reps)
    }

    @Test
    fun crossSessionMemory_repeatsLastSessionWeightRepsAndCarriesIncreaseForward() {
        val vm = TrainViewModel(roomRepository = null)
        val bench = TrainCatalog36.byId("chest_barbell_bench")!!

        // Prior session logged 60 kg × 12 reps
        val priorHistory = listOf(
            WorkoutLog(
                id = "sess_prior",
                date = "2026-12-10",
                exercise = bench.name,
                sets = 3,
                reps = 12,
                weight = 60.0
            )
        )
        vm.bindExternalContext(
            workouts = priorHistory,
            customSplits = emptyList(),
            weightUnit = "kg",
            bodyWeightKg = 75.0
        )

        // Today's session must pre-fill exact 60 kg × 12 reps (no unsolicited weight bump)
        vm.startSingleExerciseQuickSession(bench)
        val todayEx = vm.uiState.value.activeSession!!.exercises.first()
        assertEquals(60.0, todayEx.sets[0].weightKg, 0.001)
        assertEquals(12, todayEx.sets[0].reps)
        assertEquals(60.0, todayEx.sets[1].weightKg, 0.001)
        assertEquals(12, todayEx.sets[1].reps)

        // User increases weight & reps today to 65 kg × 14 reps and finishes the session
        vm.updateSetValues(todayEx.slotId, 1, 65.0, 14)
        vm.completeSet(todayEx.slotId, 1)
        vm.completeSet(todayEx.slotId, 2)
        vm.completeSet(todayEx.slotId, 3)
        vm.finishActiveSession()
        vm.dismissSessionComplete()

        // Starting the NEXT session automatically carries forward 65 kg × 14 reps!
        vm.startSingleExerciseQuickSession(bench)
        val nextSessionEx = vm.uiState.value.activeSession!!.exercises.first()
        assertEquals(65.0, nextSessionEx.sets[0].weightKg, 0.001)
        assertEquals(14, nextSessionEx.sets[0].reps)
        assertEquals(65.0, nextSessionEx.sets[1].weightKg, 0.001)
        assertEquals(14, nextSessionEx.sets[1].reps)
    }

    // ═══════════════════════ 5. VARIATIONS PER SESSION & PRIMARY/SECONDARY SETS ═══════════════════════

    @Test
    fun sessionProgramBuilder_allocatesRequestedVariationsAndPrimarySecondarySets() {
        // PPL with 6 variations (4 Main @ 4 sets, 2 Lighter @ 3 sets)
        val ppl6 = SessionProgramBuilder.buildBlueprint(
            SessionWizardAnswers(
                splitKey = WizardSplit.PPL.key,
                variationsPerSession = 6,
                primaryVariationCount = 4,
                secondaryVariationCount = 2,
                primarySetCount = 4,
                secondarySetCount = 3
            )
        )
        assertEquals(6, ppl6.exercises.size)
        assertEquals(6, ppl6.exercises.map { it.baseExerciseId }.distinct().size)
        val pplPrimary = ppl6.exercises.filter { it.isPrimaryMuscle }
        val pplSecondary = ppl6.exercises.filter { !it.isPrimaryMuscle }
        assertEquals(4, pplPrimary.size)
        assertEquals(2, pplSecondary.size)
        assertTrue(pplPrimary.all { it.setCount == 4 })
        assertTrue(pplSecondary.all { it.setCount == 3 })

        // Upper / Lower with 7 variations (4 Main @ 4 sets, 3 Lighter @ 2 sets)
        val upperLower7 = SessionProgramBuilder.buildBlueprint(
            SessionWizardAnswers(
                splitKey = WizardSplit.UPPER_LOWER.key,
                variationsPerSession = 7,
                primaryVariationCount = 4,
                secondaryVariationCount = 3,
                primarySetCount = 4,
                secondarySetCount = 2,
                variationAllocationMode = "custom"
            )
        )
        assertEquals(7, upperLower7.exercises.size)
        assertEquals(7, upperLower7.exercises.map { it.baseExerciseId }.distinct().size)
        val ulPrimary = upperLower7.exercises.filter { it.isPrimaryMuscle }
        val ulSecondary = upperLower7.exercises.filter { !it.isPrimaryMuscle }
        assertEquals(4, ulPrimary.size)
        assertEquals(3, ulSecondary.size)
        assertTrue(ulPrimary.all { it.setCount == 4 })
        assertTrue(ulSecondary.all { it.setCount == 2 })

        // Starting a session from upperLower7 preserves exact 4-set primary and 2-set secondary sets
        val vm = TrainViewModel(roomRepository = null)
        vm.updateWizardAnswers {
            it.copy(
                splitKey = WizardSplit.UPPER_LOWER.key,
                variationsPerSession = 7,
                primaryVariationCount = 4,
                secondaryVariationCount = 3,
                primarySetCount = 4,
                secondarySetCount = 2,
                variationAllocationMode = "custom"
            )
        }
        vm.openSessionBuilder()
        repeat(11) { vm.advanceWizardStep() }
        vm.activateDraftBlueprint()
        vm.startTodaySession()

        val activeExercises = vm.uiState.value.activeSession!!.exercises
        assertEquals(7, activeExercises.size)
        assertEquals(4, activeExercises.first { it.isPrimaryMuscle }.sets.size)
        assertEquals(2, activeExercises.first { !it.isPrimaryMuscle }.sets.size)
    }

    @Test
    fun milestoneAndPrCelebration_excludesWarmupsAndDetectsNotableWeightsAndSessionSummary() {
        assertEquals(1, com.example.data.train.TrainDatabase.SCHEMA_VERSION)

        val exercise = TrainCatalog36.byId("chest_barbell_bench")!!
        val history = listOf(
            WorkoutLog(
                id = "h1",
                date = "2026-12-01",
                exercise = exercise.name,
                sets = 4,
                reps = 8,
                weight = 80.0
            )
        )

        // Warm-up set at 100kg must NEVER trigger a milestone or PR
        val warmupHit = ProgressionEngine.detectSetMilestoneCelebration(
            exerciseName = exercise.name,
            weightKg = 100.0,
            reps = 5,
            history = history,
            isWarmUp = true
        )
        assertEquals(null, warmupHit)

        // All 5 notable weight milestones detected accurately for non-warmup sets
        listOf(60.0, 80.0, 100.0, 120.0, 140.0).forEach { w ->
            assertEquals(w.toInt(), ProgressionEngine.detectWeightMilestoneKg(w, isWarmUp = false))
        }
        // lbs round-trip for 100kg (220.5 lbs -> 100.02kg) also matches 100kg milestone
        val lbsRoundTripKg = ProgressionEngine.displayWeightToKg(220.5, "lbs")
        assertEquals(100, ProgressionEngine.detectWeightMilestoneKg(lbsRoundTripKg, isWarmUp = false))

        // Non-warmup working set at 100kg x 8 triggers both milestone (100) and all-time PR
        val workingHit = ProgressionEngine.detectSetMilestoneCelebration(
            exerciseName = exercise.name,
            weightKg = 100.0,
            reps = 8,
            history = history,
            isWarmUp = false
        )
        assertNotNull(workingHit)
        assertEquals(100, workingHit!!.milestoneKg)
        assertTrue(workingHit.isPr)
        assertTrue(workingHit.isAllTimePr)
        assertTrue(workingHit.badgeLabel.contains("100 KG"))
        assertTrue(workingHit.badgeLabel.contains("ALL-TIME PR"))

        // ViewModel integration: completeSet surfaces celebration; finishActiveSession populates report summary
        val vm = TrainViewModel(roomRepository = null)
        vm.bindExternalContext(
            workouts = history,
            customSplits = emptyList(),
            weightUnit = "kg",
            bodyWeightKg = 75.0
        )
        vm.startTodaySession()
        val activeEx = vm.uiState.value.activeSession!!.exercises.first()
        val workingSetNum = activeEx.sets.first { !it.isWarmUp }.setNumber
        vm.updateSetValues(activeEx.slotId, workingSetNum, 100.0, 8)
        vm.completeSet(activeEx.slotId, workingSetNum)

        val liveCelebration = vm.uiState.value.latestMilestoneCelebration
        assertNotNull(liveCelebration)
        assertEquals(100, liveCelebration!!.milestoneKg)

        val payload = vm.finishActiveSession()
        assertNotNull(payload)
        assertTrue(payload!!.report.milestoneWeightsKg.contains(100))
        assertTrue(payload.report.congratulatoryLine.isNotBlank())
        assertTrue(payload.report.congratulatoryLine.contains("100 kg"))
    }
}



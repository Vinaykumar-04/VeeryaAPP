package com.example.domain

import com.example.data.CuratedExercise
import com.example.data.TrainCatalog36
import kotlinx.serialization.Serializable

enum class WizardGoal(val key: String, val label: String, val subtitle: String, val restCompoundSec: Int, val restIsoSec: Int) {
    STRENGTH("strength", "Strength Training", "Heavy compound force & neural power", 180, 120),
    MASS_BUILDING("mass_building", "Mass Building", "Progressive hypertrophy volume", 90, 60),
    CALISTHENICS("calisthenics", "Calisthenics Hypertrophy", "Relative strength & bodyweight mastery", 90, 60),
    POWERBUILDING("powerbuilding", "Hypo + Strength (Powerbuilding)", "Heavy top sets + volume back-offs", 150, 90),
    RECOMP("recomp", "Fat Loss + Muscle (Recomp)", "Metabolic density while protecting lean mass", 60, 45),
    HIIT("hiit", "HIIT Conditioning", "High-output work/rest rounds & fat oxidation", 30, 20);

    companion object {
        fun fromKey(key: String): WizardGoal = entries.firstOrNull { it.key == key } ?: MASS_BUILDING
    }
}

enum class WizardSplit(val key: String, val label: String, val subtitle: String) {
    PPL("ppl", "PPL", "Push · Pull · Legs classic balance"),
    UPPER_LOWER("upper_lower", "Upper / Lower", "Dedicated Upper Body & Lower Body days"),
    BRO_SPLIT("bro_split", "Bro Split", "Dedicated Chest, Back, Shoulders, Arms, Legs"),
    HYBRID("hybrid", "Hybrid", "Strength compounds + athletic conditioning"),
    UPPER_LOWER_PPL("upper_lower_ppl", "Upper / Lower / PPL", "5-day high-frequency hypertrophy"),
    FAT_LOSS_CIRCUIT("fat_loss_circuit", "Fat Loss Circuit", "Supersets & high-density metabolic burn"),
    HIIT_PROTOCOL("hiit_protocol", "HIIT Protocol", "Auto-advancing Work/Rest interval rounds"),
    CUSTOM("custom", "100% Custom Split", "Craft every movement, set & rest timer");

    companion object {
        fun fromKey(key: String): WizardSplit = entries.firstOrNull { it.key == key } ?: PPL
    }
}

enum class WizardActivityLevel(
    val key: String,
    val label: String,
    val subtitle: String,
    val recoveryDecayFactor: Float,
    val metMultiplier: Double
) {
    DESK_WARRIOR("desk_warrior", "Desk Warrior (Sedentary)", "Under 5k steps · Calibrates extra warm-up & recovery", 0.92f, 1.00),
    LIGHTLY_ACTIVE("lightly_active", "Lightly Active (5k–7k steps)", "Balanced daily movement & standard rest", 1.00f, 1.04),
    MODERATELY_ACTIVE("moderately_active", "Moderately Active (8k–10k steps)", "Solid aerobic base · Faster between-session recovery", 1.06f, 1.08),
    HIGH_OUTPUT("high_output", "High-Output / Athlete (12k+ steps)", "Elevated work capacity & higher MET burn calibration", 1.12f, 1.14);

    companion object {
        fun fromKey(key: String): WizardActivityLevel = entries.firstOrNull { it.key == key } ?: MODERATELY_ACTIVE
    }
}

enum class WizardEquipment(val key: String, val label: String, val subtitle: String) {
    FULL_GYM("full_gym", "Full Commercial Gym", "Barbells, cables, machines & dumbbells"),
    DUMBBELLS_BENCH("dumbbells_bench", "Dumbbells & Bench", "Home or hotel dumbbell arsenal"),
    PULL_UP_CALISTHENICS("calisthenics_bar", "Pull-Up Bar & Calisthenics", "Bar, dip station & bodyweight progressions"),
    BODYWEIGHT_ONLY("bodyweight_only", "Bodyweight Only", "Zero equipment required anywhere");

    companion object {
        fun fromKey(key: String): WizardEquipment = entries.firstOrNull { it.key == key } ?: FULL_GYM
    }
}

enum class WizardTimeBudget(val key: String, val label: String, val minutes: Int, val movementCount: Int) {
    EXPRESS_30("30_express", "30 Mins Express", 30, 4),
    FOCUSED_45("45_focused", "45 Mins Focused", 45, 6),
    COMPLETE_60("60_complete", "60 Mins Complete", 60, 6),
    UNRUSHED_75("75_unrushed", "75+ Mins Unrushed", 75, 7);

    companion object {
        fun fromKey(key: String): WizardTimeBudget = entries.firstOrNull { it.key == key } ?: FOCUSED_45
    }
}

enum class WizardTrainingAge(val key: String, val label: String, val subtitle: String, val baseSets: Int) {
    BEGINNER("beginner", "Beginner (<6m)", "Clean mechanics & linear progression", 3),
    INTERMEDIATE("intermediate", "Intermediate (6m–2y)", "Double progression & structured volume", 4),
    ADVANCED("advanced", "Advanced (2y+)", "High-stimulus working sets & specialization", 5);

    companion object {
        fun fromKey(key: String): WizardTrainingAge = entries.firstOrNull { it.key == key } ?: INTERMEDIATE
    }
}

enum class WizardPriorityFocus(val key: String, val label: String) {
    BALANCED("balanced", "Balanced Physique"),
    UPPER_CHEST_SHOULDERS("upper_chest_shoulders", "Upper Chest & Shoulders"),
    WIDE_V_TAPER_BACK("wide_v_taper_back", "Wide V-Taper Back"),
    ARMS_FOREARMS("arms_forearms", "Arms & Forearms"),
    LEGS_GLUTES("legs_glutes", "Legs & Glutes"),
    CORE_CONDITIONING("core_conditioning", "Core & Conditioning");

    companion object {
        fun fromKey(key: String): WizardPriorityFocus = entries.firstOrNull { it.key == key } ?: BALANCED
    }
}

enum class WizardJointGuardrail(val key: String, val label: String) {
    NONE("none", "None"),
    LOWER_BACK("lower_back", "Lower Back Sensitive"),
    SHOULDER("shoulder", "Shoulder Sensitive"),
    KNEE("knee", "Knee Sensitive");

    companion object {
        fun fromKey(key: String): WizardJointGuardrail = entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class WizardWarmUpRestStyle(val key: String, val label: String, val subtitle: String) {
    INCLUDE_WARMUP_TAG("include_warmup", "Include Set 1 Warm-Up Tag (W)", "Auto-tag Set 1 as warm-up (excluded from PR math)"),
    STRAIGHT_WORKING("straight_working", "Straight Into Working Sets", "Every logged set counts toward PRs & progression"),
    AUTO_SCALED_REST("auto_scaled_rest", "Auto-Scaled Rest Timers", "Rest timer adapts automatically by goal & compound load"),
    MANUAL_REST("manual_rest", "Manual Rest Control", "Stay in full manual control of your rest clock");

    companion object {
        fun fromKey(key: String): WizardWarmUpRestStyle = entries.firstOrNull { it.key == key } ?: INCLUDE_WARMUP_TAG
    }
}

@Serializable
data class SessionWizardAnswers(
    val goalKey: String = WizardGoal.MASS_BUILDING.key,
    val splitKey: String = WizardSplit.PPL.key,
    val activityLevelKey: String = WizardActivityLevel.MODERATELY_ACTIVE.key,
    val daysPerWeek: Int = 4,
    val equipmentKey: String = WizardEquipment.FULL_GYM.key,
    val variationsPerSession: Int = 6,
    val primaryVariationCount: Int = 4,
    val secondaryVariationCount: Int = 2,
    val primarySetCount: Int = 4,
    val secondarySetCount: Int = 3,
    val variationAllocationMode: String = "smart",
    val timeBudgetKey: String = WizardTimeBudget.FOCUSED_45.key,
    val trainingAgeKey: String = WizardTrainingAge.INTERMEDIATE.key,
    val priorityFocusKey: String = WizardPriorityFocus.BALANCED.key,
    val jointGuardrailKey: String = WizardJointGuardrail.NONE.key,
    val warmUpRestStyleKey: String = WizardWarmUpRestStyle.INCLUDE_WARMUP_TAG.key
)

@Serializable
data class BlueprintExerciseSpec(
    val slotId: String,
    val baseExerciseId: String,
    val displayName: String,
    val primaryMuscleKey: String,
    val secondaryMuscleKeys: List<String> = emptyList(),
    val isCompound: Boolean = true,
    val isPrimaryMuscle: Boolean = true,
    val metValue: Double = 5.5,
    val setCount: Int = 4,
    val minReps: Int = 8,
    val maxReps: Int = 12,
    val restSeconds: Int = 90,
    val includeSetOneWarmUp: Boolean = false
)

@Serializable
data class ProgramBlueprint(
    val id: String,
    val name: String,
    val goalKey: String,
    val splitKey: String,
    val activityLevelKey: String,
    val daysPerWeek: Int,
    val equipmentKey: String,
    val sessionMinutes: Int,
    val trainingAgeKey: String,
    val priorityFocusKey: String,
    val jointGuardrailKey: String,
    val warmUpRestStyleKey: String,
    val isHiitMode: Boolean,
    val hiitWorkSeconds: Int,
    val hiitRestSeconds: Int,
    val recoveryDecayFactor: Float,
    val metMultiplier: Double,
    val exercises: List<BlueprintExerciseSpec>
)

/**
 * Pure domain builder transforming the 11-question Session Builder wizard answers
 * into a customizable, equipment-aware, joint-safe training blueprint with split-aware
 * Primary vs. Secondary variation counts (4-8 movements) and Primary (3-6) / Secondary (2-6) sets.
 */
object SessionProgramBuilder {

    const val MIN_VARIATIONS = 4
    const val MAX_VARIATIONS = 8

    /**
     * Returns recommended (primaryCount, secondaryCount) for a given total movement count.
     * Example: 6 -> (4 Main, 2 Lighter), 7 -> (4 Main, 3 Lighter), 8 -> (5 Main, 3 Lighter).
     */
    fun recommendedVariationSplit(totalVariations: Int): Pair<Int, Int> {
        val total = totalVariations.coerceIn(MIN_VARIATIONS, MAX_VARIATIONS)
        val primary = when (total) {
            4 -> 3
            5 -> 3
            6 -> 4
            7 -> 4
            else -> 5
        }
        return primary to (total - primary)
    }

    /**
     * Returns smart default (primarySets, secondarySets) per split.
     * Primary muscles default to 4 working sets; lighter/secondary muscles default to 3 working sets.
     */
    fun recommendedSetSplit(split: WizardSplit): Pair<Int, Int> = when (split) {
        WizardSplit.PPL,
        WizardSplit.UPPER_LOWER,
        WizardSplit.UPPER_LOWER_PPL,
        WizardSplit.BRO_SPLIT,
        WizardSplit.HYBRID,
        WizardSplit.CUSTOM -> 4 to 3
        WizardSplit.FAT_LOSS_CIRCUIT,
        WizardSplit.HIIT_PROTOCOL -> 4 to 3
    }

    fun splitRoleLabels(split: WizardSplit): Pair<String, String> = when (split) {
        WizardSplit.PPL -> "Main Muscle (Chest / Back / Legs)" to "Lighter Muscle (Delts / Arms)"
        WizardSplit.UPPER_LOWER -> "Main Compounds (Upper / Lower)" to "Lighter Accessories (Arms / Calves)"
        WizardSplit.UPPER_LOWER_PPL -> "Main Muscle Compounds" to "Lighter Isolation & Arms"
        WizardSplit.BRO_SPLIT -> "Primary Muscle Focus" to "Secondary Finisher"
        WizardSplit.HYBRID -> "Strength Compounds" to "Athletic / Conditioning"
        WizardSplit.FAT_LOSS_CIRCUIT -> "Metabolic Compounds" to "Core & Finishers"
        WizardSplit.HIIT_PROTOCOL -> "High-Output Intervals" to "Core & Mobility Burners"
        WizardSplit.CUSTOM -> "Primary Movements" to "Secondary Movements"
    }

    fun buildBlueprint(
        answers: SessionWizardAnswers,
        programId: String = "prog_${System.currentTimeMillis()}"
    ): ProgramBlueprint {
        val goal = WizardGoal.fromKey(answers.goalKey)
        val split = WizardSplit.fromKey(answers.splitKey)
        val activity = WizardActivityLevel.fromKey(answers.activityLevelKey)
        val equipment = WizardEquipment.fromKey(answers.equipmentKey)
        val budget = WizardTimeBudget.fromKey(answers.timeBudgetKey)
        val age = WizardTrainingAge.fromKey(answers.trainingAgeKey)
        val priority = WizardPriorityFocus.fromKey(answers.priorityFocusKey)
        val guardrail = WizardJointGuardrail.fromKey(answers.jointGuardrailKey)
        val warmupStyle = WizardWarmUpRestStyle.fromKey(answers.warmUpRestStyleKey)

        val isHiit = goal == WizardGoal.HIIT || split == WizardSplit.HIIT_PROTOCOL
        val hiitWork = when (age) {
            WizardTrainingAge.BEGINNER -> 30
            WizardTrainingAge.INTERMEDIATE -> 40
            WizardTrainingAge.ADVANCED -> 45
        }
        val hiitRest = when (activity) {
            WizardActivityLevel.HIGH_OUTPUT -> 15
            WizardActivityLevel.MODERATELY_ACTIVE -> 20
            else -> 25
        }

        val repRange: Pair<Int, Int> = when (goal) {
            WizardGoal.STRENGTH -> 4 to 6
            WizardGoal.POWERBUILDING -> 5 to 10
            WizardGoal.MASS_BUILDING -> 8 to 12
            WizardGoal.CALISTHENICS -> 8 to 15
            WizardGoal.RECOMP -> 10 to 15
            WizardGoal.HIIT -> 12 to 20
        }

        val totalVariations = answers.variationsPerSession.coerceIn(MIN_VARIATIONS, MAX_VARIATIONS)
        val (primaryCount, secondaryCount) = if (answers.variationAllocationMode == "custom") {
            val safePrimary = answers.primaryVariationCount.coerceIn(1, totalVariations - 1)
            safePrimary to (totalVariations - safePrimary)
        } else {
            val sumMatches = (answers.primaryVariationCount + answers.secondaryVariationCount) == totalVariations &&
                answers.primaryVariationCount >= 1 && answers.secondaryVariationCount >= 1
            if (sumMatches) {
                answers.primaryVariationCount to answers.secondaryVariationCount
            } else {
                recommendedVariationSplit(totalVariations)
            }
        }

        val primarySets = ProgressionEngine.clampSetCountForRole(answers.primarySetCount, isPrimaryMuscle = true)
        val secondarySets = ProgressionEngine.clampSetCountForRole(answers.secondarySetCount, isPrimaryMuscle = false)

        val allocatedMovements = selectAllocatedExercises(
            goal = goal,
            split = split,
            equipment = equipment,
            priority = priority,
            guardrail = guardrail,
            primaryCount = primaryCount,
            secondaryCount = secondaryCount
        )

        val includeWarmup = warmupStyle == WizardWarmUpRestStyle.INCLUDE_WARMUP_TAG
        val restScale = when (activity) {
            WizardActivityLevel.HIGH_OUTPUT -> 0.85f
            WizardActivityLevel.MODERATELY_ACTIVE -> 0.95f
            WizardActivityLevel.LIGHTLY_ACTIVE -> 1.0f
            WizardActivityLevel.DESK_WARRIOR -> 1.08f
        }

        val specs = allocatedMovements.mapIndexed { idx, (ex, isPrimary) ->
            val rawRest = if (isHiit) {
                hiitRest
            } else if (isPrimary || ex.isCompound) {
                goal.restCompoundSec
            } else {
                goal.restIsoSec
            }
            val scaledRest = if (isHiit) {
                hiitRest
            } else {
                ((rawRest * restScale).toInt() / 5 * 5).coerceIn(30, 210)
            }
            val targetSets = if (isPrimary) primarySets else secondarySets
            BlueprintExerciseSpec(
                slotId = "bp_slot_${idx}_${ex.id}",
                baseExerciseId = ex.id,
                displayName = ex.name,
                primaryMuscleKey = ex.primaryMuscle.name,
                secondaryMuscleKeys = ex.secondaryMuscles.map { it.name },
                isCompound = ex.isCompound,
                isPrimaryMuscle = isPrimary,
                metValue = ex.metValue,
                setCount = targetSets,
                minReps = if (isHiit) repRange.first else if (isPrimary) repRange.first else (repRange.first + 2).coerceAtMost(15),
                maxReps = if (isHiit) repRange.second else if (isPrimary) repRange.second else (repRange.second + 3).coerceAtMost(20),
                restSeconds = scaledRest,
                includeSetOneWarmUp = includeWarmup && isPrimary && idx < 2 && !isHiit
            )
        }

        val programTitle = when (split) {
            WizardSplit.PPL -> "${goal.label.substringBefore(" ")} PPL · ${answers.daysPerWeek}d"
            WizardSplit.UPPER_LOWER -> "Upper / Lower · ${answers.daysPerWeek}d"
            WizardSplit.BRO_SPLIT -> "Classic Bro Split · ${answers.daysPerWeek}d"
            WizardSplit.HYBRID -> "Hybrid Power & Conditioning"
            WizardSplit.UPPER_LOWER_PPL -> "Upper / Lower / PPL · ${answers.daysPerWeek}d"
            WizardSplit.FAT_LOSS_CIRCUIT -> "Recomp Metabolic Circuit"
            WizardSplit.HIIT_PROTOCOL -> "HIIT Protocol (${hiitWork}s/${hiitRest}s)"
            WizardSplit.CUSTOM -> "Custom ${priority.label.substringBefore(" ")} Split"
        }

        return ProgramBlueprint(
            id = programId,
            name = programTitle,
            goalKey = goal.key,
            splitKey = split.key,
            activityLevelKey = activity.key,
            daysPerWeek = answers.daysPerWeek.coerceIn(3, 6),
            equipmentKey = equipment.key,
            sessionMinutes = budget.minutes,
            trainingAgeKey = age.key,
            priorityFocusKey = priority.key,
            jointGuardrailKey = guardrail.key,
            warmUpRestStyleKey = warmupStyle.key,
            isHiitMode = isHiit,
            hiitWorkSeconds = hiitWork,
            hiitRestSeconds = hiitRest,
            recoveryDecayFactor = activity.recoveryDecayFactor,
            metMultiplier = activity.metMultiplier,
            exercises = specs
        )
    }

    private fun selectAllocatedExercises(
        goal: WizardGoal,
        split: WizardSplit,
        equipment: WizardEquipment,
        priority: WizardPriorityFocus,
        guardrail: WizardJointGuardrail,
        primaryCount: Int,
        secondaryCount: Int
    ): List<Pair<CuratedExercise, Boolean>> {
        val (rawPrimaryIds, rawSecondaryIds) = when {
            goal == WizardGoal.HIIT || split == WizardSplit.HIIT_PROTOCOL -> {
                listOf(
                    "hiit_burpee", "hiit_kettlebell_swing", "chest_weighted_pushup",
                    "legs_bulgarian_split_squat", "back_weighted_pullup", "legs_barbell_squat"
                ) to listOf(
                    "core_hanging_leg_raise", "core_weighted_plank", "core_ab_wheel",
                    "core_cable_woodchop", "sh_lateral_raise"
                )
            }
            split == WizardSplit.FAT_LOSS_CIRCUIT || goal == WizardGoal.RECOMP -> {
                listOf(
                    "hiit_kettlebell_swing", "chest_incline_db_press", "back_weighted_pullup",
                    "legs_bulgarian_split_squat", "hiit_burpee", "legs_romanian_deadlift"
                ) to listOf(
                    "core_ab_wheel", "sh_lateral_raise", "arms_tricep_pushdown",
                    "core_hanging_leg_raise", "core_weighted_plank"
                )
            }
            goal == WizardGoal.CALISTHENICS -> {
                listOf(
                    "back_weighted_pullup", "chest_weighted_dips", "chest_weighted_pushup",
                    "legs_bulgarian_split_squat", "back_lat_pulldown", "legs_hip_thrust"
                ) to listOf(
                    "core_hanging_leg_raise", "core_weighted_plank", "core_ab_wheel",
                    "arms_hammer_curl", "sh_lateral_raise"
                )
            }
            split == WizardSplit.UPPER_LOWER -> {
                if (priority == WizardPriorityFocus.LEGS_GLUTES) {
                    // Lower Body focus: primary quads/hams/glutes compounds + lighter calves/core/isolation
                    listOf(
                        "legs_barbell_squat", "legs_romanian_deadlift", "legs_bulgarian_split_squat",
                        "legs_hip_thrust", "legs_seated_leg_curl", "hiit_kettlebell_swing"
                    ) to listOf(
                        "legs_standing_calf_raise", "core_hanging_leg_raise", "core_cable_crunch",
                        "core_pallof_press", "core_weighted_plank"
                    )
                } else {
                    // Upper Body focus: primary chest/back compounds + lighter delts/arms accessories
                    listOf(
                        "chest_barbell_bench", "back_weighted_pullup", "chest_incline_db_press",
                        "back_seated_cable_row", "sh_overhead_press", "back_lat_pulldown"
                    ) to listOf(
                        "sh_lateral_raise", "arms_ez_bar_curl", "arms_tricep_pushdown",
                        "sh_face_pull", "arms_hammer_curl"
                    )
                }
            }
            split == WizardSplit.BRO_SPLIT -> {
                listOf(
                    "chest_barbell_bench", "chest_incline_db_press", "chest_weighted_dips",
                    "chest_cable_fly", "chest_low_to_high_fly", "chest_weighted_pushup"
                ) to listOf(
                    "arms_tricep_pushdown", "arms_overhead_tricep_ext", "sh_lateral_raise",
                    "core_cable_crunch", "core_hanging_leg_raise"
                )
            }
            split == WizardSplit.HYBRID -> {
                listOf(
                    "legs_barbell_squat", "chest_barbell_bench", "back_weighted_pullup",
                    "legs_romanian_deadlift", "sh_overhead_press", "hiit_kettlebell_swing"
                ) to listOf(
                    "sh_lateral_raise", "hiit_burpee", "core_hanging_leg_raise",
                    "arms_hammer_curl", "core_pallof_press"
                )
            }
            split == WizardSplit.UPPER_LOWER_PPL -> {
                listOf(
                    "chest_incline_db_press", "back_lat_pulldown", "sh_seated_db_press",
                    "back_seated_cable_row", "chest_barbell_bench", "back_barbell_row"
                ) to listOf(
                    "arms_ez_bar_curl", "arms_tricep_pushdown", "sh_lateral_raise",
                    "sh_face_pull", "arms_overhead_tricep_ext"
                )
            }
            else -> {
                // PPL & Custom default (Push primary chest/shoulders + lighter lateral/tricep/fly accessories)
                listOf(
                    "chest_barbell_bench", "chest_incline_db_press", "sh_seated_db_press",
                    "chest_weighted_dips", "sh_overhead_press", "chest_weighted_pushup"
                ) to listOf(
                    "sh_lateral_raise", "arms_tricep_pushdown", "arms_overhead_tricep_ext",
                    "chest_cable_fly", "sh_cable_lateral_raise", "chest_low_to_high_fly"
                )
            }
        }

        val primarySeed = rawPrimaryIds.toMutableList()
        val secondarySeed = rawSecondaryIds.toMutableList()

        // Inject priority focus anchor at the top of primary when non-balanced
        val priorityId = when (priority) {
            WizardPriorityFocus.UPPER_CHEST_SHOULDERS -> "chest_incline_db_press"
            WizardPriorityFocus.WIDE_V_TAPER_BACK -> "back_weighted_pullup"
            WizardPriorityFocus.ARMS_FOREARMS -> "arms_ez_bar_curl"
            WizardPriorityFocus.LEGS_GLUTES -> "legs_barbell_squat"
            WizardPriorityFocus.CORE_CONDITIONING -> "core_hanging_leg_raise"
            WizardPriorityFocus.BALANCED -> null
        }
        if (priorityId != null && priorityId !in primarySeed) {
            primarySeed.add(0, priorityId)
        }

        val usedIds = linkedSetOf<String>()
        val primaryResolved = mutableListOf<CuratedExercise>()
        val secondaryResolved = mutableListOf<CuratedExercise>()

        // 1. Fill requested primary variations
        for (id in primarySeed) {
            if (primaryResolved.size >= primaryCount) break
            val ex = resolveSafeExercise(id, equipment, guardrail) ?: continue
            if (usedIds.add(ex.id)) {
                primaryResolved.add(ex)
            }
        }

        // 2. Fill requested secondary (lighter muscle) variations
        for (id in secondarySeed) {
            if (secondaryResolved.size >= secondaryCount) break
            val ex = resolveSafeExercise(id, equipment, guardrail) ?: continue
            if (usedIds.add(ex.id)) {
                secondaryResolved.add(ex)
            }
        }

        // 3. Pad primary or secondary from equipment-compatible catalog fallbacks so total always matches user selection
        val fallbackIds = fallbackIdsForEquipment(equipment)
        for (fbId in fallbackIds) {
            if (primaryResolved.size >= primaryCount) break
            val ex = resolveSafeExercise(fbId, equipment, guardrail) ?: continue
            if (usedIds.add(ex.id)) {
                primaryResolved.add(ex)
            }
        }
        for (fbId in fallbackIds.reversed()) {
            if (secondaryResolved.size >= secondaryCount) break
            val ex = resolveSafeExercise(fbId, equipment, guardrail) ?: continue
            if (usedIds.add(ex.id)) {
                secondaryResolved.add(ex)
            }
        }

        // Final guarantee from full catalog if strict equipment had fewer distinct items
        for (candidate in TrainCatalog36.ALL) {
            if (primaryResolved.size >= primaryCount && secondaryResolved.size >= secondaryCount) break
            val ex = resolveSafeExercise(candidate.id, WizardEquipment.FULL_GYM, guardrail) ?: continue
            if (usedIds.add(ex.id)) {
                if (primaryResolved.size < primaryCount) primaryResolved.add(ex)
                else if (secondaryResolved.size < secondaryCount) secondaryResolved.add(ex)
            }
        }

        return primaryResolved.map { it to true } + secondaryResolved.map { it to false }
    }

    private fun resolveSafeExercise(
        id: String,
        equipment: WizardEquipment,
        guardrail: WizardJointGuardrail
    ): CuratedExercise? {
        var resolved = TrainCatalog36.byId(id) ?: return null

        // Joint guardrails
        resolved = when (guardrail) {
            WizardJointGuardrail.LOWER_BACK -> when (resolved.id) {
                "legs_barbell_squat" -> TrainCatalog36.byId("legs_bulgarian_split_squat") ?: resolved
                "legs_romanian_deadlift" -> TrainCatalog36.byId("legs_seated_leg_curl") ?: resolved
                "back_barbell_row" -> TrainCatalog36.byId("back_seated_cable_row") ?: resolved
                else -> resolved
            }
            WizardJointGuardrail.SHOULDER -> when (resolved.id) {
                "chest_weighted_dips" -> TrainCatalog36.byId("chest_cable_fly") ?: resolved
                "sh_overhead_press" -> TrainCatalog36.byId("sh_lateral_raise") ?: resolved
                else -> resolved
            }
            WizardJointGuardrail.KNEE -> when (resolved.id) {
                "legs_barbell_squat" -> TrainCatalog36.byId("legs_hip_thrust") ?: resolved
                "legs_bulgarian_split_squat" -> TrainCatalog36.byId("legs_romanian_deadlift") ?: resolved
                else -> resolved
            }
            WizardJointGuardrail.NONE -> resolved
        }

        // Equipment filter substitutions
        resolved = when (equipment) {
            WizardEquipment.FULL_GYM -> resolved
            WizardEquipment.DUMBBELLS_BENCH -> when {
                resolved.equipment.contains("Dumbbell", ignoreCase = true) ||
                    resolved.equipment.contains("Bodyweight", ignoreCase = true) ||
                    resolved.equipment.contains("Kettlebell", ignoreCase = true) -> resolved
                resolved.id == "chest_barbell_bench" -> TrainCatalog36.byId("chest_incline_db_press") ?: resolved
                resolved.id == "back_lat_pulldown" || resolved.id == "back_seated_cable_row" || resolved.id == "back_barbell_row" ->
                    TrainCatalog36.byId("back_db_shrug") ?: resolved
                resolved.id == "sh_overhead_press" -> TrainCatalog36.byId("sh_seated_db_press") ?: resolved
                resolved.id == "arms_tricep_pushdown" -> TrainCatalog36.byId("arms_hammer_curl") ?: resolved
                resolved.id == "legs_barbell_squat" -> TrainCatalog36.byId("legs_bulgarian_split_squat") ?: resolved
                else -> TrainCatalog36.byId("sh_lateral_raise") ?: resolved
            }
            WizardEquipment.PULL_UP_CALISTHENICS -> when {
                resolved.equipment.contains("Bodyweight", ignoreCase = true) ||
                    resolved.equipment.contains("Pull-Up", ignoreCase = true) ||
                    resolved.equipment.contains("Dip", ignoreCase = true) -> resolved
                resolved.primaryMuscle.filterGroup.name == "CHEST" -> TrainCatalog36.byId("chest_weighted_dips") ?: resolved
                resolved.primaryMuscle.filterGroup.name == "BACK" -> TrainCatalog36.byId("back_weighted_pullup") ?: resolved
                resolved.primaryMuscle.filterGroup.name == "CORE" -> TrainCatalog36.byId("core_hanging_leg_raise") ?: resolved
                else -> TrainCatalog36.byId("hiit_burpee") ?: resolved
            }
            WizardEquipment.BODYWEIGHT_ONLY -> when {
                resolved.equipment.contains("Bodyweight", ignoreCase = true) -> resolved
                resolved.primaryMuscle.filterGroup.name == "CHEST" -> TrainCatalog36.byId("chest_weighted_pushup") ?: resolved
                resolved.primaryMuscle.filterGroup.name == "CORE" -> TrainCatalog36.byId("core_weighted_plank") ?: resolved
                else -> TrainCatalog36.byId("hiit_burpee") ?: resolved
            }
        }
        return resolved
    }

    private fun fallbackIdsForEquipment(equipment: WizardEquipment): List<String> = when (equipment) {
        WizardEquipment.BODYWEIGHT_ONLY -> listOf(
            "chest_weighted_pushup", "hiit_burpee", "core_weighted_plank",
            "legs_bulgarian_split_squat", "core_ab_wheel", "core_hanging_leg_raise",
            "legs_standing_calf_raise", "chest_weighted_dips"
        )
        WizardEquipment.PULL_UP_CALISTHENICS -> listOf(
            "back_weighted_pullup", "chest_weighted_dips", "chest_weighted_pushup",
            "core_hanging_leg_raise", "hiit_burpee", "core_weighted_plank",
            "legs_bulgarian_split_squat", "core_ab_wheel"
        )
        WizardEquipment.DUMBBELLS_BENCH -> listOf(
            "chest_incline_db_press", "sh_seated_db_press", "sh_lateral_raise",
            "legs_bulgarian_split_squat", "arms_incline_db_curl", "hiit_kettlebell_swing",
            "arms_hammer_curl", "back_db_shrug", "core_weighted_plank"
        )
        WizardEquipment.FULL_GYM -> listOf(
            "chest_barbell_bench", "back_weighted_pullup", "legs_barbell_squat",
            "sh_seated_db_press", "sh_lateral_raise", "arms_tricep_pushdown",
            "arms_ez_bar_curl", "core_cable_crunch", "sh_face_pull", "legs_standing_calf_raise"
        )
    }
}

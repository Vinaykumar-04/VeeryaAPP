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
    FOCUSED_45("45_focused", "45 Mins Focused", 45, 5),
    COMPLETE_60("60_complete", "60 Mins Complete", 60, 5),
    UNRUSHED_75("75_unrushed", "75+ Mins Unrushed", 75, 6);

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
 * Pure domain builder transforming the 10-question Session Builder wizard answers
 * into a customizable, equipment-aware, joint-safe training blueprint with 3-6 working sets.
 */
object SessionProgramBuilder {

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

        val baseSetCount = ProgressionEngine.clampSetCount(
            when {
                budget == WizardTimeBudget.EXPRESS_30 -> 3
                isHiit -> 4
                age == WizardTrainingAge.ADVANCED && budget == WizardTimeBudget.UNRUSHED_75 -> 5
                else -> age.baseSets
            }
        )

        val candidatePool = selectCandidateExercises(
            goal = goal,
            split = split,
            equipment = equipment,
            priority = priority,
            guardrail = guardrail
        ).take(budget.movementCount.coerceIn(4, 6))

        val includeWarmup = warmupStyle == WizardWarmUpRestStyle.INCLUDE_WARMUP_TAG
        val restScale = when (activity) {
            WizardActivityLevel.HIGH_OUTPUT -> 0.85f
            WizardActivityLevel.MODERATELY_ACTIVE -> 0.95f
            WizardActivityLevel.LIGHTLY_ACTIVE -> 1.0f
            WizardActivityLevel.DESK_WARRIOR -> 1.08f
        }

        val specs = candidatePool.mapIndexed { idx, ex ->
            val rawRest = if (isHiit) {
                hiitRest
            } else if (ex.isCompound) {
                goal.restCompoundSec
            } else {
                goal.restIsoSec
            }
            val scaledRest = if (isHiit) {
                hiitRest
            } else {
                ((rawRest * restScale).toInt() / 5 * 5).coerceIn(30, 210)
            }
            val targetSets = ProgressionEngine.clampSetCount(
                if (idx == 0 && ex.isCompound && age != WizardTrainingAge.BEGINNER) (baseSetCount + 1).coerceAtMost(6)
                else baseSetCount
            )
            BlueprintExerciseSpec(
                slotId = "bp_slot_${idx}_${ex.id}",
                baseExerciseId = ex.id,
                displayName = ex.name,
                primaryMuscleKey = ex.primaryMuscle.name,
                secondaryMuscleKeys = ex.secondaryMuscles.map { it.name },
                isCompound = ex.isCompound,
                metValue = ex.metValue,
                setCount = targetSets,
                minReps = if (isHiit) repRange.first else if (ex.isCompound) repRange.first else (repRange.first + 2).coerceAtMost(15),
                maxReps = if (isHiit) repRange.second else if (ex.isCompound) repRange.second else (repRange.second + 3).coerceAtMost(20),
                restSeconds = scaledRest,
                includeSetOneWarmUp = includeWarmup && idx < 2 && !isHiit
            )
        }

        val programTitle = when (split) {
            WizardSplit.PPL -> "${goal.label.substringBefore(" ")} PPL · ${answers.daysPerWeek}d"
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

    private fun selectCandidateExercises(
        goal: WizardGoal,
        split: WizardSplit,
        equipment: WizardEquipment,
        priority: WizardPriorityFocus,
        guardrail: WizardJointGuardrail
    ): List<CuratedExercise> {
        val seedIds = when {
            goal == WizardGoal.HIIT || split == WizardSplit.HIIT_PROTOCOL -> listOf(
                "hiit_burpee", "hiit_kettlebell_swing", "chest_weighted_pushup",
                "legs_bulgarian_split_squat", "core_hanging_leg_raise", "core_weighted_plank"
            )
            split == WizardSplit.FAT_LOSS_CIRCUIT || goal == WizardGoal.RECOMP -> listOf(
                "hiit_kettlebell_swing", "chest_incline_db_press", "back_weighted_pullup",
                "legs_bulgarian_split_squat", "hiit_burpee", "core_ab_wheel"
            )
            goal == WizardGoal.CALISTHENICS -> listOf(
                "back_weighted_pullup", "chest_weighted_dips", "chest_weighted_pushup",
                "legs_bulgarian_split_squat", "core_hanging_leg_raise", "core_weighted_plank"
            )
            split == WizardSplit.BRO_SPLIT -> listOf(
                "chest_barbell_bench", "chest_incline_db_press", "chest_weighted_dips",
                "chest_cable_fly", "chest_low_to_high_fly", "arms_tricep_pushdown"
            )
            split == WizardSplit.HYBRID -> listOf(
                "legs_barbell_squat", "chest_barbell_bench", "back_weighted_pullup",
                "hiit_kettlebell_swing", "sh_lateral_raise", "hiit_burpee"
            )
            split == WizardSplit.UPPER_LOWER_PPL -> listOf(
                "chest_incline_db_press", "back_lat_pulldown", "sh_seated_db_press",
                "back_seated_cable_row", "arms_ez_bar_curl", "arms_tricep_pushdown"
            )
            else -> listOf(
                "chest_barbell_bench", "chest_incline_db_press", "sh_seated_db_press",
                "sh_lateral_raise", "arms_tricep_pushdown", "chest_cable_fly"
            )
        }.toMutableList()

        // Inject priority focus anchor at the top when non-balanced
        val priorityId = when (priority) {
            WizardPriorityFocus.UPPER_CHEST_SHOULDERS -> "chest_incline_db_press"
            WizardPriorityFocus.WIDE_V_TAPER_BACK -> "back_weighted_pullup"
            WizardPriorityFocus.ARMS_FOREARMS -> "arms_ez_bar_curl"
            WizardPriorityFocus.LEGS_GLUTES -> "legs_barbell_squat"
            WizardPriorityFocus.CORE_CONDITIONING -> "core_hanging_leg_raise"
            WizardPriorityFocus.BALANCED -> null
        }
        if (priorityId != null && priorityId !in seedIds) {
            seedIds.add(0, priorityId)
        }

        // Apply equipment & joint guardrail substitutions cleanly
        val mapped = seedIds.mapNotNull { id ->
            var resolved = TrainCatalog36.byId(id) ?: return@mapNotNull null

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
            resolved
        }.distinctBy { it.id }.toMutableList()

        // Ensure at least 4 distinct movements always exist
        val fallbacks = when (equipment) {
            WizardEquipment.BODYWEIGHT_ONLY -> listOf(
                "chest_weighted_pushup", "hiit_burpee", "core_weighted_plank", "legs_bulgarian_split_squat", "core_ab_wheel"
            )
            WizardEquipment.PULL_UP_CALISTHENICS -> listOf(
                "back_weighted_pullup", "chest_weighted_dips", "chest_weighted_pushup", "core_hanging_leg_raise", "hiit_burpee"
            )
            WizardEquipment.DUMBBELLS_BENCH -> listOf(
                "chest_incline_db_press", "sh_seated_db_press", "sh_lateral_raise", "legs_bulgarian_split_squat", "arms_incline_db_curl", "hiit_kettlebell_swing"
            )
            WizardEquipment.FULL_GYM -> listOf(
                "chest_barbell_bench", "back_weighted_pullup", "legs_barbell_squat", "sh_lateral_raise", "arms_tricep_pushdown", "core_cable_crunch"
            )
        }
        fallbacks.forEach { fbId ->
            if (mapped.size < 6 && mapped.none { it.id == fbId }) {
                TrainCatalog36.byId(fbId)?.let { mapped.add(it) }
            }
        }
        return mapped
    }
}

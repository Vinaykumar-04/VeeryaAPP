package com.example.data

enum class ExerciseEquipmentType(val label: String) {
    FLAT_BENCH("Flat Bench"),
    INCLINE_BENCH("Incline Bench"),
    DUMBBELLS("Dumbbells"),
    BARBELL("Barbell"),
    PULL_UP_BAR("Pull-Up Bar"),
    DIP_BARS("Dip Bars"),
    KETTLEBELL("Kettlebell"),
    CABLE_MACHINE("Cable Machine"),
    BODYWEIGHT("Bodyweight"),
    FLOOR_MAT("Floor Mat"),
    STEP_BOX("Step Box")
}

enum class MovementArchetype(val id: String, val label: String) {
    HORIZONTAL_PRESS("horizontal_press", "Horizontal Press"),
    INCLINE_PRESS("incline_press", "Incline Press"),
    VERTICAL_PRESS("vertical_press", "Vertical Press"),
    SQUAT("squat", "Squat"),
    HINGE("hinge", "Hip Hinge"),
    VERTICAL_PULL("vertical_pull", "Vertical Pull"),
    HORIZONTAL_ROW("horizontal_row", "Horizontal Row"),
    ARM_CURL("arm_curl", "Arm Curl"),
    TRICEP_EXTENSION("tricep_extension", "Tricep Extension"),
    LATERAL_RAISE("lateral_raise", "Lateral Raise"),
    CORE_FLEXION("core_flexion", "Core Flexion"),
    CARDIO_STRIDE("cardio_stride", "Cardio Stride"),
    CUSTOM_MUSCLE_PULSE("custom_muscle_pulse", "Target Muscle Focus")
}

enum class LimbTrajectory {
    BENCH_PRESS,
    INCLINE_BENCH_PRESS,
    FLOOR_PRESS,
    CABLE_FLY,
    PUSH_UP,
    OVERHEAD_PRESS,
    PIKE_PRESS,
    LANDMINE_PRESS,
    PARALLEL_DIP,
    BENCH_DIP,
    PULL_UP,
    LAT_PULLDOWN,
    STRAIGHT_ARM_PULLDOWN,
    BENT_OVER_ROW,
    SINGLE_ARM_DB_ROW,
    SEATED_CABLE_ROW,
    CHEST_SUPPORTED_ROW,
    INVERTED_ROW,
    DEADLIFT,
    HIP_THRUST,
    SQUAT,
    GOBLET_SQUAT,
    SPLIT_LUNGE,
    STEP_UP,
    NORDIC_CURL,
    LYING_LEG_CURL,
    CALF_RAISE,
    PLANK_HOLD,
    HOLLOW_HOLD,
    L_SIT_HOLD,
    SIDE_PLANK,
    HANGING_LEG_RAISE,
    DRAGON_FLAG,
    CABLE_CRUNCH,
    AB_WHEEL_ROLLOUT,
    STANDING_CURL,
    INCLINE_CURL,
    ROPE_PUSHDOWN,
    OVERHEAD_TRICEP_EXT,
    SKULL_CRUSHER,
    BODYWEIGHT_TRICEP_EXT,
    LATERAL_RAISE,
    REAR_DELT_FLY,
    FACE_PULL
}

data class ExerciseAnimationSpec(
    val equipmentType: ExerciseEquipmentType,
    val bodyAngleDegrees: Float,
    val limbTrajectory: LimbTrajectory,
    val primaryMuscleZone: MuscleGroup,
    val secondaryEquipment: ExerciseEquipmentType? = null,
    val angleModifier: Float = 0f,
    val stanceModifier: Float = 0f,
    val isIsometric: Boolean = false
)

data class ExerciseGuidance(
    val cues: List<String>,
    val mistakeToAvoid: String
)

object ExerciseAnimationSpecs {

    /**
     * Explicit, zero-fallback biomechanical mapping for every variation in WorkoutCatalog.
     */
    private val VARIATION_SPECS: Map<String, ExerciseAnimationSpec> = mapOf(
        // 1. Bench Press & Chest Fly (6)
        "bench_barbell" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            secondaryEquipment = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.BENCH_PRESS,
            primaryMuscleZone = MuscleGroup.CHEST
        ),
        "bench_incline_db" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.INCLINE_BENCH,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 32f,
            limbTrajectory = LimbTrajectory.INCLINE_BENCH_PRESS,
            primaryMuscleZone = MuscleGroup.CHEST,
            angleModifier = -0.30f
        ),
        "bench_flat_db" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.BENCH_PRESS,
            primaryMuscleZone = MuscleGroup.CHEST
        ),
        "bench_close_grip" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            secondaryEquipment = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.BENCH_PRESS,
            primaryMuscleZone = MuscleGroup.TRICEPS,
            stanceModifier = -0.35f
        ),
        "bench_floor" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            secondaryEquipment = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.FLOOR_PRESS,
            primaryMuscleZone = MuscleGroup.CHEST
        ),
        "bench_cable_fly" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 82f,
            limbTrajectory = LimbTrajectory.CABLE_FLY,
            primaryMuscleZone = MuscleGroup.CHEST
        ),

        // 2. Push-Up (6)
        "push_std" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BODYWEIGHT,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.PUSH_UP,
            primaryMuscleZone = MuscleGroup.CHEST
        ),
        "push_diamond" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BODYWEIGHT,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.PUSH_UP,
            primaryMuscleZone = MuscleGroup.TRICEPS,
            stanceModifier = -0.35f
        ),
        "push_incline" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            bodyAngleDegrees = 28f,
            limbTrajectory = LimbTrajectory.PUSH_UP,
            primaryMuscleZone = MuscleGroup.CHEST,
            angleModifier = -0.32f
        ),
        "push_decline" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.STEP_BOX,
            bodyAngleDegrees = -22f,
            limbTrajectory = LimbTrajectory.PUSH_UP,
            primaryMuscleZone = MuscleGroup.CHEST,
            angleModifier = 0.30f
        ),
        "push_archer" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BODYWEIGHT,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.PUSH_UP,
            primaryMuscleZone = MuscleGroup.CHEST,
            stanceModifier = 0.42f
        ),
        "push_pseudo" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BODYWEIGHT,
            bodyAngleDegrees = 14f,
            limbTrajectory = LimbTrajectory.PUSH_UP,
            primaryMuscleZone = MuscleGroup.SHOULDERS,
            angleModifier = 0.38f
        ),

        // 3. Overhead Press (6)
        "ohp_std" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.OVERHEAD_PRESS,
            primaryMuscleZone = MuscleGroup.SHOULDERS
        ),
        "ohp_seated_db" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.INCLINE_BENCH,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 82f,
            limbTrajectory = LimbTrajectory.OVERHEAD_PRESS,
            primaryMuscleZone = MuscleGroup.SHOULDERS,
            angleModifier = -0.15f
        ),
        "ohp_arnold" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 88f,
            limbTrajectory = LimbTrajectory.OVERHEAD_PRESS,
            primaryMuscleZone = MuscleGroup.SHOULDERS,
            angleModifier = 0.25f
        ),
        "ohp_pike" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BODYWEIGHT,
            bodyAngleDegrees = -55f,
            limbTrajectory = LimbTrajectory.PIKE_PRESS,
            primaryMuscleZone = MuscleGroup.SHOULDERS
        ),
        "ohp_push" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.OVERHEAD_PRESS,
            primaryMuscleZone = MuscleGroup.SHOULDERS,
            stanceModifier = 0.30f
        ),
        "ohp_landmine" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 60f,
            limbTrajectory = LimbTrajectory.LANDMINE_PRESS,
            primaryMuscleZone = MuscleGroup.SHOULDERS
        ),

        // 4. Parallel Dip (4)
        "dip_parallel" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DIP_BARS,
            bodyAngleDegrees = 85f,
            limbTrajectory = LimbTrajectory.PARALLEL_DIP,
            primaryMuscleZone = MuscleGroup.TRICEPS
        ),
        "dip_chest" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DIP_BARS,
            bodyAngleDegrees = 65f,
            limbTrajectory = LimbTrajectory.PARALLEL_DIP,
            primaryMuscleZone = MuscleGroup.CHEST,
            angleModifier = 0.30f
        ),
        "dip_weighted" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DIP_BARS,
            secondaryEquipment = ExerciseEquipmentType.KETTLEBELL,
            bodyAngleDegrees = 80f,
            limbTrajectory = LimbTrajectory.PARALLEL_DIP,
            primaryMuscleZone = MuscleGroup.TRICEPS,
            angleModifier = 0.22f
        ),
        "dip_bench" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            bodyAngleDegrees = 78f,
            limbTrajectory = LimbTrajectory.BENCH_DIP,
            primaryMuscleZone = MuscleGroup.TRICEPS
        ),

        // 5. Pull-Up (6)
        "pull_strict" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.PULL_UP,
            primaryMuscleZone = MuscleGroup.LATS
        ),
        "pull_wide" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.PULL_UP,
            primaryMuscleZone = MuscleGroup.LATS,
            stanceModifier = 0.35f
        ),
        "pull_chin" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.PULL_UP,
            primaryMuscleZone = MuscleGroup.BICEPS,
            stanceModifier = -0.30f
        ),
        "pull_neutral" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.PULL_UP,
            primaryMuscleZone = MuscleGroup.LATS,
            stanceModifier = -0.10f
        ),
        "pull_weighted" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            secondaryEquipment = ExerciseEquipmentType.KETTLEBELL,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.PULL_UP,
            primaryMuscleZone = MuscleGroup.LATS,
            angleModifier = 0.25f
        ),
        "pull_explosive" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.PULL_UP,
            primaryMuscleZone = MuscleGroup.LATS,
            angleModifier = 0.35f
        ),

        // 6. Lat Pulldown (3)
        "pulldown_wide" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 84f,
            limbTrajectory = LimbTrajectory.LAT_PULLDOWN,
            primaryMuscleZone = MuscleGroup.LATS,
            stanceModifier = 0.30f
        ),
        "pulldown_close" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 84f,
            limbTrajectory = LimbTrajectory.LAT_PULLDOWN,
            primaryMuscleZone = MuscleGroup.LATS,
            stanceModifier = -0.25f
        ),
        "pulldown_straight_arm" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 58f,
            limbTrajectory = LimbTrajectory.STRAIGHT_ARM_PULLDOWN,
            primaryMuscleZone = MuscleGroup.LATS
        ),

        // 7. Row (6)
        "row_std" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 38f,
            limbTrajectory = LimbTrajectory.BENT_OVER_ROW,
            primaryMuscleZone = MuscleGroup.UPPER_BACK
        ),
        "row_single" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 14f,
            limbTrajectory = LimbTrajectory.SINGLE_ARM_DB_ROW,
            primaryMuscleZone = MuscleGroup.LATS
        ),
        "row_seated_cable" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 88f,
            limbTrajectory = LimbTrajectory.SEATED_CABLE_ROW,
            primaryMuscleZone = MuscleGroup.UPPER_BACK
        ),
        "row_chest_supported" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.INCLINE_BENCH,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 34f,
            limbTrajectory = LimbTrajectory.CHEST_SUPPORTED_ROW,
            primaryMuscleZone = MuscleGroup.UPPER_BACK
        ),
        "row_pendlay" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 6f,
            limbTrajectory = LimbTrajectory.BENT_OVER_ROW,
            primaryMuscleZone = MuscleGroup.UPPER_BACK,
            angleModifier = 0.35f
        ),
        "row_inverted" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            bodyAngleDegrees = 32f,
            limbTrajectory = LimbTrajectory.INVERTED_ROW,
            primaryMuscleZone = MuscleGroup.UPPER_BACK
        ),

        // 8. Deadlift & Hinge (5)
        "dl_rdl" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 40f,
            limbTrajectory = LimbTrajectory.DEADLIFT,
            primaryMuscleZone = MuscleGroup.HAMSTRINGS
        ),
        "dl_conv" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 32f,
            limbTrajectory = LimbTrajectory.DEADLIFT,
            primaryMuscleZone = MuscleGroup.HAMSTRINGS,
            angleModifier = 0.25f
        ),
        "dl_sumo" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 48f,
            limbTrajectory = LimbTrajectory.DEADLIFT,
            primaryMuscleZone = MuscleGroup.GLUTES,
            stanceModifier = 0.40f
        ),
        "dl_trap" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 52f,
            limbTrajectory = LimbTrajectory.DEADLIFT,
            primaryMuscleZone = MuscleGroup.QUADS,
            angleModifier = -0.18f
        ),
        "dl_hip_thrust" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            secondaryEquipment = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.HIP_THRUST,
            primaryMuscleZone = MuscleGroup.GLUTES
        ),

        // 9. Squat (7)
        "squat_std" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 72f,
            limbTrajectory = LimbTrajectory.SQUAT,
            primaryMuscleZone = MuscleGroup.QUADS
        ),
        "squat_front" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 82f,
            limbTrajectory = LimbTrajectory.SQUAT,
            primaryMuscleZone = MuscleGroup.QUADS,
            angleModifier = -0.20f
        ),
        "squat_goblet" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.KETTLEBELL,
            bodyAngleDegrees = 84f,
            limbTrajectory = LimbTrajectory.GOBLET_SQUAT,
            primaryMuscleZone = MuscleGroup.QUADS
        ),
        "squat_pause" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 72f,
            limbTrajectory = LimbTrajectory.SQUAT,
            primaryMuscleZone = MuscleGroup.QUADS,
            angleModifier = 0.15f
        ),
        "squat_sumo" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.KETTLEBELL,
            bodyAngleDegrees = 78f,
            limbTrajectory = LimbTrajectory.GOBLET_SQUAT,
            primaryMuscleZone = MuscleGroup.GLUTES,
            stanceModifier = 0.40f
        ),
        "squat_pistol" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BODYWEIGHT,
            bodyAngleDegrees = 76f,
            limbTrajectory = LimbTrajectory.SQUAT,
            primaryMuscleZone = MuscleGroup.QUADS,
            stanceModifier = -0.35f
        ),
        "squat_jump" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BODYWEIGHT,
            bodyAngleDegrees = 76f,
            limbTrajectory = LimbTrajectory.SQUAT,
            primaryMuscleZone = MuscleGroup.QUADS,
            angleModifier = 0.35f
        ),

        // 10. Split Lunge (4)
        "lunge_bulgarian" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 78f,
            limbTrajectory = LimbTrajectory.SPLIT_LUNGE,
            primaryMuscleZone = MuscleGroup.QUADS,
            angleModifier = 0.35f
        ),
        "lunge_rev" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 84f,
            limbTrajectory = LimbTrajectory.SPLIT_LUNGE,
            primaryMuscleZone = MuscleGroup.GLUTES
        ),
        "lunge_walk" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 84f,
            limbTrajectory = LimbTrajectory.SPLIT_LUNGE,
            primaryMuscleZone = MuscleGroup.QUADS,
            stanceModifier = 0.25f
        ),
        "lunge_stepup" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.STEP_BOX,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 82f,
            limbTrajectory = LimbTrajectory.STEP_UP,
            primaryMuscleZone = MuscleGroup.QUADS
        ),

        // 11. Hamstrings & Calves (4)
        "leg_nordic" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            bodyAngleDegrees = 55f,
            limbTrajectory = LimbTrajectory.NORDIC_CURL,
            primaryMuscleZone = MuscleGroup.HAMSTRINGS
        ),
        "leg_lying_curl" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.LYING_LEG_CURL,
            primaryMuscleZone = MuscleGroup.HAMSTRINGS
        ),
        "leg_calf_stand" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.STEP_BOX,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.CALF_RAISE,
            primaryMuscleZone = MuscleGroup.CALVES
        ),
        "leg_calf_single" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.STEP_BOX,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.CALF_RAISE,
            primaryMuscleZone = MuscleGroup.CALVES,
            stanceModifier = -0.35f
        ),

        // 12. Core Plank & Isometric Holds (6)
        "plank_forearm" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.PLANK_HOLD,
            primaryMuscleZone = MuscleGroup.CORE,
            isIsometric = true
        ),
        "plank_weighted" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            secondaryEquipment = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.PLANK_HOLD,
            primaryMuscleZone = MuscleGroup.CORE,
            angleModifier = 0.15f,
            isIsometric = true
        ),
        "plank_hollow" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            bodyAngleDegrees = 10f,
            limbTrajectory = LimbTrajectory.HOLLOW_HOLD,
            primaryMuscleZone = MuscleGroup.CORE,
            isIsometric = true
        ),
        "plank_lsit" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DIP_BARS,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.L_SIT_HOLD,
            primaryMuscleZone = MuscleGroup.CORE,
            isIsometric = true
        ),
        "plank_shoulder_tap" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            bodyAngleDegrees = 12f,
            limbTrajectory = LimbTrajectory.PLANK_HOLD,
            primaryMuscleZone = MuscleGroup.CORE,
            angleModifier = 0.30f,
            isIsometric = false
        ),
        "plank_side" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            bodyAngleDegrees = 18f,
            limbTrajectory = LimbTrajectory.SIDE_PLANK,
            primaryMuscleZone = MuscleGroup.CORE,
            isIsometric = true
        ),

        // 13. Hanging Core & Crunch (4)
        "core_hanging_leg" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.HANGING_LEG_RAISE,
            primaryMuscleZone = MuscleGroup.CORE
        ),
        "core_dragon_flag" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            bodyAngleDegrees = 42f,
            limbTrajectory = LimbTrajectory.DRAGON_FLAG,
            primaryMuscleZone = MuscleGroup.CORE
        ),
        "core_cable_crunch" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 68f,
            limbTrajectory = LimbTrajectory.CABLE_CRUNCH,
            primaryMuscleZone = MuscleGroup.CORE
        ),
        "core_ab_wheel" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLOOR_MAT,
            bodyAngleDegrees = 18f,
            limbTrajectory = LimbTrajectory.AB_WHEEL_ROLLOUT,
            primaryMuscleZone = MuscleGroup.CORE
        ),

        // 14. Bicep Curl (5)
        "curl_std" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.STANDING_CURL,
            primaryMuscleZone = MuscleGroup.BICEPS
        ),
        "curl_hammer" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.STANDING_CURL,
            primaryMuscleZone = MuscleGroup.BICEPS,
            stanceModifier = 0.25f
        ),
        "curl_incline" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.INCLINE_BENCH,
            secondaryEquipment = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 45f,
            limbTrajectory = LimbTrajectory.INCLINE_CURL,
            primaryMuscleZone = MuscleGroup.BICEPS
        ),
        "curl_barbell" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.STANDING_CURL,
            primaryMuscleZone = MuscleGroup.BICEPS,
            stanceModifier = -0.15f
        ),
        "curl_ez" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.STANDING_CURL,
            primaryMuscleZone = MuscleGroup.BICEPS,
            angleModifier = -0.15f
        ),

        // 15. Tricep Isolation (4)
        "tri_pushdown" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 88f,
            limbTrajectory = LimbTrajectory.ROPE_PUSHDOWN,
            primaryMuscleZone = MuscleGroup.TRICEPS
        ),
        "tri_overhead" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.OVERHEAD_TRICEP_EXT,
            primaryMuscleZone = MuscleGroup.TRICEPS
        ),
        "tri_skull" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            secondaryEquipment = ExerciseEquipmentType.BARBELL,
            bodyAngleDegrees = 0f,
            limbTrajectory = LimbTrajectory.SKULL_CRUSHER,
            primaryMuscleZone = MuscleGroup.TRICEPS
        ),
        "tri_bw" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.FLAT_BENCH,
            bodyAngleDegrees = 42f,
            limbTrajectory = LimbTrajectory.BODYWEIGHT_TRICEP_EXT,
            primaryMuscleZone = MuscleGroup.TRICEPS
        ),

        // 16. Lateral & Rear Delts (4)
        "lat_std" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.LATERAL_RAISE,
            primaryMuscleZone = MuscleGroup.SHOULDERS
        ),
        "lat_cable" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 90f,
            limbTrajectory = LimbTrajectory.LATERAL_RAISE,
            primaryMuscleZone = MuscleGroup.SHOULDERS,
            angleModifier = -0.18f
        ),
        "lat_rear" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.DUMBBELLS,
            bodyAngleDegrees = 42f,
            limbTrajectory = LimbTrajectory.REAR_DELT_FLY,
            primaryMuscleZone = MuscleGroup.SHOULDERS
        ),
        "lat_face_pull" to ExerciseAnimationSpec(
            equipmentType = ExerciseEquipmentType.CABLE_MACHINE,
            bodyAngleDegrees = 86f,
            limbTrajectory = LimbTrajectory.FACE_PULL,
            primaryMuscleZone = MuscleGroup.SHOULDERS
        )
    )

    fun specFor(guide: WorkoutExerciseGuide, variation: ExerciseVariation): ExerciseAnimationSpec {
        VARIATION_SPECS[variation.id]?.let { return it }
        return specForMotionAndMuscle(
            motionType = guide.motionType,
            primaryMuscle = (variation.primaryOverride ?: guide.primaryMuscles).firstOrNull() ?: MuscleGroup.CHEST,
            equipmentHint = guide.equipment,
            angleModifier = variation.angleModifier,
            stanceModifier = variation.stanceModifier
        )
    }

    fun specForName(exerciseName: String, customExercises: List<CustomExerciseItem> = emptyList()): ExerciseAnimationSpec {
        customExercises.firstOrNull { it.name.equals(exerciseName.trim(), ignoreCase = true) }?.let {
            return specForCustom(it)
        }
        val match = WorkoutCatalog.resolveMatch(exerciseName)
        return specFor(match.guide, match.variation)
    }

    fun specForCustom(item: CustomExerciseItem): ExerciseAnimationSpec {
        val eq = parseEquipment(item.equipmentType)
        val muscle = parseMuscle(item.primaryMuscle)
        val trajectory = when {
            eq == ExerciseEquipmentType.INCLINE_BENCH && muscle == MuscleGroup.BICEPS -> LimbTrajectory.INCLINE_CURL
            eq == ExerciseEquipmentType.INCLINE_BENCH && (muscle == MuscleGroup.UPPER_BACK || muscle == MuscleGroup.LATS) -> LimbTrajectory.CHEST_SUPPORTED_ROW
            eq == ExerciseEquipmentType.INCLINE_BENCH -> LimbTrajectory.INCLINE_BENCH_PRESS
            eq == ExerciseEquipmentType.FLAT_BENCH && muscle == MuscleGroup.TRICEPS -> LimbTrajectory.SKULL_CRUSHER
            eq == ExerciseEquipmentType.FLAT_BENCH && muscle == MuscleGroup.GLUTES -> LimbTrajectory.HIP_THRUST
            eq == ExerciseEquipmentType.FLAT_BENCH && muscle == MuscleGroup.LATS -> LimbTrajectory.SINGLE_ARM_DB_ROW
            eq == ExerciseEquipmentType.FLAT_BENCH -> LimbTrajectory.BENCH_PRESS
            eq == ExerciseEquipmentType.PULL_UP_BAR && muscle == MuscleGroup.CORE -> LimbTrajectory.HANGING_LEG_RAISE
            eq == ExerciseEquipmentType.PULL_UP_BAR -> LimbTrajectory.PULL_UP
            eq == ExerciseEquipmentType.DIP_BARS && muscle == MuscleGroup.CORE -> LimbTrajectory.L_SIT_HOLD
            eq == ExerciseEquipmentType.DIP_BARS -> LimbTrajectory.PARALLEL_DIP
            eq == ExerciseEquipmentType.CABLE_MACHINE && muscle == MuscleGroup.TRICEPS -> LimbTrajectory.ROPE_PUSHDOWN
            eq == ExerciseEquipmentType.CABLE_MACHINE && muscle == MuscleGroup.LATS -> LimbTrajectory.LAT_PULLDOWN
            eq == ExerciseEquipmentType.CABLE_MACHINE && muscle == MuscleGroup.UPPER_BACK -> LimbTrajectory.SEATED_CABLE_ROW
            eq == ExerciseEquipmentType.CABLE_MACHINE && muscle == MuscleGroup.CHEST -> LimbTrajectory.CABLE_FLY
            eq == ExerciseEquipmentType.CABLE_MACHINE && muscle == MuscleGroup.CORE -> LimbTrajectory.CABLE_CRUNCH
            eq == ExerciseEquipmentType.CABLE_MACHINE -> LimbTrajectory.FACE_PULL
            eq == ExerciseEquipmentType.KETTLEBELL && (muscle == MuscleGroup.QUADS || muscle == MuscleGroup.GLUTES) -> LimbTrajectory.GOBLET_SQUAT
            eq == ExerciseEquipmentType.STEP_BOX && muscle == MuscleGroup.CALVES -> LimbTrajectory.CALF_RAISE
            eq == ExerciseEquipmentType.STEP_BOX -> LimbTrajectory.STEP_UP
            eq == ExerciseEquipmentType.FLOOR_MAT && muscle == MuscleGroup.HAMSTRINGS -> LimbTrajectory.NORDIC_CURL
            eq == ExerciseEquipmentType.FLOOR_MAT -> LimbTrajectory.PLANK_HOLD
            muscle == MuscleGroup.BICEPS -> LimbTrajectory.STANDING_CURL
            muscle == MuscleGroup.TRICEPS -> LimbTrajectory.OVERHEAD_TRICEP_EXT
            muscle == MuscleGroup.SHOULDERS -> LimbTrajectory.OVERHEAD_PRESS
            muscle == MuscleGroup.UPPER_BACK || muscle == MuscleGroup.LATS -> LimbTrajectory.BENT_OVER_ROW
            muscle == MuscleGroup.HAMSTRINGS || muscle == MuscleGroup.GLUTES -> LimbTrajectory.DEADLIFT
            muscle == MuscleGroup.QUADS -> LimbTrajectory.SQUAT
            muscle == MuscleGroup.CALVES -> LimbTrajectory.CALF_RAISE
            muscle == MuscleGroup.CORE -> LimbTrajectory.PLANK_HOLD
            else -> LimbTrajectory.PUSH_UP
        }
        return ExerciseAnimationSpec(
            equipmentType = eq,
            bodyAngleDegrees = when (trajectory) {
                LimbTrajectory.INCLINE_BENCH_PRESS -> 32f
                LimbTrajectory.BENCH_PRESS, LimbTrajectory.FLOOR_PRESS, LimbTrajectory.PLANK_HOLD -> 0f
                LimbTrajectory.BENT_OVER_ROW, LimbTrajectory.DEADLIFT -> 38f
                else -> 88f
            },
            limbTrajectory = trajectory,
            primaryMuscleZone = muscle,
            isIsometric = trajectory == LimbTrajectory.PLANK_HOLD || trajectory == LimbTrajectory.HOLLOW_HOLD || trajectory == LimbTrajectory.L_SIT_HOLD || trajectory == LimbTrajectory.SIDE_PLANK
        )
    }

    fun specForMotionAndMuscle(
        motionType: ExerciseMotionType,
        primaryMuscle: MuscleGroup = MuscleGroup.CHEST,
        equipmentHint: String = "",
        angleModifier: Float = 0f,
        stanceModifier: Float = 0f
    ): ExerciseAnimationSpec {
        val hint = equipmentHint.lowercase()
        return when (motionType) {
            ExerciseMotionType.PUSH_UP -> ExerciseAnimationSpec(
                equipmentType = if ("bench" in hint) ExerciseEquipmentType.FLAT_BENCH else ExerciseEquipmentType.BODYWEIGHT,
                bodyAngleDegrees = 0f,
                limbTrajectory = if ("bench" in hint && "incline" in hint) LimbTrajectory.INCLINE_BENCH_PRESS
                else if ("bench" in hint) LimbTrajectory.BENCH_PRESS
                else LimbTrajectory.PUSH_UP,
                primaryMuscleZone = primaryMuscle,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.SQUAT -> ExerciseAnimationSpec(
                equipmentType = if ("kettlebell" in hint) ExerciseEquipmentType.KETTLEBELL else ExerciseEquipmentType.BARBELL,
                bodyAngleDegrees = 76f,
                limbTrajectory = LimbTrajectory.SQUAT,
                primaryMuscleZone = MuscleGroup.QUADS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.DEADLIFT -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.BARBELL,
                bodyAngleDegrees = 38f,
                limbTrajectory = LimbTrajectory.DEADLIFT,
                primaryMuscleZone = MuscleGroup.HAMSTRINGS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.PULL_UP -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.PULL_UP_BAR,
                bodyAngleDegrees = 90f,
                limbTrajectory = LimbTrajectory.PULL_UP,
                primaryMuscleZone = MuscleGroup.LATS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.ROW -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.BARBELL,
                bodyAngleDegrees = 36f,
                limbTrajectory = LimbTrajectory.BENT_OVER_ROW,
                primaryMuscleZone = MuscleGroup.UPPER_BACK,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.OVERHEAD_PRESS -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.BARBELL,
                bodyAngleDegrees = 90f,
                limbTrajectory = LimbTrajectory.OVERHEAD_PRESS,
                primaryMuscleZone = MuscleGroup.SHOULDERS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.PLANK -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.FLOOR_MAT,
                bodyAngleDegrees = 0f,
                limbTrajectory = LimbTrajectory.PLANK_HOLD,
                primaryMuscleZone = MuscleGroup.CORE,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier,
                isIsometric = true
            )
            ExerciseMotionType.LUNGE -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.DUMBBELLS,
                bodyAngleDegrees = 82f,
                limbTrajectory = LimbTrajectory.SPLIT_LUNGE,
                primaryMuscleZone = MuscleGroup.QUADS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.DIP -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.DIP_BARS,
                bodyAngleDegrees = 80f,
                limbTrajectory = LimbTrajectory.PARALLEL_DIP,
                primaryMuscleZone = MuscleGroup.TRICEPS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.CURL -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.DUMBBELLS,
                bodyAngleDegrees = 90f,
                limbTrajectory = LimbTrajectory.STANDING_CURL,
                primaryMuscleZone = MuscleGroup.BICEPS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
            ExerciseMotionType.LATERAL_RAISE -> ExerciseAnimationSpec(
                equipmentType = ExerciseEquipmentType.DUMBBELLS,
                bodyAngleDegrees = 90f,
                limbTrajectory = LimbTrajectory.LATERAL_RAISE,
                primaryMuscleZone = MuscleGroup.SHOULDERS,
                angleModifier = angleModifier,
                stanceModifier = stanceModifier
            )
        }
    }

    fun guidanceFor(guide: WorkoutExerciseGuide, variation: ExerciseVariation): ExerciseGuidance {
        val spec = specFor(guide, variation)
        val cue1 = variation.cue
        val (cue2, cue3, mistake) = when (spec.limbTrajectory) {
            LimbTrajectory.BENCH_PRESS, LimbTrajectory.INCLINE_BENCH_PRESS, LimbTrajectory.FLOOR_PRESS -> Triple(
                "Pin shoulder blades back and down into the bench before unracking.",
                "Control a 2-second descent, pause softly, and press smoothly to lockout.",
                "Flaring elbows straight out to 90° or bouncing weight off the chest."
            )
            LimbTrajectory.CABLE_FLY -> Triple(
                "Keep a gentle fixed bend in the elbows through the entire arc.",
                "Squeeze inner chest for 1 second as handles meet in front of sternum.",
                "Turning the fly into a heavy press by bending elbows excessively."
            )
            LimbTrajectory.PUSH_UP -> Triple(
                "Keep glutes, abs, and ribs braced as one straight plank from head to heel.",
                "Track elbows at ~45° from your torso and press all the way through shoulders.",
                "Letting hips sag toward the floor or rushing half-depth reps."
            )
            LimbTrajectory.OVERHEAD_PRESS, LimbTrajectory.PIKE_PRESS, LimbTrajectory.LANDMINE_PRESS -> Triple(
                "Squeeze glutes and tuck ribs down so your lower back stays neutral.",
                "Press directly overhead until biceps frame your ears cleanly.",
                "Leaning back into a lumbar arch or shrugging traps up toward ears."
            )
            LimbTrajectory.PARALLEL_DIP, LimbTrajectory.BENCH_DIP -> Triple(
                "Depress shoulders away from ears before bending the elbows.",
                "Descend smoothly until upper arms reach parallel, then press cleanly up.",
                "Dropping too deep with rounded shoulders, stressing the front capsule."
            )
            LimbTrajectory.PULL_UP, LimbTrajectory.LAT_PULLDOWN -> Triple(
                "Initiate every rep by pulling shoulder blades down before bending arms.",
                "Drive elbows straight toward ribs and hold peak squeeze briefly.",
                "Kipping with momentum or shrugging shoulders up at the top."
            )
            LimbTrajectory.STRAIGHT_ARM_PULLDOWN -> Triple(
                "Hinge slightly at hips with ribs stacked and soft-locked elbows.",
                "Sweep the bar smoothly to thighs using lats, not triceps.",
                "Bending elbows and turning the movement into a tricep pushdown."
            )
            LimbTrajectory.BENT_OVER_ROW, LimbTrajectory.SINGLE_ARM_DB_ROW,
            LimbTrajectory.SEATED_CABLE_ROW, LimbTrajectory.CHEST_SUPPORTED_ROW, LimbTrajectory.INVERTED_ROW -> Triple(
                "Maintain a long, braced neutral spine throughout every rep.",
                "Pull elbows back toward hips and pause 1 second at full scapular squeeze.",
                "Jerking the torso upright to swing weight instead of pulling with the back."
            )
            LimbTrajectory.DEADLIFT -> Triple(
                "Push hips backward while keeping the bar close along shins and thighs.",
                "Brace lats tight and drive feet straight into the floor to stand tall.",
                "Rounding the lower back off the floor or hyperextending at lockout."
            )
            LimbTrajectory.HIP_THRUST -> Triple(
                "Rest upper back squarely across bench edge with shins vertical at top.",
                "Tuck chin slightly and squeeze glutes hard for 1 second at full extension.",
                "Over-arching the lower back instead of finishing with posterior pelvic tilt."
            )
            LimbTrajectory.SQUAT, LimbTrajectory.GOBLET_SQUAT -> Triple(
                "Brace core 360° and sit hips down while knees track cleanly over toes.",
                "Reach full controlled depth and drive evenly through mid-foot.",
                "Letting knees cave inward or heels peel off the floor at the bottom."
            )
            LimbTrajectory.SPLIT_LUNGE, LimbTrajectory.STEP_UP -> Triple(
                "Keep torso tall and load weight cleanly through the front mid-foot.",
                "Control the descent smoothly without slamming the trailing knee.",
                "Pushing off the back toes instead of driving through the working leg."
            )
            LimbTrajectory.NORDIC_CURL, LimbTrajectory.LYING_LEG_CURL -> Triple(
                "Keep hips fully extended and glutes engaged to isolate hamstrings.",
                "Take 3 full seconds on the lowering phase for maximum tendon strength.",
                "Bending at the hips to shorten the lever and reduce hamstring tension."
            )
            LimbTrajectory.CALF_RAISE -> Triple(
                "Drop heels below the step for a full 1-second stretched pause.",
                "Drive high onto the big-toe ball and hold peak squeeze cleanly.",
                "Bouncing fast at the bottom using Achilles spring instead of calf work."
            )
            LimbTrajectory.PLANK_HOLD, LimbTrajectory.HOLLOW_HOLD, LimbTrajectory.L_SIT_HOLD, LimbTrajectory.SIDE_PLANK -> Triple(
                "Exhale slowly while pulling ribs down toward pelvis for full tension.",
                "Keep glutes and quads tight so the spine stays completely neutral.",
                "Holding your breath or letting the lower back arch as fatigue sets in."
            )
            LimbTrajectory.HANGING_LEG_RAISE, LimbTrajectory.DRAGON_FLAG, LimbTrajectory.CABLE_CRUNCH, LimbTrajectory.AB_WHEEL_ROLLOUT -> Triple(
                "Curl the pelvis upward or flex ribs down rather than just swinging legs.",
                "Lower slowly under full control to maximize eccentric core demand.",
                "Using momentum swing or letting lower back arch away from neutral."
            )
            LimbTrajectory.STANDING_CURL, LimbTrajectory.INCLINE_CURL -> Triple(
                "Keep upper arms quiet beside or behind your torso throughout.",
                "Curl to peak contraction and lower for a controlled 2–3 seconds.",
                "Swinging hips and shoulders backward to heave extra weight."
            )
            LimbTrajectory.ROPE_PUSHDOWN, LimbTrajectory.OVERHEAD_TRICEP_EXT,
            LimbTrajectory.SKULL_CRUSHER, LimbTrajectory.BODYWEIGHT_TRICEP_EXT -> Triple(
                "Keep elbows anchored in one position so only the forearm moves.",
                "Reach a deep stretch and extend cleanly to full tricep lockout.",
                "Letting elbows drift wide or using body weight to push the load."
            )
            LimbTrajectory.LATERAL_RAISE, LimbTrajectory.REAR_DELT_FLY, LimbTrajectory.FACE_PULL -> Triple(
                "Relax upper traps and sweep weights wide rather than shrugging up.",
                "Pause smoothly at shoulder height before controlling the descent.",
                "Using heavy torso swing that shifts tension away from the deltoids."
            )
        }
        return ExerciseGuidance(
            cues = listOf(cue1, cue2, cue3),
            mistakeToAvoid = mistake
        )
    }

    fun customToGuide(item: CustomExerciseItem): WorkoutExerciseGuide {
        val muscle = parseMuscle(item.primaryMuscle)
        val eq = parseEquipment(item.equipmentType)
        val category = when (muscle) {
            MuscleGroup.CHEST, MuscleGroup.SHOULDERS -> "Push"
            MuscleGroup.UPPER_BACK, MuscleGroup.LATS -> "Pull"
            MuscleGroup.QUADS, MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES, MuscleGroup.CALVES -> "Legs"
            MuscleGroup.CORE -> "Core"
            MuscleGroup.BICEPS, MuscleGroup.TRICEPS -> "Arms"
        }
        val motionType = when (muscle) {
            MuscleGroup.CHEST -> ExerciseMotionType.PUSH_UP
            MuscleGroup.SHOULDERS -> ExerciseMotionType.OVERHEAD_PRESS
            MuscleGroup.UPPER_BACK -> ExerciseMotionType.ROW
            MuscleGroup.LATS -> ExerciseMotionType.PULL_UP
            MuscleGroup.QUADS -> ExerciseMotionType.SQUAT
            MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES -> ExerciseMotionType.DEADLIFT
            MuscleGroup.CALVES -> ExerciseMotionType.LUNGE
            MuscleGroup.CORE -> ExerciseMotionType.PLANK
            MuscleGroup.BICEPS -> ExerciseMotionType.CURL
            MuscleGroup.TRICEPS -> ExerciseMotionType.DIP
        }
        val firstCue = item.cues.firstOrNull().orEmpty().ifBlank {
            "Control tempo smoothly with full range of motion and stable joint alignment."
        }
        return WorkoutExerciseGuide(
            id = "custom_${item.id}",
            name = item.name,
            category = category,
            equipment = eq.label,
            motionType = motionType,
            primaryMuscles = listOf(muscle),
            secondaryMuscles = listOf(MuscleGroup.CORE),
            defaultSets = item.defaultSets,
            defaultReps = item.defaultReps,
            defaultWeightKg = item.defaultWeightKg,
            restSeconds = 75,
            formCue = firstCue,
            variations = listOf(
                ExerciseVariation(
                    id = "custom_var_${item.id}",
                    label = item.discipline,
                    fullName = item.name,
                    difficulty = "Custom",
                    cue = firstCue
                )
            )
        )
    }

    fun parseEquipment(raw: String): ExerciseEquipmentType {
        val norm = raw.trim().lowercase()
        return when {
            "incline" in norm -> ExerciseEquipmentType.INCLINE_BENCH
            "bench" in norm -> ExerciseEquipmentType.FLAT_BENCH
            "dumbbell" in norm || "db" in norm -> ExerciseEquipmentType.DUMBBELLS
            "barbell" in norm || "ez" in norm -> ExerciseEquipmentType.BARBELL
            "pull" in norm && "bar" in norm -> ExerciseEquipmentType.PULL_UP_BAR
            "dip" in norm || "parallette" in norm -> ExerciseEquipmentType.DIP_BARS
            "kettlebell" in norm || "kb" in norm -> ExerciseEquipmentType.KETTLEBELL
            "cable" in norm || "machine" in norm -> ExerciseEquipmentType.CABLE_MACHINE
            "mat" in norm || "floor" in norm -> ExerciseEquipmentType.FLOOR_MAT
            "box" in norm || "step" in norm -> ExerciseEquipmentType.STEP_BOX
            else -> ExerciseEquipmentType.BODYWEIGHT
        }
    }

    fun parseMuscle(raw: String): MuscleGroup {
        val norm = raw.trim().lowercase()
        return MuscleGroup.entries.firstOrNull { it.label.lowercase() == norm } ?: when {
            "chest" in norm || "pec" in norm -> MuscleGroup.CHEST
            "shoulder" in norm || "delt" in norm -> MuscleGroup.SHOULDERS
            "bicep" in norm -> MuscleGroup.BICEPS
            "tricep" in norm -> MuscleGroup.TRICEPS
            "lat" in norm -> MuscleGroup.LATS
            "back" in norm || "trap" in norm -> MuscleGroup.UPPER_BACK
            "core" in norm || "ab" in norm -> MuscleGroup.CORE
            "quad" in norm -> MuscleGroup.QUADS
            "ham" in norm -> MuscleGroup.HAMSTRINGS
            "glute" in norm -> MuscleGroup.GLUTES
            "calf" in norm || "calves" in norm -> MuscleGroup.CALVES
            else -> MuscleGroup.CHEST
        }
    }

    /**
     * Resolves every catalog exercise, variation, cardio activity, or custom user exercise
     * to its dedicated 2D anatomical movement archetype.
     */
    fun archetypeFor(
        spec: ExerciseAnimationSpec,
        isCustom: Boolean = false,
        exerciseName: String = ""
    ): MovementArchetype {
        val norm = exerciseName.trim().lowercase()
        val isCardioName = listOf(
            "sprint", "run", "jog", "cardio", "hiit", "burpee", "jump",
            "cycle", "bike", "swim", "rope", "stride", "stair", "treadmill"
        ).any { it in norm }
        if (isCardioName) return MovementArchetype.CARDIO_STRIDE

        if (isCustom) {
            return when {
                "incline" in norm && ("press" in norm || "bench" in norm) -> MovementArchetype.INCLINE_PRESS
                "bench" in norm || "push-up" in norm || "pushup" in norm || "fly" in norm -> MovementArchetype.HORIZONTAL_PRESS
                "overhead" in norm || "shoulder press" in norm || "military" in norm || "pike" in norm -> MovementArchetype.VERTICAL_PRESS
                "squat" in norm || "lunge" in norm || "step" in norm -> MovementArchetype.SQUAT
                "deadlift" in norm || "rdl" in norm || "hinge" in norm || "thrust" in norm -> MovementArchetype.HINGE
                "pull-up" in norm || "pullup" in norm || "chin" in norm || "pulldown" in norm -> MovementArchetype.VERTICAL_PULL
                "row" in norm || "face pull" in norm -> MovementArchetype.HORIZONTAL_ROW
                "curl" in norm && "leg" !in norm && "nordic" !in norm -> MovementArchetype.ARM_CURL
                "tricep" in norm || "pushdown" in norm || "skull" in norm || "dip" in norm -> MovementArchetype.TRICEP_EXTENSION
                "lateral" in norm -> MovementArchetype.LATERAL_RAISE
                "crunch" in norm || "plank" in norm || "leg raise" in norm || "ab" in norm -> MovementArchetype.CORE_FLEXION
                else -> MovementArchetype.CUSTOM_MUSCLE_PULSE
            }
        }

        return when (spec.limbTrajectory) {
            LimbTrajectory.BENCH_PRESS,
            LimbTrajectory.FLOOR_PRESS,
            LimbTrajectory.CABLE_FLY,
            LimbTrajectory.PUSH_UP -> MovementArchetype.HORIZONTAL_PRESS

            LimbTrajectory.INCLINE_BENCH_PRESS -> MovementArchetype.INCLINE_PRESS

            LimbTrajectory.OVERHEAD_PRESS,
            LimbTrajectory.PIKE_PRESS,
            LimbTrajectory.LANDMINE_PRESS -> MovementArchetype.VERTICAL_PRESS

            LimbTrajectory.SQUAT,
            LimbTrajectory.GOBLET_SQUAT,
            LimbTrajectory.SPLIT_LUNGE,
            LimbTrajectory.STEP_UP,
            LimbTrajectory.CALF_RAISE -> MovementArchetype.SQUAT

            LimbTrajectory.DEADLIFT,
            LimbTrajectory.HIP_THRUST,
            LimbTrajectory.NORDIC_CURL,
            LimbTrajectory.LYING_LEG_CURL -> MovementArchetype.HINGE

            LimbTrajectory.PULL_UP,
            LimbTrajectory.LAT_PULLDOWN,
            LimbTrajectory.STRAIGHT_ARM_PULLDOWN -> MovementArchetype.VERTICAL_PULL

            LimbTrajectory.BENT_OVER_ROW,
            LimbTrajectory.SINGLE_ARM_DB_ROW,
            LimbTrajectory.SEATED_CABLE_ROW,
            LimbTrajectory.CHEST_SUPPORTED_ROW,
            LimbTrajectory.INVERTED_ROW,
            LimbTrajectory.REAR_DELT_FLY,
            LimbTrajectory.FACE_PULL -> MovementArchetype.HORIZONTAL_ROW

            LimbTrajectory.STANDING_CURL,
            LimbTrajectory.INCLINE_CURL -> MovementArchetype.ARM_CURL

            LimbTrajectory.ROPE_PUSHDOWN,
            LimbTrajectory.OVERHEAD_TRICEP_EXT,
            LimbTrajectory.SKULL_CRUSHER,
            LimbTrajectory.BODYWEIGHT_TRICEP_EXT,
            LimbTrajectory.PARALLEL_DIP,
            LimbTrajectory.BENCH_DIP -> MovementArchetype.TRICEP_EXTENSION

            LimbTrajectory.LATERAL_RAISE -> MovementArchetype.LATERAL_RAISE

            LimbTrajectory.PLANK_HOLD,
            LimbTrajectory.HOLLOW_HOLD,
            LimbTrajectory.L_SIT_HOLD,
            LimbTrajectory.SIDE_PLANK,
            LimbTrajectory.HANGING_LEG_RAISE,
            LimbTrajectory.DRAGON_FLAG,
            LimbTrajectory.CABLE_CRUNCH,
            LimbTrajectory.AB_WHEEL_ROLLOUT -> MovementArchetype.CORE_FLEXION
        }
    }

    /**
     * Accurate exercise-level MET burn multiplier for Exercise Library badges and Detail telemetry.
     */
    fun metFor(
        spec: ExerciseAnimationSpec,
        exerciseName: String = "",
        isCustom: Boolean = false
    ): Double {
        val archetype = archetypeFor(spec, isCustom = isCustom, exerciseName = exerciseName)
        return when (archetype) {
            MovementArchetype.CARDIO_STRIDE -> 8.5
            MovementArchetype.SQUAT -> if (spec.limbTrajectory == LimbTrajectory.CALF_RAISE) 4.2 else 6.0
            MovementArchetype.HINGE -> if (spec.limbTrajectory == LimbTrajectory.DEADLIFT) 6.2 else 5.5
            MovementArchetype.VERTICAL_PULL -> if (spec.limbTrajectory == LimbTrajectory.PULL_UP) 6.0 else 5.0
            MovementArchetype.HORIZONTAL_PRESS -> if (spec.limbTrajectory == LimbTrajectory.CABLE_FLY) 4.5 else 5.5
            MovementArchetype.INCLINE_PRESS -> 5.5
            MovementArchetype.VERTICAL_PRESS -> 5.5
            MovementArchetype.HORIZONTAL_ROW -> if (spec.limbTrajectory == LimbTrajectory.BENT_OVER_ROW) 5.8 else 5.0
            MovementArchetype.TRICEP_EXTENSION -> if (spec.limbTrajectory == LimbTrajectory.PARALLEL_DIP) 5.8 else 4.2
            MovementArchetype.ARM_CURL -> 4.2
            MovementArchetype.LATERAL_RAISE -> 4.0
            MovementArchetype.CORE_FLEXION -> 4.8
            MovementArchetype.CUSTOM_MUSCLE_PULSE -> 6.0
        }
    }
}

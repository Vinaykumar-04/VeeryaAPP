package com.example.data

enum class MuscleGroup(val label: String, val isBackSide: Boolean) {
    CHEST("Chest", false),
    SHOULDERS("Shoulders", false),
    BICEPS("Biceps", false),
    TRICEPS("Triceps", true),
    UPPER_BACK("Upper Back", true),
    LATS("Lats", true),
    CORE("Core", false),
    QUADS("Quads", false),
    HAMSTRINGS("Hamstrings", true),
    GLUTES("Glutes", true),
    CALVES("Calves", true)
}

enum class ExerciseMotionType {
    PUSH_UP,
    SQUAT,
    DEADLIFT,
    PULL_UP,
    ROW,
    OVERHEAD_PRESS,
    PLANK,
    LUNGE,
    DIP,
    CURL,
    LATERAL_RAISE
}

data class ExerciseVariation(
    val id: String,
    val label: String,
    val fullName: String,
    val difficulty: String,
    val cue: String,
    val angleModifier: Float = 0f,
    val stanceModifier: Float = 0f,
    val primaryOverride: List<MuscleGroup>? = null,
    val secondaryOverride: List<MuscleGroup>? = null,
    val defaultHoldSeconds: Int = 0
)

data class WorkoutExerciseGuide(
    val id: String,
    val name: String,
    val category: String, // Push, Pull, Legs, Core, Arms
    val equipment: String,
    val motionType: ExerciseMotionType,
    val primaryMuscles: List<MuscleGroup>,
    val secondaryMuscles: List<MuscleGroup>,
    val defaultSets: Int,
    val defaultReps: Int,
    val defaultWeightKg: Double,
    val restSeconds: Int,
    val formCue: String,
    val variations: List<ExerciseVariation>
)

data class ExerciseMatch(
    val guide: WorkoutExerciseGuide,
    val variation: ExerciseVariation,
    val exactMatch: Boolean
)

object WorkoutCatalog {

    val CATEGORIES = listOf("All", "Push", "Pull", "Legs", "Core", "Arms")

    val EXERCISES: List<WorkoutExerciseGuide> = listOf(
        // 1. BENCH PRESS & CHEST FLY
        WorkoutExerciseGuide(
            id = "bench_press",
            name = "Bench Press",
            category = "Push",
            equipment = "Barbell / Dumbbells / Cables",
            motionType = ExerciseMotionType.PUSH_UP,
            primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CORE),
            defaultSets = 4,
            defaultReps = 8,
            defaultWeightKg = 50.0,
            restSeconds = 120,
            formCue = "Retract shoulder blades, lower with control, drive smoothly to lockout.",
            variations = listOf(
                ExerciseVariation(
                    id = "bench_barbell",
                    label = "Barbell Flat",
                    fullName = "Barbell Bench Press",
                    difficulty = "Intermediate",
                    cue = "Plant feet, touch mid-chest, drive bar slightly back to lockout."
                ),
                ExerciseVariation(
                    id = "bench_incline_db",
                    label = "Incline DB",
                    fullName = "Incline Dumbbell Press",
                    difficulty = "Beginner",
                    cue = "30° bench angle, deep upper-chest stretch, smooth 2s descent.",
                    angleModifier = -0.30f,
                    primaryOverride = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS)
                ),
                ExerciseVariation(
                    id = "bench_flat_db",
                    label = "Flat DB",
                    fullName = "Flat Dumbbell Press",
                    difficulty = "Beginner",
                    cue = "45° elbows, full pec stretch at bottom, press cleanly together.",
                    angleModifier = -0.08f
                ),
                ExerciseVariation(
                    id = "bench_close_grip",
                    label = "Close-Grip",
                    fullName = "Close-Grip Bench Press",
                    difficulty = "Intermediate",
                    cue = "Hands shoulder-width, elbows tucked tight to overload triceps.",
                    stanceModifier = -0.35f,
                    primaryOverride = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST)
                ),
                ExerciseVariation(
                    id = "bench_floor",
                    label = "Floor Press",
                    fullName = "Floor Barbell Press",
                    difficulty = "Intermediate",
                    cue = "Pause triceps lightly on floor to protect shoulders and build lockout.",
                    angleModifier = 0.15f
                ),
                ExerciseVariation(
                    id = "bench_cable_fly",
                    label = "Cable Fly",
                    fullName = "Cable Chest Fly",
                    difficulty = "Beginner",
                    cue = "Soft elbows, sweep handles together and squeeze inner chest 1s.",
                    stanceModifier = 0.35f,
                    primaryOverride = listOf(MuscleGroup.CHEST),
                    secondaryOverride = listOf(MuscleGroup.SHOULDERS)
                )
            )
        ),

        // 2. PUSH-UP
        WorkoutExerciseGuide(
            id = "push_up",
            name = "Push-Up",
            category = "Push",
            equipment = "Bodyweight",
            motionType = ExerciseMotionType.PUSH_UP,
            primaryMuscles = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CORE),
            defaultSets = 3,
            defaultReps = 15,
            defaultWeightKg = 0.0,
            restSeconds = 60,
            formCue = "Brace core, lower chest near floor with 45° elbows, drive explosively.",
            variations = listOf(
                ExerciseVariation(
                    id = "push_std",
                    label = "Standard",
                    fullName = "Push-Up",
                    difficulty = "Beginner",
                    cue = "Hands slightly wider than shoulders, rigid straight body line."
                ),
                ExerciseVariation(
                    id = "push_diamond",
                    label = "Diamond",
                    fullName = "Diamond Push-Up",
                    difficulty = "Intermediate",
                    cue = "Thumbs & index fingers close to torch triceps and inner chest.",
                    stanceModifier = -0.35f,
                    primaryOverride = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST)
                ),
                ExerciseVariation(
                    id = "push_incline",
                    label = "Incline",
                    fullName = "Incline Push-Up",
                    difficulty = "Beginner",
                    cue = "Hands elevated on bench for smooth shoulder-friendly volume.",
                    angleModifier = -0.32f
                ),
                ExerciseVariation(
                    id = "push_decline",
                    label = "Decline",
                    fullName = "Decline Push-Up",
                    difficulty = "Advanced",
                    cue = "Feet elevated to load upper chest and front deltoids.",
                    angleModifier = 0.30f,
                    primaryOverride = listOf(MuscleGroup.CHEST, MuscleGroup.SHOULDERS)
                ),
                ExerciseVariation(
                    id = "push_archer",
                    label = "Archer",
                    fullName = "Archer Push-Up",
                    difficulty = "Advanced",
                    cue = "Shift weight over working arm while keeping assisting arm straight.",
                    stanceModifier = 0.42f
                ),
                ExerciseVariation(
                    id = "push_pseudo",
                    label = "Pseudo-Planche",
                    fullName = "Pseudo-Planche Push-Up",
                    difficulty = "Advanced",
                    cue = "Lean shoulders past wrists with protraction at full lockout.",
                    angleModifier = 0.38f,
                    primaryOverride = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CHEST)
                )
            )
        ),

        // 3. OVERHEAD PRESS
        WorkoutExerciseGuide(
            id = "overhead_press",
            name = "Overhead Press",
            category = "Push",
            equipment = "Barbell / Dumbbells / Bodyweight",
            motionType = ExerciseMotionType.OVERHEAD_PRESS,
            primaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.CORE, MuscleGroup.UPPER_BACK),
            defaultSets = 3,
            defaultReps = 10,
            defaultWeightKg = 25.0,
            restSeconds = 90,
            formCue = "Squeeze glutes & ribs down, press straight overhead with biceps by ears.",
            variations = listOf(
                ExerciseVariation(
                    id = "ohp_std",
                    label = "Standing Barbell",
                    fullName = "Standing Overhead Press",
                    difficulty = "Intermediate",
                    cue = "Strict press with zero leg bounce and braced core."
                ),
                ExerciseVariation(
                    id = "ohp_seated_db",
                    label = "Seated DB",
                    fullName = "Seated Dumbbell Shoulder Press",
                    difficulty = "Beginner",
                    cue = "Smooth vertical arc without shrugging upper traps.",
                    angleModifier = -0.15f
                ),
                ExerciseVariation(
                    id = "ohp_arnold",
                    label = "Arnold",
                    fullName = "Arnold Dumbbell Press",
                    difficulty = "Intermediate",
                    cue = "Rotate palms from inward to forward for full delt recruitment.",
                    angleModifier = 0.25f
                ),
                ExerciseVariation(
                    id = "ohp_pike",
                    label = "Pike Push-Up",
                    fullName = "Pike Push-Up",
                    difficulty = "Intermediate",
                    cue = "Hips high in inverted V, lower crown forward of hands, press tall.",
                    angleModifier = 0.35f
                ),
                ExerciseVariation(
                    id = "ohp_push",
                    label = "Push Press",
                    fullName = "Push Press",
                    difficulty = "Advanced",
                    cue = "Quick shallow knee dip to launch heavier overhead lockout.",
                    stanceModifier = 0.30f
                ),
                ExerciseVariation(
                    id = "ohp_landmine",
                    label = "Landmine",
                    fullName = "Landmine Press",
                    difficulty = "Beginner",
                    cue = "Angled pressing path for smooth shoulder-friendly strength.",
                    angleModifier = -0.28f
                )
            )
        ),

        // 4. PARALLEL DIP
        WorkoutExerciseGuide(
            id = "dip",
            name = "Parallel Dip",
            category = "Push",
            equipment = "Dip Bars / Bench",
            motionType = ExerciseMotionType.DIP,
            primaryMuscles = listOf(MuscleGroup.TRICEPS, MuscleGroup.CHEST),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.CORE),
            defaultSets = 3,
            defaultReps = 12,
            defaultWeightKg = 0.0,
            restSeconds = 75,
            formCue = "Lower slowly until elbows reach 90°, press firmly to full lockout.",
            variations = listOf(
                ExerciseVariation(
                    id = "dip_parallel",
                    label = "Parallel Bar",
                    fullName = "Parallel Bar Dips",
                    difficulty = "Intermediate",
                    cue = "Control 2s descent, keep shoulders depressed, lock out strong."
                ),
                ExerciseVariation(
                    id = "dip_chest",
                    label = "Chest Lean",
                    fullName = "Chest Dip",
                    difficulty = "Intermediate",
                    cue = "Lean torso 25° forward to load lower pectorals.",
                    angleModifier = 0.30f,
                    primaryOverride = listOf(MuscleGroup.CHEST, MuscleGroup.TRICEPS)
                ),
                ExerciseVariation(
                    id = "dip_weighted",
                    label = "Weighted",
                    fullName = "Weighted Dips",
                    difficulty = "Advanced",
                    cue = "Controlled depth with dip belt, explosive press to full lockout.",
                    angleModifier = 0.22f
                ),
                ExerciseVariation(
                    id = "dip_bench",
                    label = "Bench Dip",
                    fullName = "Bench Tricep Dip",
                    difficulty = "Beginner",
                    cue = "Hands behind you on sturdy bench for controlled bodyweight burn.",
                    angleModifier = -0.30f,
                    primaryOverride = listOf(MuscleGroup.TRICEPS)
                )
            )
        ),

        // 5. PULL-UP
        WorkoutExerciseGuide(
            id = "pull_up",
            name = "Pull-Up",
            category = "Pull",
            equipment = "Pull-Up Bar",
            motionType = ExerciseMotionType.PULL_UP,
            primaryMuscles = listOf(MuscleGroup.LATS, MuscleGroup.UPPER_BACK),
            secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.CORE),
            defaultSets = 4,
            defaultReps = 8,
            defaultWeightKg = 0.0,
            restSeconds = 90,
            formCue = "Depress shoulders first, pull elbows down toward ribs until chin clears bar.",
            variations = listOf(
                ExerciseVariation(
                    id = "pull_strict",
                    label = "Strict",
                    fullName = "Strict Pull-Up",
                    difficulty = "Intermediate",
                    cue = "Dead hang start, chest to bar, zero kipping."
                ),
                ExerciseVariation(
                    id = "pull_wide",
                    label = "Wide Grip",
                    fullName = "Wide-Grip Pull-Up",
                    difficulty = "Intermediate",
                    cue = "Overhand grip wider than shoulders for maximum lat width.",
                    stanceModifier = 0.35f
                ),
                ExerciseVariation(
                    id = "pull_chin",
                    label = "Chin-Up",
                    fullName = "Underhand Chin-Up",
                    difficulty = "Beginner",
                    cue = "Palms facing you at shoulder width for heavy bicep & lower-lat pull.",
                    stanceModifier = -0.30f,
                    primaryOverride = listOf(MuscleGroup.LATS, MuscleGroup.BICEPS)
                ),
                ExerciseVariation(
                    id = "pull_neutral",
                    label = "Neutral",
                    fullName = "Neutral-Grip Pull-Up",
                    difficulty = "Intermediate",
                    cue = "Palms facing each other for joint-friendly vertical pulling."
                ),
                ExerciseVariation(
                    id = "pull_weighted",
                    label = "Weighted",
                    fullName = "Weighted Pull-Up",
                    difficulty = "Advanced",
                    cue = "Full dead hang to sternum with strict core brace.",
                    angleModifier = 0.25f
                ),
                ExerciseVariation(
                    id = "pull_explosive",
                    label = "Explosive",
                    fullName = "Explosive Pull-Up",
                    difficulty = "Advanced",
                    cue = "Accelerate aggressively toward lower chest on every rep.",
                    angleModifier = 0.35f
                )
            )
        ),

        // 6. LAT PULLDOWN
        WorkoutExerciseGuide(
            id = "lat_pulldown",
            name = "Lat Pulldown",
            category = "Pull",
            equipment = "Cable Machine",
            motionType = ExerciseMotionType.PULL_UP,
            primaryMuscles = listOf(MuscleGroup.LATS, MuscleGroup.UPPER_BACK),
            secondaryMuscles = listOf(MuscleGroup.BICEPS),
            defaultSets = 4,
            defaultReps = 10,
            defaultWeightKg = 45.0,
            restSeconds = 75,
            formCue = "Tall chest, pull elbows down into ribs, control the stretch overhead.",
            variations = listOf(
                ExerciseVariation(
                    id = "pulldown_wide",
                    label = "Wide Grip",
                    fullName = "Lat Pulldown",
                    difficulty = "Beginner",
                    cue = "Drive elbows straight down toward hips, pause at upper chest.",
                    stanceModifier = 0.30f
                ),
                ExerciseVariation(
                    id = "pulldown_close",
                    label = "Close Neutral",
                    fullName = "Close-Grip Lat Pulldown",
                    difficulty = "Beginner",
                    cue = "V-bar grip pulled cleanly to sternum for lower-lat stretch.",
                    stanceModifier = -0.25f,
                    primaryOverride = listOf(MuscleGroup.LATS, MuscleGroup.BICEPS)
                ),
                ExerciseVariation(
                    id = "pulldown_straight_arm",
                    label = "Straight-Arm",
                    fullName = "Straight-Arm Pulldown",
                    difficulty = "Intermediate",
                    cue = "Hinge slightly, sweep bar to thighs with locked elbows to isolate lats.",
                    angleModifier = 0.25f,
                    primaryOverride = listOf(MuscleGroup.LATS)
                )
            )
        ),

        // 7. ROW
        WorkoutExerciseGuide(
            id = "bent_row",
            name = "Row",
            category = "Pull",
            equipment = "Barbell / Dumbbells / Cable / Bar",
            motionType = ExerciseMotionType.ROW,
            primaryMuscles = listOf(MuscleGroup.UPPER_BACK, MuscleGroup.LATS),
            secondaryMuscles = listOf(MuscleGroup.BICEPS, MuscleGroup.HAMSTRINGS),
            defaultSets = 4,
            defaultReps = 10,
            defaultWeightKg = 35.0,
            restSeconds = 90,
            formCue = "Flat braced spine, drive elbows back to hips and pause 1s at peak.",
            variations = listOf(
                ExerciseVariation(
                    id = "row_std",
                    label = "Barbell Row",
                    fullName = "Barbell Bent-Over Row",
                    difficulty = "Intermediate",
                    cue = "Pull bar cleanly to lower ribs without jerking torso."
                ),
                ExerciseVariation(
                    id = "row_single",
                    label = "Single-Arm DB",
                    fullName = "Single-Arm Dumbbell Row",
                    difficulty = "Beginner",
                    cue = "Support free hand on bench for full stretch and hip-ward pull.",
                    angleModifier = -0.20f
                ),
                ExerciseVariation(
                    id = "row_seated_cable",
                    label = "Seated Cable",
                    fullName = "Seated Cable Row",
                    difficulty = "Beginner",
                    cue = "Full scapular stretch forward, squeeze shoulder blades back cleanly.",
                    angleModifier = -0.28f
                ),
                ExerciseVariation(
                    id = "row_chest_supported",
                    label = "Chest-Supported",
                    fullName = "Chest-Supported Row",
                    difficulty = "Beginner",
                    cue = "Zero lower-back fatigue — pause 1s at peak upper-back contraction.",
                    angleModifier = -0.12f
                ),
                ExerciseVariation(
                    id = "row_pendlay",
                    label = "Pendlay",
                    fullName = "Pendlay Strict Row",
                    difficulty = "Advanced",
                    cue = "Torso parallel to floor, explosive pull from dead stop each rep.",
                    angleModifier = 0.35f
                ),
                ExerciseVariation(
                    id = "row_inverted",
                    label = "Inverted Row",
                    fullName = "Australian Inverted Row",
                    difficulty = "Beginner",
                    cue = "Rigid plank body under low bar, pull chest cleanly to bar.",
                    stanceModifier = -0.25f
                )
            )
        ),

        // 8. DEADLIFT & HIP HINGE
        WorkoutExerciseGuide(
            id = "deadlift",
            name = "Deadlift & Hinge",
            category = "Pull",
            equipment = "Barbell / Dumbbells",
            motionType = ExerciseMotionType.DEADLIFT,
            primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.GLUTES),
            secondaryMuscles = listOf(MuscleGroup.UPPER_BACK, MuscleGroup.CORE),
            defaultSets = 4,
            defaultReps = 8,
            defaultWeightKg = 60.0,
            restSeconds = 120,
            formCue = "Hinge hips back with neutral spine, keep load close, lock glutes at top.",
            variations = listOf(
                ExerciseVariation(
                    id = "dl_rdl",
                    label = "Romanian",
                    fullName = "Romanian Deadlift",
                    difficulty = "Intermediate",
                    cue = "Soft knees, push hips far back until deep hamstring stretch."
                ),
                ExerciseVariation(
                    id = "dl_conv",
                    label = "Conventional",
                    fullName = "Conventional Deadlift",
                    difficulty = "Advanced",
                    cue = "Pull slack out of bar, brace lats, drive floor away.",
                    angleModifier = 0.25f,
                    secondaryOverride = listOf(MuscleGroup.UPPER_BACK, MuscleGroup.QUADS)
                ),
                ExerciseVariation(
                    id = "dl_sumo",
                    label = "Sumo",
                    fullName = "Sumo Deadlift",
                    difficulty = "Intermediate",
                    cue = "Wide stance, upright chest, push knees outward.",
                    stanceModifier = 0.40f,
                    primaryOverride = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS)
                ),
                ExerciseVariation(
                    id = "dl_trap",
                    label = "Trap Bar",
                    fullName = "Trap Bar Deadlift",
                    difficulty = "Beginner",
                    cue = "Neutral handles and upright torso for joint-friendly heavy pulls.",
                    angleModifier = -0.18f,
                    primaryOverride = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES)
                ),
                ExerciseVariation(
                    id = "dl_hip_thrust",
                    label = "Hip Thrust",
                    fullName = "Barbell Hip Thrust",
                    difficulty = "Beginner",
                    cue = "Upper back on bench, pause 1s at full glute lockout without arching.",
                    angleModifier = -0.32f,
                    primaryOverride = listOf(MuscleGroup.GLUTES, MuscleGroup.HAMSTRINGS)
                )
            )
        ),

        // 9. SQUAT
        WorkoutExerciseGuide(
            id = "squat",
            name = "Squat",
            category = "Legs",
            equipment = "Barbell / Dumbbells / Bodyweight",
            motionType = ExerciseMotionType.SQUAT,
            primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CORE),
            defaultSets = 4,
            defaultReps = 10,
            defaultWeightKg = 40.0,
            restSeconds = 120,
            formCue = "Sit hips back & down until thighs pass parallel, drive through mid-foot.",
            variations = listOf(
                ExerciseVariation(
                    id = "squat_std",
                    label = "Back Squat",
                    fullName = "Barbell Back Squat",
                    difficulty = "Intermediate",
                    cue = "Chest tall, knees tracking toes, controlled 2s descent."
                ),
                ExerciseVariation(
                    id = "squat_front",
                    label = "Front Squat",
                    fullName = "Front Squat",
                    difficulty = "Advanced",
                    cue = "High elbows, upright torso, deep quad-dominant drive.",
                    angleModifier = -0.20f,
                    primaryOverride = listOf(MuscleGroup.QUADS, MuscleGroup.CORE)
                ),
                ExerciseVariation(
                    id = "squat_goblet",
                    label = "Goblet",
                    fullName = "Goblet Squat",
                    difficulty = "Beginner",
                    cue = "Hold dumbbell at chest for upright torso and deep quad drive.",
                    angleModifier = -0.25f
                ),
                ExerciseVariation(
                    id = "squat_pause",
                    label = "Pause Squat",
                    fullName = "Pause Squat",
                    difficulty = "Advanced",
                    cue = "Hold a strict 2-second braced pause at the bottom before driving up.",
                    angleModifier = 0.15f
                ),
                ExerciseVariation(
                    id = "squat_sumo",
                    label = "Sumo",
                    fullName = "Sumo Squat",
                    difficulty = "Intermediate",
                    cue = "Wide stance with toes out 30° to emphasize glutes and adductors.",
                    stanceModifier = 0.40f,
                    primaryOverride = listOf(MuscleGroup.GLUTES, MuscleGroup.QUADS)
                ),
                ExerciseVariation(
                    id = "squat_pistol",
                    label = "Pistol Squat",
                    fullName = "Assisted Pistol Squat",
                    difficulty = "Advanced",
                    cue = "Single-leg descent with slow eccentric and steady knee track.",
                    stanceModifier = -0.35f
                ),
                ExerciseVariation(
                    id = "squat_jump",
                    label = "Jump Squat",
                    fullName = "Jump Squat",
                    difficulty = "Intermediate",
                    cue = "Explode off the floor from bottom and land softly into next rep.",
                    angleModifier = 0.35f,
                    secondaryOverride = listOf(MuscleGroup.CALVES, MuscleGroup.CORE)
                )
            )
        ),

        // 10. SPLIT LUNGE
        WorkoutExerciseGuide(
            id = "lunge",
            name = "Split Lunge",
            category = "Legs",
            equipment = "Bodyweight / Dumbbells",
            motionType = ExerciseMotionType.LUNGE,
            primaryMuscles = listOf(MuscleGroup.QUADS, MuscleGroup.GLUTES),
            secondaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES),
            defaultSets = 3,
            defaultReps = 12,
            defaultWeightKg = 16.0,
            restSeconds = 75,
            formCue = "Drop back knee smoothly toward floor, keep front shin steady, drive up.",
            variations = listOf(
                ExerciseVariation(
                    id = "lunge_bulgarian",
                    label = "Bulgarian Split",
                    fullName = "Bulgarian Split Squat",
                    difficulty = "Advanced",
                    cue = "Rear foot elevated on bench for deep single-leg quad & glute growth.",
                    angleModifier = 0.35f
                ),
                ExerciseVariation(
                    id = "lunge_rev",
                    label = "Reverse",
                    fullName = "Reverse Lunge",
                    difficulty = "Beginner",
                    cue = "Step backward for knee-friendly balance and strong glute engagement."
                ),
                ExerciseVariation(
                    id = "lunge_walk",
                    label = "Walking",
                    fullName = "Walking Lunges",
                    difficulty = "Intermediate",
                    cue = "Continuous alternating forward strides under smooth tempo.",
                    stanceModifier = 0.25f
                ),
                ExerciseVariation(
                    id = "lunge_stepup",
                    label = "Step-Up",
                    fullName = "Weighted Step-Up",
                    difficulty = "Beginner",
                    cue = "Drive strictly through the elevated heel without pushing off rear foot.",
                    angleModifier = -0.22f
                )
            )
        ),

        // 11. HAMSTRINGS & CALVES
        WorkoutExerciseGuide(
            id = "leg_iso",
            name = "Hamstrings & Calves",
            category = "Legs",
            equipment = "Bodyweight / Machine / Dumbbells",
            motionType = ExerciseMotionType.LUNGE,
            primaryMuscles = listOf(MuscleGroup.HAMSTRINGS, MuscleGroup.CALVES),
            secondaryMuscles = listOf(MuscleGroup.GLUTES),
            defaultSets = 3,
            defaultReps = 12,
            defaultWeightKg = 0.0,
            restSeconds = 60,
            formCue = "Control every eccentric and hold peak contraction for a full second.",
            variations = listOf(
                ExerciseVariation(
                    id = "leg_nordic",
                    label = "Nordic Curl",
                    fullName = "Nordic Hamstring Curl",
                    difficulty = "Advanced",
                    cue = "Anchor ankles and lower torso slowly resisting gravity with hamstrings.",
                    angleModifier = 0.35f,
                    primaryOverride = listOf(MuscleGroup.HAMSTRINGS)
                ),
                ExerciseVariation(
                    id = "leg_lying_curl",
                    label = "Lying Leg Curl",
                    fullName = "Lying Leg Curl",
                    difficulty = "Beginner",
                    cue = "Keep hips pressed into pad and curl heels smoothly to glutes.",
                    angleModifier = -0.15f,
                    primaryOverride = listOf(MuscleGroup.HAMSTRINGS)
                ),
                ExerciseVariation(
                    id = "leg_calf_stand",
                    label = "Standing Calf",
                    fullName = "Standing Calf Raise",
                    difficulty = "Beginner",
                    cue = "Full stretch at bottom, pause 1s on toes at top contraction.",
                    stanceModifier = -0.20f,
                    primaryOverride = listOf(MuscleGroup.CALVES),
                    secondaryOverride = emptyList()
                ),
                ExerciseVariation(
                    id = "leg_calf_single",
                    label = "Single-Leg Calf",
                    fullName = "Single-Leg Calf Raise",
                    difficulty = "Intermediate",
                    cue = "Elevated forefoot on step for maximum ankle range and calf burn.",
                    stanceModifier = -0.35f,
                    primaryOverride = listOf(MuscleGroup.CALVES),
                    secondaryOverride = emptyList()
                )
            )
        ),

        // 12. CORE PLANK & ISOMETRIC HOLDS
        WorkoutExerciseGuide(
            id = "plank",
            name = "Core Plank & Holds",
            category = "Core",
            equipment = "Bodyweight",
            motionType = ExerciseMotionType.PLANK,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS, MuscleGroup.GLUTES),
            defaultSets = 3,
            defaultReps = 1,
            defaultWeightKg = 0.0,
            restSeconds = 60,
            formCue = "Tuck pelvis slightly, squeeze glutes & lats, breathe calmly under tension.",
            variations = listOf(
                ExerciseVariation(
                    id = "plank_forearm",
                    label = "Forearm",
                    fullName = "Forearm Plank",
                    difficulty = "Beginner",
                    cue = "Elbows stacked directly under shoulders, pull elbows toward toes.",
                    defaultHoldSeconds = 45
                ),
                ExerciseVariation(
                    id = "plank_weighted",
                    label = "Weighted",
                    fullName = "Weighted Plank",
                    difficulty = "Intermediate",
                    cue = "Brace 360° core with plate on upper back, zero hip sag.",
                    angleModifier = 0.15f,
                    defaultHoldSeconds = 45
                ),
                ExerciseVariation(
                    id = "plank_hollow",
                    label = "Hollow Hold",
                    fullName = "Hollow Body Hold",
                    difficulty = "Intermediate",
                    cue = "Press lower back firmly into floor with extended arms and legs.",
                    stanceModifier = 0.35f,
                    defaultHoldSeconds = 35
                ),
                ExerciseVariation(
                    id = "plank_lsit",
                    label = "L-Sit Tuck",
                    fullName = "L-Sit Tuck Hold",
                    difficulty = "Advanced",
                    cue = "Depress shoulders hard into floor or parallettes and lift hips clean.",
                    angleModifier = 0.35f,
                    defaultHoldSeconds = 25
                ),
                ExerciseVariation(
                    id = "plank_shoulder_tap",
                    label = "Shoulder Tap",
                    fullName = "Plank Shoulder Taps",
                    difficulty = "Intermediate",
                    cue = "High plank; alternate tapping opposite shoulder without swaying hips.",
                    angleModifier = 0.30f
                ),
                ExerciseVariation(
                    id = "plank_side",
                    label = "Side Plank",
                    fullName = "Side Plank Hold",
                    difficulty = "Beginner",
                    cue = "Stack hips and ribs cleanly in one straight lateral line.",
                    stanceModifier = -0.25f,
                    defaultHoldSeconds = 40
                )
            )
        ),

        // 13. HANGING CORE & CRUNCH
        WorkoutExerciseGuide(
            id = "hanging_core",
            name = "Hanging Core & Abs",
            category = "Core",
            equipment = "Pull-Up Bar / Cable / Floor",
            motionType = ExerciseMotionType.PULL_UP,
            primaryMuscles = listOf(MuscleGroup.CORE),
            secondaryMuscles = listOf(MuscleGroup.LATS, MuscleGroup.SHOULDERS),
            defaultSets = 3,
            defaultReps = 12,
            defaultWeightKg = 0.0,
            restSeconds = 60,
            formCue = "Curl pelvis upward with zero swinging momentum and slow lowering.",
            variations = listOf(
                ExerciseVariation(
                    id = "core_hanging_leg",
                    label = "Hanging Leg Raise",
                    fullName = "Hanging Leg Raise",
                    difficulty = "Intermediate",
                    cue = "Curl pelvis toward ribs at top, lower legs slowly without swinging.",
                    primaryOverride = listOf(MuscleGroup.CORE)
                ),
                ExerciseVariation(
                    id = "core_dragon_flag",
                    label = "Dragon Flag Tuck",
                    fullName = "Dragon Flag Tuck",
                    difficulty = "Advanced",
                    cue = "Keep ribcage tucked and lower torso as one solid rigid lever.",
                    angleModifier = 0.35f,
                    primaryOverride = listOf(MuscleGroup.CORE)
                ),
                ExerciseVariation(
                    id = "core_cable_crunch",
                    label = "Cable Crunch",
                    fullName = "Cable Crunch",
                    difficulty = "Beginner",
                    cue = "Keep hips stationary and flex spine smoothly toward knees.",
                    angleModifier = -0.20f,
                    primaryOverride = listOf(MuscleGroup.CORE)
                ),
                ExerciseVariation(
                    id = "core_ab_wheel",
                    label = "Ab Wheel",
                    fullName = "Ab Wheel Rollout",
                    difficulty = "Advanced",
                    cue = "Posterior pelvic tilt throughout — extend only as far as ribs stay tucked.",
                    angleModifier = 0.25f,
                    primaryOverride = listOf(MuscleGroup.CORE)
                )
            )
        ),

        // 14. BICEP CURL
        WorkoutExerciseGuide(
            id = "bicep_curl",
            name = "Bicep Curl",
            category = "Arms",
            equipment = "Dumbbells / Barbell / EZ-Bar",
            motionType = ExerciseMotionType.CURL,
            primaryMuscles = listOf(MuscleGroup.BICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
            defaultSets = 3,
            defaultReps = 12,
            defaultWeightKg = 12.0,
            restSeconds = 60,
            formCue = "Pin elbows to ribs, curl smoothly without swinging torso, lower 3 seconds.",
            variations = listOf(
                ExerciseVariation(
                    id = "curl_std",
                    label = "Dumbbell Curl",
                    fullName = "Dumbbell Bicep Curl",
                    difficulty = "Beginner",
                    cue = "Turn pinky slightly up at the top for maximum bicep peak."
                ),
                ExerciseVariation(
                    id = "curl_hammer",
                    label = "Hammer",
                    fullName = "Hammer Curl",
                    difficulty = "Beginner",
                    cue = "Thumbs facing up to build brachialis and thick forearms.",
                    stanceModifier = 0.25f
                ),
                ExerciseVariation(
                    id = "curl_incline",
                    label = "Incline DB",
                    fullName = "Incline Dumbbell Curl",
                    difficulty = "Intermediate",
                    cue = "Elbows behind torso on 45° bench for deep long-head stretch.",
                    angleModifier = 0.30f
                ),
                ExerciseVariation(
                    id = "curl_barbell",
                    label = "Barbell",
                    fullName = "Barbell Bicep Curl",
                    difficulty = "Intermediate",
                    cue = "Zero shoulder swing, strict lockout to full top squeeze.",
                    stanceModifier = -0.15f
                ),
                ExerciseVariation(
                    id = "curl_ez",
                    label = "EZ-Bar",
                    fullName = "EZ-Bar Bicep Curl",
                    difficulty = "Beginner",
                    cue = "Angled grip relieves wrist stress with full extension at bottom.",
                    angleModifier = -0.15f
                )
            )
        ),

        // 15. TRICEP ISOLATION
        WorkoutExerciseGuide(
            id = "tricep_iso",
            name = "Tricep Extension",
            category = "Arms",
            equipment = "Cable / Dumbbells / Bodyweight",
            motionType = ExerciseMotionType.DIP,
            primaryMuscles = listOf(MuscleGroup.TRICEPS),
            secondaryMuscles = listOf(MuscleGroup.SHOULDERS),
            defaultSets = 3,
            defaultReps = 12,
            defaultWeightKg = 15.0,
            restSeconds = 60,
            formCue = "Lock upper arms in place and extend cleanly through the elbow joint.",
            variations = listOf(
                ExerciseVariation(
                    id = "tri_pushdown",
                    label = "Rope Pushdown",
                    fullName = "Rope Tricep Pushdown",
                    difficulty = "Beginner",
                    cue = "Pin elbows to ribs and flare rope apart at bottom lockout.",
                    angleModifier = -0.20f,
                    primaryOverride = listOf(MuscleGroup.TRICEPS)
                ),
                ExerciseVariation(
                    id = "tri_overhead",
                    label = "Overhead Ext",
                    fullName = "Overhead Tricep Extension",
                    difficulty = "Beginner",
                    cue = "Deep long-head stretch behind head, smooth vertical lockout.",
                    angleModifier = 0.25f,
                    primaryOverride = listOf(MuscleGroup.TRICEPS)
                ),
                ExerciseVariation(
                    id = "tri_skull",
                    label = "Skull Crusher",
                    fullName = "Skull Crusher",
                    difficulty = "Intermediate",
                    cue = "Lower EZ-bar slightly behind forehead for continuous tricep tension.",
                    angleModifier = 0.15f,
                    primaryOverride = listOf(MuscleGroup.TRICEPS)
                ),
                ExerciseVariation(
                    id = "tri_bw",
                    label = "Bodyweight Ext",
                    fullName = "Bodyweight Tricep Extension",
                    difficulty = "Intermediate",
                    cue = "Hands on low bar or bench, bend elbows to dip forehead cleanly under.",
                    angleModifier = -0.30f,
                    primaryOverride = listOf(MuscleGroup.TRICEPS)
                )
            )
        ),

        // 16. LATERAL & REAR DELTS
        WorkoutExerciseGuide(
            id = "lateral_raise",
            name = "Lateral & Rear Delts",
            category = "Arms",
            equipment = "Dumbbells / Cables",
            motionType = ExerciseMotionType.LATERAL_RAISE,
            primaryMuscles = listOf(MuscleGroup.SHOULDERS),
            secondaryMuscles = listOf(MuscleGroup.UPPER_BACK, MuscleGroup.CORE),
            defaultSets = 4,
            defaultReps = 15,
            defaultWeightKg = 8.0,
            restSeconds = 45,
            formCue = "Lead with elbows in a slight forward arc to shoulder height, pause, lower.",
            variations = listOf(
                ExerciseVariation(
                    id = "lat_std",
                    label = "Dumbbell Lateral",
                    fullName = "Dumbbell Lateral Raise",
                    difficulty = "Beginner",
                    cue = "Keep traps relaxed and sweep weights outward, not upward."
                ),
                ExerciseVariation(
                    id = "lat_cable",
                    label = "Cable Lateral",
                    fullName = "Cable Lateral Raise",
                    difficulty = "Intermediate",
                    cue = "Constant tension across the entire side-delt arc from bottom to top.",
                    angleModifier = -0.18f
                ),
                ExerciseVariation(
                    id = "lat_rear",
                    label = "Rear Delt Fly",
                    fullName = "Bent-Over Rear Delt Fly",
                    difficulty = "Intermediate",
                    cue = "Hinge forward 45° and open arms wide to sculpt posterior shoulders.",
                    angleModifier = 0.40f,
                    primaryOverride = listOf(MuscleGroup.SHOULDERS, MuscleGroup.UPPER_BACK)
                ),
                ExerciseVariation(
                    id = "lat_face_pull",
                    label = "Face Pull",
                    fullName = "Face Pull",
                    difficulty = "Beginner",
                    cue = "Pull rope toward forehead with high elbows and external rotation.",
                    angleModifier = 0.25f,
                    primaryOverride = listOf(MuscleGroup.SHOULDERS, MuscleGroup.UPPER_BACK)
                )
            )
        )
    )

    private fun normalize(name: String): String =
        name.trim().lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    /**
     * Resolves ANY exercise name to its exact matching guide + variation in the Exercise Library
     * so workout names, animations, cues, and muscle maps stay 100% aligned across Train.
     */
    fun resolveMatch(exerciseName: String): ExerciseMatch {
        val target = normalize(exerciseName)

        // 1. Exact variation fullName match
        EXERCISES.forEach { guide ->
            guide.variations.firstOrNull { normalize(it.fullName) == target }?.let { match ->
                return ExerciseMatch(guide, match, exactMatch = true)
            }
        }

        // 2. Partial containment against variation fullName or label
        EXERCISES.forEach { guide ->
            guide.variations.firstOrNull { v ->
                val vFull = normalize(v.fullName)
                target.isNotEmpty() && (vFull in target || target in vFull)
            }?.let { match ->
                return ExerciseMatch(guide, match, exactMatch = true)
            }
        }

        // 3. Smart keyword matching to BOTH the right guide AND the closest variation
        fun pick(guideId: String, varId: String? = null): ExerciseMatch {
            val g = EXERCISES.first { it.id == guideId }
            val v = varId?.let { id -> g.variations.firstOrNull { it.id == id } } ?: g.variations.first()
            return ExerciseMatch(g, v, exactMatch = false)
        }

        return when {
            "face pull" in target -> pick("lateral_raise", "lat_face_pull")
            "rear delt" in target || "pec deck" in target -> pick("lateral_raise", "lat_rear")
            "cable lateral" in target -> pick("lateral_raise", "lat_cable")
            "lateral" in target || "delt" in target || "shrug" in target -> pick("lateral_raise", "lat_std")

            "pushdown" in target || "pressdown" in target -> pick("tricep_iso", "tri_pushdown")
            "overhead tricep" in target || "tricep extension" in target && "bodyweight" !in target -> pick("tricep_iso", "tri_overhead")
            "skull" in target -> pick("tricep_iso", "tri_skull")
            "bodyweight tricep" in target -> pick("tricep_iso", "tri_bw")

            "cable chest fly" in target || "chest fly" in target || "fly" in target -> pick("bench_press", "bench_cable_fly")
            "incline" in target && ("press" in target || "bench" in target) -> pick("bench_press", "bench_incline_db")
            "close grip" in target -> pick("bench_press", "bench_close_grip")
            "floor" in target && "press" in target -> pick("bench_press", "bench_floor")
            "dumbbell" in target && ("press" in target || "chest" in target) && "shoulder" !in target -> pick("bench_press", "bench_flat_db")
            "bench" in target || "chest press" in target -> pick("bench_press", "bench_barbell")

            "pike" in target || "handstand" in target -> pick("overhead_press", "ohp_pike")
            "arnold" in target -> pick("overhead_press", "ohp_arnold")
            "landmine" in target -> pick("overhead_press", "ohp_landmine")
            "push press" in target -> pick("overhead_press", "ohp_push")
            "seated" in target && ("shoulder" in target || "press" in target) -> pick("overhead_press", "ohp_seated_db")
            "overhead" in target || "shoulder press" in target || "military" in target -> pick("overhead_press", "ohp_std")

            "diamond" in target -> pick("push_up", "push_diamond")
            "archer" in target -> pick("push_up", "push_archer")
            "pseudo" in target || "planche" in target -> pick("push_up", "push_pseudo")
            "decline" in target && "push" in target -> pick("push_up", "push_decline")
            "incline" in target && "push" in target -> pick("push_up", "push_incline")
            "push" in target -> pick("push_up", "push_std")

            "bench dip" in target -> pick("dip", "dip_bench")
            "weighted dip" in target -> pick("dip", "dip_weighted")
            "chest dip" in target -> pick("dip", "dip_chest")
            "dip" in target -> pick("dip", "dip_parallel")

            "pulldown" in target && "straight" in target -> pick("lat_pulldown", "pulldown_straight_arm")
            "pulldown" in target && "close" in target -> pick("lat_pulldown", "pulldown_close")
            "pulldown" in target -> pick("lat_pulldown", "pulldown_wide")

            "chin" in target -> pick("pull_up", "pull_chin")
            "wide" in target && "pull" in target -> pick("pull_up", "pull_wide")
            "neutral" in target && "pull" in target -> pick("pull_up", "pull_neutral")
            "weighted" in target && "pull" in target -> pick("pull_up", "pull_weighted")
            "explosive" in target && "pull" in target -> pick("pull_up", "pull_explosive")
            "pull up" in target || "pullup" in target -> pick("pull_up", "pull_strict")

            "inverted" in target || "australian" in target -> pick("bent_row", "row_inverted")
            "pendlay" in target -> pick("bent_row", "row_pendlay")
            "chest supported" in target -> pick("bent_row", "row_chest_supported")
            "cable row" in target || "seated" in target && "row" in target -> pick("bent_row", "row_seated_cable")
            "single arm" in target && "row" in target -> pick("bent_row", "row_single")
            "row" in target -> pick("bent_row", "row_std")

            "hip thrust" in target || "glute bridge" in target -> pick("deadlift", "dl_hip_thrust")
            "trap bar" in target -> pick("deadlift", "dl_trap")
            "sumo" in target && "deadlift" in target -> pick("deadlift", "dl_sumo")
            "romanian" in target || "rdl" in target -> pick("deadlift", "dl_rdl")
            "deadlift" in target || "hinge" in target || "swing" in target -> pick("deadlift", "dl_conv")

            "bulgarian" in target || "split squat" in target -> pick("lunge", "lunge_bulgarian")
            "reverse lunge" in target -> pick("lunge", "lunge_rev")
            "walking lunge" in target -> pick("lunge", "lunge_walk")
            "step up" in target -> pick("lunge", "lunge_stepup")
            "lunge" in target -> pick("lunge", "lunge_rev")

            "nordic" in target -> pick("leg_iso", "leg_nordic")
            "leg curl" in target || "hamstring" in target -> pick("leg_iso", "leg_lying_curl")
            "single leg calf" in target -> pick("leg_iso", "leg_calf_single")
            "calf" in target -> pick("leg_iso", "leg_calf_stand")

            "pistol" in target -> pick("squat", "squat_pistol")
            "front squat" in target -> pick("squat", "squat_front")
            "goblet" in target -> pick("squat", "squat_goblet")
            "pause squat" in target || "box squat" in target -> pick("squat", "squat_pause")
            "sumo squat" in target -> pick("squat", "squat_sumo")
            "jump squat" in target -> pick("squat", "squat_jump")
            "squat" in target || "leg press" in target || "quad" in target -> pick("squat", "squat_std")

            "dragon flag" in target -> pick("hanging_core", "core_dragon_flag")
            "cable crunch" in target || "crunch" in target -> pick("hanging_core", "core_cable_crunch")
            "ab wheel" in target || "rollout" in target -> pick("hanging_core", "core_ab_wheel")
            "hanging" in target || "leg raise" in target || "v up" in target -> pick("hanging_core", "core_hanging_leg")

            "l sit" in target -> pick("plank", "plank_lsit")
            "hollow" in target -> pick("plank", "plank_hollow")
            "side plank" in target -> pick("plank", "plank_side")
            "shoulder tap" in target -> pick("plank", "plank_shoulder_tap")
            "weighted plank" in target -> pick("plank", "plank_weighted")
            "plank" in target || "carry" in target || "core" in target -> pick("plank", "plank_forearm")

            "hammer" in target -> pick("bicep_curl", "curl_hammer")
            "incline" in target && "curl" in target -> pick("bicep_curl", "curl_incline")
            "ez" in target && "curl" in target -> pick("bicep_curl", "curl_ez")
            "barbell" in target && "curl" in target -> pick("bicep_curl", "curl_barbell")
            "curl" in target || "bicep" in target -> pick("bicep_curl", "curl_std")

            else -> ExerciseMatch(EXERCISES.first(), EXERCISES.first().variations.first(), exactMatch = false)
        }
    }

    /** Resolves ANY custom or AI-generated exercise name to its closest animated guide & muscle map. */
    fun resolveGuideForName(exerciseName: String): WorkoutExerciseGuide = resolveMatch(exerciseName).guide

    /** Canonical variation names for AI prompts so generated sessions match the Exercise Library 1:1. */
    fun canonicalVariationNames(): List<String> = EXERCISES.flatMap { g -> g.variations.map { it.fullName } }

    fun totalVariationCount(): Int = EXERCISES.sumOf { it.variations.size }
}

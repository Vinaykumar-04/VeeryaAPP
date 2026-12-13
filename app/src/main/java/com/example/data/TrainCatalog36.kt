package com.example.data

enum class TrainMuscleFilter(val label: String, val prefersBackView: Boolean) {
    ALL("All", false),
    CHEST("Chest", false),
    BACK("Back", true),
    SHOULDERS("Shoulders", false),
    ARMS("Arms", false),
    CORE("Core", false),
    LEGS("Legs", false)
}

enum class AnatomicalMuscle(
    val label: String,
    val filterGroup: TrainMuscleFilter,
    val isPosterior: Boolean
) {
    UPPER_CHEST("Upper Chest", TrainMuscleFilter.CHEST, false),
    MID_CHEST("Mid Chest", TrainMuscleFilter.CHEST, false),
    FRONT_DELT("Front Delts", TrainMuscleFilter.SHOULDERS, false),
    SIDE_DELT("Side Delts", TrainMuscleFilter.SHOULDERS, false),
    REAR_DELT("Rear Delts", TrainMuscleFilter.SHOULDERS, true),
    TRAPS("Traps", TrainMuscleFilter.BACK, true),
    LATS("Lats", TrainMuscleFilter.BACK, true),
    BICEPS("Biceps", TrainMuscleFilter.ARMS, false),
    TRICEPS("Triceps", TrainMuscleFilter.ARMS, true),
    FOREARMS("Forearms", TrainMuscleFilter.ARMS, false),
    ABS("Abs", TrainMuscleFilter.CORE, false),
    OBLIQUES("Obliques", TrainMuscleFilter.CORE, false),
    QUADS("Quads", TrainMuscleFilter.LEGS, false),
    HAMSTRINGS("Hamstrings", TrainMuscleFilter.LEGS, true),
    GLUTES("Glutes", TrainMuscleFilter.LEGS, true),
    CALVES("Calves", TrainMuscleFilter.LEGS, true)
}

data class CuratedExercise(
    val id: String,
    val name: String,
    val filterGroup: TrainMuscleFilter,
    val primaryMuscle: AnatomicalMuscle,
    val secondaryMuscles: List<AnatomicalMuscle>,
    val isCompound: Boolean,
    val metValue: Double,
    val equipment: String,
    val defaultSets: Int = 4,
    val minReps: Int = 6,
    val maxReps: Int = 10,
    val defaultWeightKg: Double = 20.0,
    val restSeconds: Int = 90,
    val formCues: List<String>,
    val variations: List<String>
) {
    val repRangeLabel: String get() = "$minReps-$maxReps"
}

/**
 * Curated offline library: 6 core compound & isolation movements per muscle group (36 total).
 * Each exercise includes distinct anatomical targets, MET burn rate, compound/isolation flag,
 * same-muscle biomechanical variations, and 3-step form cues.
 */
object TrainCatalog36 {

    val ALL: List<CuratedExercise> = listOf(
        // ═══════════════════════ CHEST (6) ═══════════════════════
        CuratedExercise(
            id = "chest_barbell_bench",
            name = "Barbell Bench Press",
            filterGroup = TrainMuscleFilter.CHEST,
            primaryMuscle = AnatomicalMuscle.MID_CHEST,
            secondaryMuscles = listOf(AnatomicalMuscle.FRONT_DELT, AnatomicalMuscle.TRICEPS),
            isCompound = true,
            metValue = 6.0,
            equipment = "Barbell",
            defaultSets = 4,
            minReps = 6,
            maxReps = 8,
            defaultWeightKg = 60.0,
            formCues = listOf(
                "Pinch shoulder blades into the bench and plant feet firmly.",
                "Lower bar with control to mid-sternum with elbows at ~45°.",
                "Drive feet into the floor and press smoothly to full lockout."
            ),
            variations = listOf("Dumbbell Flat Press", "Pause Barbell Bench", "Floor Press", "Smith Machine Flat Press")
        ),
        CuratedExercise(
            id = "chest_incline_db_press",
            name = "Incline Dumbbell Press",
            filterGroup = TrainMuscleFilter.CHEST,
            primaryMuscle = AnatomicalMuscle.UPPER_CHEST,
            secondaryMuscles = listOf(AnatomicalMuscle.FRONT_DELT, AnatomicalMuscle.TRICEPS),
            isCompound = true,
            metValue = 5.8,
            equipment = "Dumbbells",
            defaultSets = 4,
            minReps = 8,
            maxReps = 12,
            defaultWeightKg = 24.0,
            formCues = listOf(
                "Set bench to 30° incline to bias upper clavicular fibers.",
                "Lower dumbbells deep beside upper chest with stacked wrists.",
                "Press upward in a slight arc without clanking bells at top."
            ),
            variations = listOf("Incline Barbell Press", "Low-Incline Smith Press", "Incline Machine Press", "Decline Push-Ups")
        ),
        CuratedExercise(
            id = "chest_weighted_dips",
            name = "Chest Dips",
            filterGroup = TrainMuscleFilter.CHEST,
            primaryMuscle = AnatomicalMuscle.MID_CHEST,
            secondaryMuscles = listOf(AnatomicalMuscle.TRICEPS, AnatomicalMuscle.FRONT_DELT),
            isCompound = true,
            metValue = 6.2,
            equipment = "Dip Bars",
            defaultSets = 3,
            minReps = 8,
            maxReps = 12,
            defaultWeightKg = 10.0,
            formCues = listOf(
                "Lean torso forward ~25° and flare elbows slightly.",
                "Descend slowly until shoulders dip just below elbows.",
                "Push through palms to lockout while keeping chest proud."
            ),
            variations = listOf("Weighted Ring Dips", "Assisted Chest Dips", "Decline Dumbbell Press", "Deficit Push-Ups")
        ),
        CuratedExercise(
            id = "chest_cable_fly",
            name = "High-to-Low Cable Fly",
            filterGroup = TrainMuscleFilter.CHEST,
            primaryMuscle = AnatomicalMuscle.MID_CHEST,
            secondaryMuscles = listOf(AnatomicalMuscle.FRONT_DELT),
            isCompound = false,
            metValue = 4.2,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 15.0,
            formCues = listOf(
                "Step forward into a staggered stance with soft locked elbows.",
                "Sweep handles down and across until wrists nearly touch.",
                "Control the eccentric back to a deep pec stretch."
            ),
            variations = listOf("Seated Pec Deck Fly", "Mid-Height Cable Fly", "Flat Dumbbell Fly", "Single-Arm Cable Fly")
        ),
        CuratedExercise(
            id = "chest_low_to_high_fly",
            name = "Low-to-High Cable Fly",
            filterGroup = TrainMuscleFilter.CHEST,
            primaryMuscle = AnatomicalMuscle.UPPER_CHEST,
            secondaryMuscles = listOf(AnatomicalMuscle.FRONT_DELT),
            isCompound = false,
            metValue = 4.2,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 12.5,
            formCues = listOf(
                "Set pulleys at bottom notch and keep chest lifted tall.",
                "Scoop hands upward toward collarbone height with palms up.",
                "Squeeze upper chest hard for 1 second at peak contraction."
            ),
            variations = listOf("Incline Dumbbell Fly", "Svend Plate Press", "Incline Cable Fly", "Landmine Chest Press")
        ),
        CuratedExercise(
            id = "chest_weighted_pushup",
            name = "Tempo Deficit Push-Up",
            filterGroup = TrainMuscleFilter.CHEST,
            primaryMuscle = AnatomicalMuscle.MID_CHEST,
            secondaryMuscles = listOf(AnatomicalMuscle.TRICEPS, AnatomicalMuscle.ABS),
            isCompound = true,
            metValue = 5.5,
            equipment = "Bodyweight",
            defaultSets = 3,
            minReps = 10,
            maxReps = 15,
            defaultWeightKg = 0.0,
            formCues = listOf(
                "Brace glutes and core to form a rigid straight plank.",
                "Lower chest deep between handles on a 3-second tempo.",
                "Drive explosively upward while protracting shoulders at top."
            ),
            variations = listOf("Weighted Push-Up", "Ring Push-Up", "Archer Push-Up", "Diamond Push-Up")
        ),

        // ═══════════════════════ BACK (6) ═══════════════════════
        CuratedExercise(
            id = "back_weighted_pullup",
            name = "Pull-Ups",
            filterGroup = TrainMuscleFilter.BACK,
            primaryMuscle = AnatomicalMuscle.LATS,
            secondaryMuscles = listOf(AnatomicalMuscle.BICEPS, AnatomicalMuscle.REAR_DELT, AnatomicalMuscle.FOREARMS),
            isCompound = true,
            metValue = 6.5,
            equipment = "Pull-Up Bar",
            defaultSets = 4,
            minReps = 6,
            maxReps = 10,
            defaultWeightKg = 0.0,
            formCues = listOf(
                "Start from a full dead hang with shoulders depressed.",
                "Drive elbows down toward ribs until chin clears the bar.",
                "Lower under full 2-second control to stretch the lats."
            ),
            variations = listOf("Weighted Pull-Up", "Neutral-Grip Pull-Up", "Chin-Up", "Wide-Grip Lat Pulldown")
        ),
        CuratedExercise(
            id = "back_barbell_row",
            name = "Barbell Bent-Over Row",
            filterGroup = TrainMuscleFilter.BACK,
            primaryMuscle = AnatomicalMuscle.TRAPS,
            secondaryMuscles = listOf(AnatomicalMuscle.LATS, AnatomicalMuscle.REAR_DELT, AnatomicalMuscle.BICEPS),
            isCompound = true,
            metValue = 6.2,
            equipment = "Barbell",
            defaultSets = 4,
            minReps = 6,
            maxReps = 10,
            defaultWeightKg = 60.0,
            formCues = listOf(
                "Hinge hips to ~45° with a flat braced spine.",
                "Pull bar forcefully toward lower ribcage leading with elbows.",
                "Pause briefly at torso before lowering smoothly."
            ),
            variations = listOf("Pendlay Row", "T-Bar Row", "Chest-Supported Row", "Meadows Row")
        ),
        CuratedExercise(
            id = "back_lat_pulldown",
            name = "Lat Pulldown",
            filterGroup = TrainMuscleFilter.BACK,
            primaryMuscle = AnatomicalMuscle.LATS,
            secondaryMuscles = listOf(AnatomicalMuscle.BICEPS, AnatomicalMuscle.FOREARMS),
            isCompound = true,
            metValue = 5.0,
            equipment = "Cable",
            defaultSets = 4,
            minReps = 8,
            maxReps = 12,
            defaultWeightKg = 50.0,
            formCues = listOf(
                "Lock knees securely under pad and lean back ~15°.",
                "Pull bar smoothly to upper chest driving elbows down.",
                "Allow shoulders to elevate at top for a full lat stretch."
            ),
            variations = listOf("Close-Grip V-Bar Pulldown", "Single-Arm Lat Pulldown", "Reverse-Grip Pulldown", "Kneeling Cable Pulldown")
        ),
        CuratedExercise(
            id = "back_seated_cable_row",
            name = "Seated Cable Row",
            filterGroup = TrainMuscleFilter.BACK,
            primaryMuscle = AnatomicalMuscle.TRAPS,
            secondaryMuscles = listOf(AnatomicalMuscle.LATS, AnatomicalMuscle.REAR_DELT, AnatomicalMuscle.BICEPS),
            isCompound = true,
            metValue = 5.2,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 10,
            maxReps = 12,
            defaultWeightKg = 50.0,
            formCues = listOf(
                "Sit tall with knees slightly bent and chest upright.",
                "Row handle into navel while squeezing shoulder blades together.",
                "Let scapulae glide forward cleanly on the eccentric."
            ),
            variations = listOf("Wide-Grip Cable Row", "Single-Arm Dumbbell Row", "Machine Chest-Supported Row", "Inverted Bodyweight Row")
        ),
        CuratedExercise(
            id = "back_straight_arm_pulldown",
            name = "Straight-Arm Pulldown",
            filterGroup = TrainMuscleFilter.BACK,
            primaryMuscle = AnatomicalMuscle.LATS,
            secondaryMuscles = listOf(AnatomicalMuscle.TRICEPS, AnatomicalMuscle.ABS),
            isCompound = false,
            metValue = 4.2,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 22.5,
            formCues = listOf(
                "Hinge slightly at hips with arms extended overhead.",
                "Sweep bar down in an arc to thighs using pure lat power.",
                "Hold peak squeeze at thighs without bending elbows."
            ),
            variations = listOf("Dumbbell Pullover", "Rope Lat Prayer", "Banded Lat Pulldown", "Single-Arm Cable Pullover")
        ),
        CuratedExercise(
            id = "back_db_shrug",
            name = "Dumbbell Trap Shrug",
            filterGroup = TrainMuscleFilter.BACK,
            primaryMuscle = AnatomicalMuscle.TRAPS,
            secondaryMuscles = listOf(AnatomicalMuscle.FOREARMS),
            isCompound = false,
            metValue = 4.0,
            equipment = "Dumbbells",
            defaultSets = 3,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 30.0,
            formCues = listOf(
                "Hold dumbbells at sides with slight forward torso lean.",
                "Elevate shoulders straight up toward ears without rolling.",
                "Pause 1 full second at top before lowering completely."
            ),
            variations = listOf("Barbell Power Shrug", "Trap-Bar Shrug", "Cable Shrug", "Kelso Incline Shrug")
        ),

        // ═══════════════════════ SHOULDERS (6) ═══════════════════════
        CuratedExercise(
            id = "sh_overhead_press",
            name = "Overhead Barbell Press",
            filterGroup = TrainMuscleFilter.SHOULDERS,
            primaryMuscle = AnatomicalMuscle.FRONT_DELT,
            secondaryMuscles = listOf(AnatomicalMuscle.SIDE_DELT, AnatomicalMuscle.TRICEPS, AnatomicalMuscle.ABS),
            isCompound = true,
            metValue = 6.0,
            equipment = "Barbell",
            defaultSets = 4,
            minReps = 6,
            maxReps = 8,
            defaultWeightKg = 40.0,
            formCues = listOf(
                "Grip just outside shoulders, brace glutes and ribs down.",
                "Press bar straight overhead clearing chin, then push head through.",
                "Lower bar smoothly to upper clavicles under control."
            ),
            variations = listOf("Seated Dumbbell Shoulder Press", "Arnold Press", "Push Press", "Pike Push-Up")
        ),
        CuratedExercise(
            id = "sh_seated_db_press",
            name = "Seated Dumbbell Press",
            filterGroup = TrainMuscleFilter.SHOULDERS,
            primaryMuscle = AnatomicalMuscle.FRONT_DELT,
            secondaryMuscles = listOf(AnatomicalMuscle.SIDE_DELT, AnatomicalMuscle.TRICEPS),
            isCompound = true,
            metValue = 5.5,
            equipment = "Dumbbells",
            defaultSets = 4,
            minReps = 8,
            maxReps = 12,
            defaultWeightKg = 20.0,
            formCues = listOf(
                "Set backrest slightly shy of vertical (~80°) for clean scapular path.",
                "Keep elbows angled ~30° forward in the scapular plane.",
                "Press smoothly overhead and control the descent to ear level."
            ),
            variations = listOf("Machine Shoulder Press", "Standing Single-Arm DB Press", "Landmine Press", "Arnold Press")
        ),
        CuratedExercise(
            id = "sh_lateral_raise",
            name = "Dumbbell Lateral Raise",
            filterGroup = TrainMuscleFilter.SHOULDERS,
            primaryMuscle = AnatomicalMuscle.SIDE_DELT,
            secondaryMuscles = listOf(AnatomicalMuscle.TRAPS),
            isCompound = false,
            metValue = 4.0,
            equipment = "Dumbbells",
            defaultSets = 4,
            minReps = 12,
            maxReps = 16,
            defaultWeightKg = 10.0,
            formCues = listOf(
                "Stand tall with slight elbow bend and neutral wrists.",
                "Raise bells out to shoulder height slightly ahead of torso.",
                "Control the lowering phase without swinging the hips."
            ),
            variations = listOf("Behind-the-Back Cable Lateral", "Seated Strict Lateral Raise", "Machine Lateral Raise", "Leaning Single-Arm Lateral")
        ),
        CuratedExercise(
            id = "sh_cable_lateral_raise",
            name = "Cable Lateral Raise",
            filterGroup = TrainMuscleFilter.SHOULDERS,
            primaryMuscle = AnatomicalMuscle.SIDE_DELT,
            secondaryMuscles = listOf(AnatomicalMuscle.TRAPS),
            isCompound = false,
            metValue = 4.0,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 12,
            maxReps = 16,
            defaultWeightKg = 7.5,
            formCues = listOf(
                "Set pulley at wrist height for maximum bottom tension.",
                "Sweep arm smoothly out to shoulder height leading with elbow.",
                "Pause briefly at top and resist cable tension back across."
            ),
            variations = listOf("Cross-Body Dual Cable Raise", "Dumbbell Egyptian Raise", "Banded Lateral Raise", "Y-Raise")
        ),
        CuratedExercise(
            id = "sh_face_pull",
            name = "Cable Face Pull",
            filterGroup = TrainMuscleFilter.SHOULDERS,
            primaryMuscle = AnatomicalMuscle.REAR_DELT,
            secondaryMuscles = listOf(AnatomicalMuscle.TRAPS),
            isCompound = false,
            metValue = 4.2,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 17.5,
            formCues = listOf(
                "Grip rope with thumbs pointing back toward your face.",
                "Pull toward forehead while externally rotating forearms.",
                "Hold the double-biceps finish for 1 second every rep."
            ),
            variations = listOf("Reverse Pec Deck", "Rear Delt Cable Fly", "Incline Dumbbell Rear Fly", "Band Pull-Apart")
        ),
        CuratedExercise(
            id = "sh_reverse_pec_deck",
            name = "Reverse Pec Deck Fly",
            filterGroup = TrainMuscleFilter.SHOULDERS,
            primaryMuscle = AnatomicalMuscle.REAR_DELT,
            secondaryMuscles = listOf(AnatomicalMuscle.TRAPS),
            isCompound = false,
            metValue = 4.0,
            equipment = "Machine",
            defaultSets = 3,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 25.0,
            formCues = listOf(
                "Press chest gently into pad and reach arms forward.",
                "Sweep handles wide rather than pinching traps together.",
                "Lower slowly to keep constant load on posterior delts."
            ),
            variations = listOf("Bent-Over Dumbbell Rear Fly", "Cable Rear Delt Cross", "Prone Incline Y-T Raise", "Face Pull")
        ),

        // ═══════════════════════ ARMS (6) ═══════════════════════
        CuratedExercise(
            id = "arms_ez_bar_curl",
            name = "EZ-Bar Bicep Curl",
            filterGroup = TrainMuscleFilter.ARMS,
            primaryMuscle = AnatomicalMuscle.BICEPS,
            secondaryMuscles = listOf(AnatomicalMuscle.FOREARMS),
            isCompound = false,
            metValue = 4.2,
            equipment = "EZ-Bar",
            defaultSets = 4,
            minReps = 8,
            maxReps = 12,
            defaultWeightKg = 25.0,
            formCues = listOf(
                "Pin elbows close to ribs and stand tall with braced core.",
                "Curl bar smoothly upward squeezing biceps hard at top.",
                "Extend elbows completely on a 2-second negative."
            ),
            variations = listOf("Barbell Strict Curl", "Preacher Curl", "Cable Straight-Bar Curl", "Alternating Dumbbell Curl")
        ),
        CuratedExercise(
            id = "arms_incline_db_curl",
            name = "Incline Dumbbell Curl",
            filterGroup = TrainMuscleFilter.ARMS,
            primaryMuscle = AnatomicalMuscle.BICEPS,
            secondaryMuscles = listOf(AnatomicalMuscle.FOREARMS),
            isCompound = false,
            metValue = 4.0,
            equipment = "Dumbbells",
            defaultSets = 3,
            minReps = 10,
            maxReps = 14,
            defaultWeightKg = 12.0,
            formCues = listOf(
                "Sit back on a 45° incline letting arms hang straight down.",
                "Keep elbows locked behind torso to bias the long head.",
                "Supinate palms firmly at top and lower to full stretch."
            ),
            variations = listOf("Bayesian Behind-Back Cable Curl", "Concentration Curl", "Spider Curl", "Hammer Curl")
        ),
        CuratedExercise(
            id = "arms_tricep_pushdown",
            name = "Rope Tricep Pushdown",
            filterGroup = TrainMuscleFilter.ARMS,
            primaryMuscle = AnatomicalMuscle.TRICEPS,
            secondaryMuscles = listOf(AnatomicalMuscle.FOREARMS),
            isCompound = false,
            metValue = 4.2,
            equipment = "Cable",
            defaultSets = 4,
            minReps = 10,
            maxReps = 14,
            defaultWeightKg = 22.5,
            formCues = listOf(
                "Tuck elbows into sides with a subtle torso hinge.",
                "Extend forearms downward and flare rope ends apart at bottom.",
                "Control return until forearms slightly break parallel."
            ),
            variations = listOf("V-Bar Tricep Pushdown", "Single-Arm Cable Extension", "Straight-Bar Pushdown", "Close-Grip Bench Press")
        ),
        CuratedExercise(
            id = "arms_overhead_tricep_ext",
            name = "Overhead Cable Tricep Extension",
            filterGroup = TrainMuscleFilter.ARMS,
            primaryMuscle = AnatomicalMuscle.TRICEPS,
            secondaryMuscles = listOf(AnatomicalMuscle.ABS),
            isCompound = false,
            metValue = 4.2,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 10,
            maxReps = 14,
            defaultWeightKg = 20.0,
            formCues = listOf(
                "Face away from pulley with elbows pointed forward overhead.",
                "Let rope pull forearms deep behind head for long-head stretch.",
                "Extend cleanly to lockout without flaring elbows outward."
            ),
            variations = listOf("EZ-Bar Skull Crusher", "Dumbbell Overhead Extension", "JM Press", "Bench Dips")
        ),
        CuratedExercise(
            id = "arms_hammer_curl",
            name = "Dumbbell Hammer Curl",
            filterGroup = TrainMuscleFilter.ARMS,
            primaryMuscle = AnatomicalMuscle.FOREARMS,
            secondaryMuscles = listOf(AnatomicalMuscle.BICEPS),
            isCompound = false,
            metValue = 4.0,
            equipment = "Dumbbells",
            defaultSets = 3,
            minReps = 10,
            maxReps = 14,
            defaultWeightKg = 14.0,
            formCues = listOf(
                "Hold bells in neutral thumbs-up grip at your sides.",
                "Curl cleanly upward targeting brachialis and brachioradialis.",
                "Lower slowly with zero torso sway."
            ),
            variations = listOf("Rope Cable Hammer Curl", "Cross-Body Hammer Curl", "Reverse EZ-Bar Curl", "Zottman Curl")
        ),
        CuratedExercise(
            id = "arms_wrist_curl",
            name = "Forearm Wrist Roller / Curl",
            filterGroup = TrainMuscleFilter.ARMS,
            primaryMuscle = AnatomicalMuscle.FOREARMS,
            secondaryMuscles = listOf(AnatomicalMuscle.BICEPS),
            isCompound = false,
            metValue = 3.6,
            equipment = "Barbell / Dumbbells",
            defaultSets = 3,
            minReps = 12,
            maxReps = 20,
            defaultWeightKg = 15.0,
            formCues = listOf(
                "Rest forearms flat across bench with wrists hanging free.",
                "Allow bar to roll down to fingertips, then curl wrists firmly.",
                "Hold peak contraction at top for a crisp forearm pump."
            ),
            variations = listOf("Behind-the-Back Barbell Wrist Curl", "Reverse Dumbbell Wrist Curl", "Dead Hang Grip Hold", "Farmer's Carry")
        ),

        // ═══════════════════════ CORE (6) ═══════════════════════
        CuratedExercise(
            id = "core_hanging_leg_raise",
            name = "Hanging Leg Raise",
            filterGroup = TrainMuscleFilter.CORE,
            primaryMuscle = AnatomicalMuscle.ABS,
            secondaryMuscles = listOf(AnatomicalMuscle.OBLIQUES, AnatomicalMuscle.FOREARMS),
            isCompound = true,
            metValue = 5.2,
            equipment = "Pull-Up Bar",
            defaultSets = 3,
            minReps = 10,
            maxReps = 15,
            defaultWeightKg = 0.0,
            formCues = listOf(
                "Hang steady without swinging, ribs tucked down.",
                "Curl pelvis upward as legs rise toward bar to engage abs.",
                "Lower smoothly on a 2-second count to full control."
            ),
            variations = listOf("Hanging Knee Tuck", "Captain's Chair Leg Raise", "Toes-to-Bar", "Lying Dragon Flag Negative")
        ),
        CuratedExercise(
            id = "core_cable_crunch",
            name = "Kneeling Cable Crunch",
            filterGroup = TrainMuscleFilter.CORE,
            primaryMuscle = AnatomicalMuscle.ABS,
            secondaryMuscles = listOf(AnatomicalMuscle.OBLIQUES),
            isCompound = false,
            metValue = 4.4,
            equipment = "Cable",
            defaultSets = 4,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 25.0,
            formCues = listOf(
                "Anchor rope firmly beside temples and keep hips fixed.",
                "Flex spine downward bringing ribs toward pelvis — not hip hinging.",
                "Exhale hard at the bottom crunch and rise with control."
            ),
            variations = listOf("Weighted Decline Crunch", "Machine Ab Crunch", "Swiss Ball Crunch", "V-Ups")
        ),
        CuratedExercise(
            id = "core_ab_wheel",
            name = "Ab Wheel Rollout",
            filterGroup = TrainMuscleFilter.CORE,
            primaryMuscle = AnatomicalMuscle.ABS,
            secondaryMuscles = listOf(AnatomicalMuscle.OBLIQUES, AnatomicalMuscle.LATS),
            isCompound = true,
            metValue = 5.5,
            equipment = "Ab Wheel",
            defaultSets = 3,
            minReps = 8,
            maxReps = 14,
            defaultWeightKg = 0.0,
            formCues = listOf(
                "Tuck pelvis under (posterior tilt) before rolling forward.",
                "Extend out only as far as your lower back stays neutral.",
                "Pull wheel back using abs and lats together."
            ),
            variations = listOf("Barbell Rollout", "Ring Fallout", "Long-Lever RKC Plank", "Dead Bug")
        ),
        CuratedExercise(
            id = "core_cable_woodchop",
            name = "Cable Woodchopper",
            filterGroup = TrainMuscleFilter.CORE,
            primaryMuscle = AnatomicalMuscle.OBLIQUES,
            secondaryMuscles = listOf(AnatomicalMuscle.ABS, AnatomicalMuscle.FRONT_DELT),
            isCompound = false,
            metValue = 4.5,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 12,
            maxReps = 15,
            defaultWeightKg = 15.0,
            formCues = listOf(
                "Stand perpendicular to pulley with arms extended straight.",
                "Rotate torso explosively across body pivoting trailing foot.",
                "Resist the return rotation slowly with obliques braced."
            ),
            variations = listOf("Low-to-High Cable Chop", "Landmine Rotational Press", "Russian Medicine Ball Twist", "Side Cable Crunch")
        ),
        CuratedExercise(
            id = "core_pallof_press",
            name = "Pallof Anti-Rotation Press",
            filterGroup = TrainMuscleFilter.CORE,
            primaryMuscle = AnatomicalMuscle.OBLIQUES,
            secondaryMuscles = listOf(AnatomicalMuscle.ABS),
            isCompound = false,
            metValue = 4.0,
            equipment = "Cable",
            defaultSets = 3,
            minReps = 10,
            maxReps = 15,
            defaultWeightKg = 12.5,
            formCues = listOf(
                "Hold handle at sternum with athletic half-squat stance.",
                "Press straight out in front without letting cable twist torso.",
                "Hold extended position 2 seconds before drawing back in."
            ),
            variations = listOf("Half-Kneeling Pallof Press", "Side Plank Hip Lift", "Suitcase Single-Arm Carry", "Banded Pallof Hold")
        ),
        CuratedExercise(
            id = "core_weighted_plank",
            name = "RKC Hardstyle Plank",
            filterGroup = TrainMuscleFilter.CORE,
            primaryMuscle = AnatomicalMuscle.ABS,
            secondaryMuscles = listOf(AnatomicalMuscle.OBLIQUES, AnatomicalMuscle.GLUTES),
            isCompound = false,
            metValue = 4.2,
            equipment = "Bodyweight",
            defaultSets = 3,
            minReps = 30,
            maxReps = 60,
            defaultWeightKg = 0.0,
            formCues = listOf(
                "Stack elbows under shoulders and squeeze glutes hard.",
                "Isometrically pull elbows toward toes to fire every ab fiber.",
                "Maintain steady pressurized breathing throughout the hold."
            ),
            variations = listOf("Weighted Back Plank", "Hollow Body Hold", "Side Plank", "Stir-the-Pot Plank")
        ),

        // ═══════════════════════ LEGS (6) ═══════════════════════
        CuratedExercise(
            id = "legs_barbell_squat",
            name = "Barbell Back Squat",
            filterGroup = TrainMuscleFilter.LEGS,
            primaryMuscle = AnatomicalMuscle.QUADS,
            secondaryMuscles = listOf(AnatomicalMuscle.GLUTES, AnatomicalMuscle.HAMSTRINGS, AnatomicalMuscle.ABS),
            isCompound = true,
            metValue = 6.8,
            equipment = "Barbell",
            defaultSets = 4,
            minReps = 6,
            maxReps = 8,
            defaultWeightKg = 80.0,
            formCues = listOf(
                "Brace 360° breath into belly with bar locked across upper traps.",
                "Break hips and knees together, tracking knees over toes below parallel.",
                "Drive evenly through mid-foot to stand tall powerfully."
            ),
            variations = listOf("Front Squat", "Hack Squat Machine", "Goblet Squat", "Safety-Bar Squat")
        ),
        CuratedExercise(
            id = "legs_romanian_deadlift",
            name = "Romanian Deadlift (RDL)",
            filterGroup = TrainMuscleFilter.LEGS,
            primaryMuscle = AnatomicalMuscle.HAMSTRINGS,
            secondaryMuscles = listOf(AnatomicalMuscle.GLUTES, AnatomicalMuscle.LATS, AnatomicalMuscle.FOREARMS),
            isCompound = true,
            metValue = 6.5,
            equipment = "Barbell",
            defaultSets = 4,
            minReps = 8,
            maxReps = 10,
            defaultWeightKg = 70.0,
            formCues = listOf(
                "Soften knees slightly and push hips straight back toward wall.",
                "Keep bar shaved tight against thighs until deep hamstring stretch.",
                "Drive hips forward decisively squeezing glutes at lockout."
            ),
            variations = listOf("Dumbbell RDL", "Single-Leg RDL", "Conventional Deadlift", "Stiff-Leg Deadlift")
        ),
        CuratedExercise(
            id = "legs_bulgarian_split_squat",
            name = "Bulgarian Split Squat",
            filterGroup = TrainMuscleFilter.LEGS,
            primaryMuscle = AnatomicalMuscle.QUADS,
            secondaryMuscles = listOf(AnatomicalMuscle.GLUTES, AnatomicalMuscle.HAMSTRINGS),
            isCompound = true,
            metValue = 6.2,
            equipment = "Dumbbells",
            defaultSets = 3,
            minReps = 8,
            maxReps = 12,
            defaultWeightKg = 16.0,
            formCues = listOf(
                "Elevate rear laces on bench and hinge slightly forward over front foot.",
                "Lower back knee toward floor with front shin staying controlled.",
                "Drive straight through full front foot without bouncing."
            ),
            variations = listOf("Walking Dumbbell Lunge", "Leg Press", "Reverse Barbell Lunge", "Step-Ups")
        ),
        CuratedExercise(
            id = "legs_hip_thrust",
            name = "Barbell Hip Thrust",
            filterGroup = TrainMuscleFilter.LEGS,
            primaryMuscle = AnatomicalMuscle.GLUTES,
            secondaryMuscles = listOf(AnatomicalMuscle.HAMSTRINGS, AnatomicalMuscle.QUADS),
            isCompound = true,
            metValue = 5.8,
            equipment = "Barbell",
            defaultSets = 4,
            minReps = 8,
            maxReps = 12,
            defaultWeightKg = 80.0,
            formCues = listOf(
                "Anchor shoulder blades on bench edge with shins vertical at top.",
                "Keep chin tucked and ribs down while driving hips to full extension.",
                "Pause 1 second at peak glute squeeze on every repetition."
            ),
            variations = listOf("Machine Glute Bridge", "Single-Leg Hip Thrust", "Cable Pull-Through", "Kettlebell Swing")
        ),
        CuratedExercise(
            id = "legs_seated_leg_curl",
            name = "Seated Leg Curl",
            filterGroup = TrainMuscleFilter.LEGS,
            primaryMuscle = AnatomicalMuscle.HAMSTRINGS,
            secondaryMuscles = listOf(AnatomicalMuscle.CALVES),
            isCompound = false,
            metValue = 4.4,
            equipment = "Machine",
            defaultSets = 3,
            minReps = 10,
            maxReps = 15,
            defaultWeightKg = 40.0,
            formCues = listOf(
                "Lock lap pad snugly over thighs to eliminate hip lift.",
                "Curl heels smoothly under seat for a peak hamstring contraction.",
                "Control the return fully to full knee extension."
            ),
            variations = listOf("Lying Leg Curl", "Nordic Hamstring Negative", "Stability Ball Hamstring Curl", "Dumbbell Leg Curl")
        ),
        CuratedExercise(
            id = "legs_standing_calf_raise",
            name = "Standing Calf Raise",
            filterGroup = TrainMuscleFilter.LEGS,
            primaryMuscle = AnatomicalMuscle.CALVES,
            secondaryMuscles = emptyList(),
            isCompound = false,
            metValue = 4.0,
            equipment = "Machine",
            defaultSets = 4,
            minReps = 12,
            maxReps = 16,
            defaultWeightKg = 50.0,
            formCues = listOf(
                "Pause 2 full seconds in the deep bottom Achilles stretch.",
                "Press straight onto big toe mound to full plantarflexion.",
                "Avoid bouncing — control both bottom and top holds."
            ),
            variations = listOf("Seated Calf Raise", "Leg Press Calf Raise", "Single-Leg Dumbbell Calf Raise", "Donkey Calf Raise")
        ),

        // ═══════════════════════ HIIT & CONDITIONING (2) ═══════════════════════
        CuratedExercise(
            id = "hiit_burpee",
            name = "Athletic Burpee",
            filterGroup = TrainMuscleFilter.CORE,
            primaryMuscle = AnatomicalMuscle.QUADS,
            secondaryMuscles = listOf(AnatomicalMuscle.MID_CHEST, AnatomicalMuscle.ABS, AnatomicalMuscle.FRONT_DELT),
            isCompound = true,
            metValue = 9.5,
            equipment = "Bodyweight",
            defaultSets = 4,
            minReps = 12,
            maxReps = 20,
            defaultWeightKg = 0.0,
            restSeconds = 30,
            formCues = listOf(
                "Drop hands under shoulders and snap feet cleanly to a tight plank.",
                "Touch chest smoothly to floor, then drive hips up into an athletic squat.",
                "Explode vertically with soft knee landings and steady breathing rhythm."
            ),
            variations = listOf("Half Burpee", "Chest-to-Floor Burpee", "Burpee Broad Jump", "Mountain Climber Sprint")
        ),
        CuratedExercise(
            id = "hiit_kettlebell_swing",
            name = "Kettlebell Swing",
            filterGroup = TrainMuscleFilter.LEGS,
            primaryMuscle = AnatomicalMuscle.GLUTES,
            secondaryMuscles = listOf(AnatomicalMuscle.HAMSTRINGS, AnatomicalMuscle.ABS, AnatomicalMuscle.LATS),
            isCompound = true,
            metValue = 8.8,
            equipment = "Kettlebell / Dumbbell",
            defaultSets = 4,
            minReps = 15,
            maxReps = 20,
            defaultWeightKg = 16.0,
            restSeconds = 45,
            formCues = listOf(
                "Hike bell high between upper thighs with a sharp hip hinge and flat spine.",
                "Snap hips forcefully forward to float the bell to chest height — arms act as ropes.",
                "Wait until forearms brush hips before hinging back for the next rep."
            ),
            variations = listOf("Single-Arm Kettlebell Swing", "Dumbbell Hip Swing", "American Kettlebell Swing", "Broad Jump Squats")
        )
    )

    fun byId(id: String): CuratedExercise? = ALL.firstOrNull { it.id == id }

    fun findByName(name: String): CuratedExercise? {
        val norm = name.trim().lowercase()
        return ALL.firstOrNull { ex ->
            ex.name.lowercase() == norm || ex.variations.any { it.lowercase() == norm }
        } ?: ALL.firstOrNull { ex ->
            norm.contains(ex.name.lowercase()) || ex.name.lowercase().contains(norm)
        }
    }

    fun forFilter(filter: TrainMuscleFilter): List<CuratedExercise> {
        if (filter == TrainMuscleFilter.ALL) return ALL
        return ALL.filter { it.filterGroup == filter }
    }

    fun forAnatomicalMuscle(muscle: AnatomicalMuscle): List<CuratedExercise> {
        val primaries = ALL.filter { it.primaryMuscle == muscle }
        if (primaries.isNotEmpty()) return primaries
        return ALL.filter { muscle in it.secondaryMuscles }
    }

    /** Returns variations targeting the exact same primary anatomical muscle for in-session swap. */
    fun sameMuscleVariations(exercise: CuratedExercise): List<String> {
        val fromSamePrimary = ALL
            .filter { it.primaryMuscle == exercise.primaryMuscle && it.id != exercise.id }
            .map { it.name }
        return (exercise.variations + fromSamePrimary).distinct()
    }
}

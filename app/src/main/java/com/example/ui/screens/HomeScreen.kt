package com.example.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization
import com.example.data.DailyReadiness
import com.example.data.DateUtils
import com.example.data.DomainLogic
import com.example.data.FoodLog
import com.example.data.Habit
import com.example.data.LearningGoal
import com.example.data.ModuleName
import com.example.data.NutritionGoal
import com.example.data.QuoteScreenContext
import com.example.data.ScheduleWittyQuotes
import com.example.data.StepLog
import com.example.data.TodoTask
import com.example.data.TrainingIntelligence
import com.example.data.TrainingProfile
import com.example.data.UserScheduleContext
import com.example.data.WellnessLog
import com.example.data.WorkoutLog
import com.example.firebase.UserProfile
import com.example.ui.components.AppUpdateBannerCard
import com.example.ui.components.BodyWeightProgressCard
import com.example.ui.components.ChecklistCard
import com.example.ui.components.QuickWeighInSheet
import com.example.ui.components.CollapsingWelcomeHero
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.HomeCharyaMiniHeatmapCard
import com.example.ui.components.HomeDailyRingsCard
import com.example.ui.components.HomeDatePillsRow
import com.example.ui.components.HomeHydrationReadinessStrip
import com.example.ui.components.HomeTimeWindowBadge
import com.example.ui.components.HomeUtilityTopBar
import com.example.ui.components.HomeWorkoutSpotlightCard
import com.example.ui.components.InteractiveWeekCalendarPager
import com.example.ui.components.buildTodayFirstDatePills
import com.example.ui.components.coachmarkTarget
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaArcGauge
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.LumaSegmentedProgressBar
import com.example.ui.components.LumaSmoothAreaChart
import com.example.ui.components.LumaWeekDayItem
import com.example.ui.components.PillBadge
import com.example.ui.components.ScheduleQuoteWhisper
import com.example.ui.components.SectionHeading
import com.example.domain.DailyDisciplineDay
import com.example.ui.components.TactileTickBadge
import com.example.ui.components.TapToExpandCard
import com.example.ui.components.TapasyaModeEasterEggCard
import com.example.ui.components.TimeWindowEasterEggPill
import com.example.ui.components.UnifiedDisciplineHeatmap
import com.example.ui.components.rememberTactileTickMotion
import com.example.ui.components.triggerTactileTickHaptic
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.VeeryaTheme
import com.example.update.AppUpdateInfo
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

private data class DashboardTask(
    val id: String,
    val name: String,
    val category: ModuleName,
    val icon: ImageVector
)

private val dashboardTasks = listOf(
    DashboardTask("1", "Training", ModuleName.Train, Icons.Filled.FitnessCenter),
    DashboardTask("2", "Learning", ModuleName.Grow, Icons.AutoMirrored.Filled.MenuBook),
    DashboardTask("3", "Charya", ModuleName.Charya, Icons.Filled.VerifiedUser),
    DashboardTask("4", "Wellness", ModuleName.Wellness, Icons.Filled.Favorite),
    DashboardTask("5", "Reflection", ModuleName.Grow, Icons.Filled.Psychology)
)

private data class DayEventItem(
    val title: String,
    val meta: String,
    val icon: ImageVector,
    val tint: Color,
    val module: ModuleName
)

@Composable
fun HomeScreen(
    userProfile: UserProfile?,
    profilePhotoPath: String,
    completedTasks: List<String>,
    todoTasks: List<TodoTask> = emptyList(),
    todoXp: Int = 0,
    todoRemindersEnabled: Boolean = true,
    habits: List<Habit>,
    workouts: List<WorkoutLog>,
    stepLog: StepLog,
    foodLogs: List<FoodLog>,
    nutritionGoal: NutritionGoal?,
    wellnessLogs: List<WellnessLog>,
    goals: List<LearningGoal>,
    theme: String,
    customization: AppCustomization = AppCustomization(),
    dailyReadiness: DailyReadiness? = null,
    isPro: Boolean = false,
    onToggleTask: (String) -> Unit,
    onAddTodoTask: (title: String, note: String) -> Unit = { _, _ -> },
    onToggleTodoTask: (String) -> Unit = {},
    onDeleteTodoTask: (String) -> Unit = {},
    onToggleTodoReminders: (Boolean) -> Unit = {},
    onToggleTheme: () -> Unit,
    onOpenTutorial: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
    onNavigate: (ModuleName) -> Unit,
    isWideLayout: Boolean,
    aacharyaWaitlist: Boolean = false,
    onOpenExplore: () -> Unit = {},
    onOpenAacharya: () -> Unit = {},
    appUpdateInfo: AppUpdateInfo? = null,
    onDownloadUpdate: () -> Unit = {},
    onDismissUpdate: () -> Unit = {},
    tapasyaUnlocked: Boolean = false,
    onUnlockTapasyaMode: () -> Boolean = { false },
    trainingProfile: TrainingProfile = TrainingProfile(),
    onToggleHabit: (String) -> Unit = {},
    onLogWaterPour: (Double) -> Unit = {},
    onLogBodyWeight: (weightKg: Double, targetWeightKg: Double) -> Unit = { _, _ -> },
    unifiedDisciplineDays: List<DailyDisciplineDay> = emptyList()
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var dayEpoch by remember { mutableIntStateOf(0) }
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var currentMinute by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.MINUTE)) }

    val todayCal = remember(dayEpoch) { DateUtils.todayCalendar() }
    val todayKey = remember(dayEpoch) { DateUtils.localDateKey(todayCal) }
    val todayDayJs = remember(dayEpoch) { DateUtils.dayOfWeekJs(todayCal) }

    var selectedDateKey by remember { mutableStateOf(todayKey) }
    var calendarExpanded by remember { mutableStateOf(false) }

    var dayTimelineExpanded by remember { mutableStateOf(false) }
    var charyaMomentumExpanded by remember { mutableStateOf(false) }
    var checklistExpanded by remember { mutableStateOf(false) }
    var pulseBentoExpanded by remember { mutableStateOf(false) }
    var showWeighInSheet by remember { mutableStateOf(false) }
    var dismissStarterChecklist by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val now = Calendar.getInstance()
                val newHour = now.get(Calendar.HOUR_OF_DAY)
                val newMinute = now.get(Calendar.MINUTE)
                if (newHour != currentHour) currentHour = newHour
                if (HomeTimeWindowBadge.forTimeOfDay(newHour, newMinute) != HomeTimeWindowBadge.forTimeOfDay(currentHour, currentMinute)) {
                    currentMinute = newMinute
                }
                val latestKey = DateUtils.localDateKey(now)
                if (latestKey != todayKey) {
                    if (selectedDateKey == todayKey) {
                        selectedDateKey = latestKey
                    }
                    dayEpoch++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val timeWindowBadge = remember(currentHour, currentMinute) {
        HomeTimeWindowBadge.forTimeOfDay(currentHour, currentMinute)
    }
    var timeWindowTooltipExpanded by remember { mutableStateOf(false) }

    val tapasyaTapTimestamps = remember { mutableStateListOf<Long>() }
    var tapasyaCardVisible by remember { mutableStateOf(false) }
    var tapasyaXpNewlyAwarded by remember { mutableStateOf(false) }

    val handleGeometricEmblemTap: () -> Unit = {
        val nowMs = SystemClock.elapsedRealtime()
        tapasyaTapTimestamps.removeAll { nowMs - it > 2500L }
        tapasyaTapTimestamps.add(nowMs)
        if (tapasyaTapTimestamps.size >= 7) {
            tapasyaTapTimestamps.clear()
            platformHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            haptics.milestone()
            tapasyaXpNewlyAwarded = onUnlockTapasyaMode()
            tapasyaCardVisible = true
        } else {
            haptics.tap()
        }
    }

    val greetingTwoLine = remember(currentHour) {
        when (currentHour) {
            in 5..11 -> "Good\nMorning,"
            in 12..16 -> "Good\nAfternoon,"
            in 17..20 -> "Good\nEvening,"
            else -> "Good\nNight,"
        }
    }
    val fullDisplayName = remember(userProfile) {
        userProfile?.displayName?.trim()?.ifBlank { "Warrior" } ?: "Warrior"
    }

    // Live Daily Readiness Metrics
    val taskCount = dashboardTasks.count { it.name in completedTasks }
    val taskFraction = taskCount.toFloat() / dashboardTasks.size.toFloat()

    val todayHabits = habits.filter { DomainLogic.isScheduledToday(it.schedule, todayDayJs, includeWeekly = false) }
    val habitsDoneToday = todayHabits.count { todayKey in it.completions }
    val habitFraction = if (todayHabits.isNotEmpty()) habitsDoneToday.toFloat() / todayHabits.size.toFloat() else taskFraction

    val stepFraction = min(stepLog.steps.toFloat() / stepLog.target.coerceAtLeast(1).toFloat(), 1f)
    val baseActivityScore = ((taskFraction * 0.45f + habitFraction * 0.30f + stepFraction * 0.25f) * 100f).roundToInt().coerceIn(0, 100)
    val todaysLogs = remember(foodLogs, todayKey) { foodLogs.filter { it.date == todayKey } }
    val latestWellness = wellnessLogs.firstOrNull()
    val todayWellness = remember(wellnessLogs, todayKey) {
        wellnessLogs.firstOrNull { it.date == todayKey }
    }
    val unifiedReadiness = remember(
        todayWellness,
        latestWellness,
        workouts,
        todaysLogs,
        nutritionGoal,
        customization.sleepTargetHours,
        todayKey
    ) {
        com.example.domain.RecoveryCalculator.calculateDailyReadiness(
            com.example.domain.UnifiedReadinessHelper.buildInput(
                todayWellness = todayWellness,
                latestWellness = latestWellness,
                workouts = workouts,
                todayFoodLogs = todaysLogs,
                nutritionGoal = nutritionGoal,
                sleepTargetHours = customization.sleepTargetHours,
                referenceDateKey = todayKey
            )
        )
    }
    val isHealthConnectBacked = remember(todayWellness, latestWellness) {
        com.example.domain.UnifiedReadinessHelper.isHealthConnectBacked(todayWellness ?: latestWellness)
    }
    val useBiometricReadiness = dailyReadiness != null && dailyReadiness.isBiometricBacked && isHealthConnectBacked
    val readinessScore = if (unifiedReadiness.availableSignals > 0) {
        unifiedReadiness.score
    } else if (useBiometricReadiness) {
        dailyReadiness!!.score
    } else {
        baseActivityScore
    }

    val todaysCalories = todaysLogs.sumOf { it.calories }
    val todayCaloriesBurned = remember(workouts, todayKey, customization.bodyWeightKg) {
        workouts
            .filter { it.date == todayKey }
            .sumOf { TrainingIntelligence.effectiveCaloriesForLog(it, customization.bodyWeightKg) }
    }
    val todaysProtein = todaysLogs.sumOf { it.protein }
    val todaysCarbs = todaysLogs.sumOf { it.carbs }
    val todaysFats = todaysLogs.sumOf { it.fats }
    val calorieTarget = nutritionGoal?.targetCalories ?: 2200
    val proteinTarget = nutritionGoal?.targetProtein ?: 160
    val carbsTarget = nutritionGoal?.targetCarbs ?: 220
    val fatsTarget = nutritionGoal?.targetFats ?: 65
    val completedGoals = goals.count { it.completed }

    // Derived live Command Deck metrics
    val activeDateKeys = remember(habits, workouts, foodLogs, wellnessLogs, stepLog) {
        buildSet {
            habits.forEach { addAll(it.completions) }
            workouts.forEach { add(it.date) }
            foodLogs.forEach { add(it.date) }
            wellnessLogs.forEach { add(it.date) }
            if (stepLog.steps > 0) add(stepLog.date)
        }
    }
    val datePills = remember(todayCal, todayKey, activeDateKeys) {
        buildTodayFirstDatePills(
            todayCal = todayCal,
            todayKey = todayKey,
            activeDateKeys = activeDateKeys,
            count = 7
        )
    }
    val todayWorkoutSets = remember(workouts, todayKey) {
        workouts.filter { it.date == todayKey }.sumOf { it.sets.coerceAtLeast(1) }
    }
    val plannedDailySets = remember(trainingProfile, todayKey) {
        val split = trainingProfile.weeklySplit
        if (split.isEmpty()) 12
        else {
            val day = split[trainingProfile.displayedSplitDayIndex(todayKey) % split.size]
            day.exercises.sumOf { it.sets }.coerceAtLeast(6)
        }
    }
    val trainRingProgress = (todayWorkoutSets.toFloat() / plannedDailySets.toFloat()).coerceIn(0f, 1f)
    val charyaRingProgress = if (todayHabits.isNotEmpty()) {
        (habitsDoneToday.toFloat() / todayHabits.size.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val fuelRingProgress = (todaysCalories.toFloat() / calorieTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val charyaTopStreakDays = remember(habits, todayCal) {
        habits.filter { !it.schedule.isWeekly }.maxOfOrNull { DomainLogic.getDailyStreak(it, todayCal) } ?: 0
    }
    val currentWaterLiters = todayWellness?.effectiveWaterLiters ?: 0.0
    val waterTargetLiters = todayWellness?.effectiveWaterTargetLiters ?: 3.0

    // 7-day smooth trend points
    val (trendValues, trendLabels) = remember(habits, workouts, foodLogs, wellnessLogs, stepLog, todayCal) {
        val dayLabelFmt = SimpleDateFormat("EEE", Locale.US)
        val scores = mutableListOf<Float>()
        val labels = mutableListOf<String>()

        for (daysAgo in 6 downTo 0) {
            val cal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
            val key = DateUtils.localDateKey(cal)
            val habitHits = habits.count { key in it.completions }
            val workoutHits = workouts.count { it.date == key }
            val mealHits = foodLogs.count { it.date == key }
            val wellnessHit = if (wellnessLogs.any { it.date == key }) 1 else 0
            val stepScore = if (stepLog.date == key) (stepFraction * 4f) else 0f
            val dayScore = habitHits.toFloat() + (workoutHits * 1.5f) + (mealHits * 0.5f) + wellnessHit.toFloat() + stepScore
            scores.add(dayScore.coerceAtLeast(0.15f))
            labels.add(dayLabelFmt.format(cal.time).take(3))
        }
        scores to labels
    }

    // Anchor the 7-day calendar window to Today first, moving forward (+0..+6)
    val startOfCurrentWeek = remember(todayCal) {
        todayCal.clone() as Calendar
    }

    val monthLabelForWeekOffset: (Int) -> String = remember(startOfCurrentWeek) {
        val monthFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
        val formatter: (Int) -> String = { offset ->
            val anchor = (startOfCurrentWeek.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, offset * 7)
            }
            monthFmt.format(anchor.time)
        }
        formatter
    }

    val daysForWeekOffset: (Int) -> List<LumaWeekDayItem> = remember(
        habits, workouts, foodLogs, wellnessLogs, stepLog, completedTasks, startOfCurrentWeek, todayKey
    ) {
        val dayShortFmt = SimpleDateFormat("EEE", Locale.US)
        val dayNumFmt = SimpleDateFormat("d", Locale.US)
        val builder: (Int) -> List<LumaWeekDayItem> = { offset ->
            val base = (startOfCurrentWeek.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, offset)
            }
            (0..6).map { dayIdx ->
                val cal = (base.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, dayIdx) }
                val key = DateUtils.localDateKey(cal)
                val habitHits = habits.count { key in it.completions }
                val workoutHits = workouts.count { it.date == key }
                val mealHits = foodLogs.count { it.date == key }
                val wellnessHit = if (wellnessLogs.any { it.date == key }) 1 else 0
                val stepsRatio = if (stepLog.date == key && stepLog.steps > 0) stepFraction else 0f
                val ritualBonus = if (key == todayKey) taskFraction else 0f

                val rawScore = (habitHits * 0.25f) + (workoutHits * 0.35f) + (mealHits * 0.18f) +
                    (wellnessHit * 0.25f) + (stepsRatio * 0.35f) + (ritualBonus * 0.35f)

                LumaWeekDayItem(
                    dateKey = key,
                    dayShort = dayShortFmt.format(cal.time),
                    dayNumber = dayNumFmt.format(cal.time),
                    isToday = key == todayKey,
                    hasActivity = rawScore > 0f,
                    completionFraction = rawScore.coerceIn(0f, 1f)
                )
            }
        }
        builder
    }

    // Selected date events list (daily timeline)
    val selectedDateEvents = remember(selectedDateKey, workouts, foodLogs, habits, wellnessLogs, stepLog, todayKey, customization.bodyWeightKg) {
        buildList {
            val dayWorkouts = workouts.filter { it.date == selectedDateKey }
            if (dayWorkouts.isNotEmpty()) {
                val totalSets = dayWorkouts.sumOf { it.sets.coerceAtLeast(0) }
                val totalMinutes = dayWorkouts.sumOf { it.durationMinutes.coerceAtLeast(0) }
                val totalBurn = dayWorkouts.sumOf {
                    TrainingIntelligence.effectiveCaloriesForLog(it, customization.bodyWeightKg)
                }
                val sessionMeta = when {
                    totalSets > 0 && totalBurn > 0 -> "$totalSets sets · $totalBurn kcal"
                    totalMinutes > 0 && totalBurn > 0 -> "${totalMinutes}m · $totalBurn kcal"
                    totalSets > 0 -> "$totalSets sets"
                    totalMinutes > 0 -> "${totalMinutes}m"
                    else -> "Completed"
                }
                add(
                    DayEventItem(
                        title = "Workout Session",
                        meta = sessionMeta,
                        icon = Icons.Filled.FitnessCenter,
                        tint = vc.orange,
                        module = ModuleName.Train
                    )
                )
            }
            foodLogs.filter { it.date == selectedDateKey }.forEach { f ->
                add(
                    DayEventItem(
                        title = f.name,
                        meta = "${f.calories} kcal",
                        icon = Icons.Filled.Restaurant,
                        tint = vc.green,
                        module = ModuleName.Nutrition
                    )
                )
            }
            habits.filter { selectedDateKey in it.completions }.forEach { h ->
                add(
                    DayEventItem(
                        title = h.title,
                        meta = "Done",
                        icon = Icons.Filled.VerifiedUser,
                        tint = vc.accent,
                        module = ModuleName.Charya
                    )
                )
            }
            wellnessLogs.firstOrNull { it.date == selectedDateKey }?.let { w ->
                val waterStr = TrainingIntelligence.formatHydration(w.effectiveWaterLiters, customization.hydrationUnit)
                add(
                    DayEventItem(
                        title = w.mood,
                        meta = "${w.sleepHours}h · $waterStr",
                        icon = Icons.Filled.Favorite,
                        tint = vc.rose,
                        module = ModuleName.Wellness
                    )
                )
            }
            if (stepLog.date == selectedDateKey && stepLog.steps > 0) {
                add(
                    DayEventItem(
                        title = "${numberFmt.format(stepLog.steps)} steps",
                        meta = "${(stepFraction * 100).roundToInt()}%",
                        icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                        tint = vc.cyan,
                        module = ModuleName.Steps
                    )
                )
            }
        }
    }

    val selectedDateLabel = remember(selectedDateKey, todayKey) {
        if (selectedDateKey == todayKey) {
            "Today"
        } else {
            try {
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val outFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
                parser.parse(selectedDateKey)?.let { outFmt.format(it) } ?: selectedDateKey
            } catch (_: Exception) {
                selectedDateKey
            }
        }
    }

    val statusLabel = if (unifiedReadiness.availableSignals > 0) {
        unifiedReadiness.band.label
    } else if (useBiometricReadiness) {
        dailyReadiness!!.band
    } else when {
        readinessScore >= 80 -> "Optimal"
        readinessScore >= 45 -> "Active"
        else -> "Start"
    }

    val workspaceTitle = remember(customization.customHomeTitle, fullDisplayName) {
        customization.customHomeTitle.ifBlank { fullDisplayName }
    }
    val quoteSignals = com.example.ui.components.LocalVeeryaQuoteSignals.current
    val userScheduleContext = remember(customization, todayWellness, fullDisplayName, quoteSignals) {
        UserScheduleContext.from(
            customization = customization,
            todayWellness = todayWellness,
            displayName = fullDisplayName,
            activeStreakDays = quoteSignals.activeStreakDays,
            trainedToday = quoteSignals.trainedToday
        )
    }
    val workspaceMotto = remember(customization.customHomeMotto, customization.quotesEnabled, customization.humorLevel, currentHour, currentMinute, todayKey, userScheduleContext) {
        customization.customHomeMotto.ifBlank {
            if (!customization.quotesEnabled) {
                ""
            } else {
                ScheduleWittyQuotes.heroMottoFor(
                    hourOfDay = currentHour,
                    minuteOfDay = currentMinute,
                    dateKey = todayKey,
                    schedule = userScheduleContext
                )
            }
        }
    }

    val density = LocalDensity.current
    val listState = rememberLazyListState()

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        // Default widescreen 16:9 hero canvas transitioning smoothly into circular profile avatar on scroll-up.
        val heroHeightDp = (maxWidth * (9f / 16f)).coerceIn(200.dp, 280.dp)
        val heroHeightPx = remember(heroHeightDp, density) {
            with(density) { heroHeightDp.toPx() }.coerceAtLeast(1f)
        }

        val heroScrollOffsetPx by remember(heroHeightPx) {
            derivedStateOf {
                if (listState.firstVisibleItemIndex == 0) {
                    listState.firstVisibleItemScrollOffset.toFloat().coerceIn(0f, heroHeightPx)
                } else {
                    heroHeightPx
                }
            }
        }
        val collapseProgress by remember(heroHeightPx) {
            derivedStateOf { (heroScrollOffsetPx / heroHeightPx).coerceIn(0f, 1f) }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(vc.accent.copy(alpha = 0.14f), Color.Transparent),
                            center = Offset(size.width * 0.5f, 70.dp.toPx()),
                            radius = size.width * 0.78f
                        ),
                        radius = size.width * 0.78f,
                        center = Offset(size.width * 0.5f, 70.dp.toPx())
                    )
                }
        ) {
            // 1. FIXED-HEIGHT HERO LAYER (GPU-accelerated graphicsLayer transforms only)
            CollapsingWelcomeHero(
                greetingTwoLine = greetingTwoLine,
                heroDisplayName = workspaceTitle,
                subtitleMotto = workspaceMotto,
                heroHeightDp = heroHeightDp,
                scrollOffsetPxProvider = { heroScrollOffsetPx },
                collapseProgressProvider = { collapseProgress },
                profilePhotoPath = profilePhotoPath,
                topInsetDp = 56.dp,
                onTapGreeting = handleGeometricEmblemTap,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // 2. SINGLE UNIFIED LAZYCOLUMN (native fling physics, zero mid-drag layout shifts)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 0.dp,
                    bottom = 120.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "home_hero_stage_spacer") {
                    Spacer(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height((heroHeightDp - 8.dp).coerceAtLeast(164.dp))
                    )
                }

                if (customization.quotesEnabled && timeWindowBadge != null) {
                    item(key = "home_time_window_badge") {
                        TimeWindowEasterEggPill(
                            badge = timeWindowBadge,
                            expanded = timeWindowTooltipExpanded,
                            onToggle = {
                                haptics.tap()
                                timeWindowTooltipExpanded = !timeWindowTooltipExpanded
                            },
                            humorLevel = customization.humorLevel,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }
                }

                if (appUpdateInfo?.isOptionalUpdateAvailable == true) {
                    item(key = "home_update_banner") {
                        AppUpdateBannerCard(
                            updateInfo = appUpdateInfo,
                            onDownload = onDownloadUpdate,
                            onDismiss = onDismissUpdate
                        )
                    }
                }

                // 0. TODAY-FIRST DATE PILLS STRIP (Today is ALWAYS index 0 on the left)
                item(key = "home_date_pills") {
                    HomeDatePillsRow(
                        items = datePills,
                        selectedDateKey = selectedDateKey,
                        onSelectDate = { selectedDateKey = it }
                    )
                }

                // 0b. CUSTOMIZABLE TIME-SCHEDULED QUOTE WHISPER (Tap to cycle)
                if (customization.quotesEnabled) {
                    item(key = "home_schedule_quote") {
                        ScheduleQuoteWhisper(
                            context = QuoteScreenContext.HOME,
                            customization = customization,
                            todayWellness = todayWellness,
                            isPro = isPro,
                            displayName = fullDisplayName
                        )
                    }
                }

                // 1. SELECTED DAY QUICK ADD (with minimized Calendar toggle button)
                item(key = "home_calendar_and_events") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LumaBentoCard(
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(14.dp),
                            modifier = Modifier.testTag("home_calendar_events_card")
                        ) {
                            AnimatedContent(
                                targetState = selectedDateKey,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "calendar_day_events"
                            ) { _ ->
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    EditorialSectionHeader(
                                        title = selectedDateLabel,
                                        kicker = "QUICK ADD",
                                        accentColor = vc.accent,
                                        trailingContent = {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Surface(
                                                    onClick = {
                                                        haptics.tap()
                                                        calendarExpanded = !calendarExpanded
                                                    },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (calendarExpanded) vc.accentSoft else vc.surfaceElevated,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (calendarExpanded) vc.accent.copy(alpha = 0.55f) else vc.border
                                                    ),
                                                    modifier = Modifier
                                                        .heightIn(min = 48.dp)
                                                        .testTag("home_calendar_toggle_button")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Filled.DateRange,
                                                            contentDescription = "Calendar",
                                                            tint = if (calendarExpanded) vc.accent else vc.muted,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "${selectedDateEvents.size}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (calendarExpanded) vc.accent else vc.foreground,
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    )

                                    // Compact one-tap quick-add pills right up front
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        CalendarQuickChip(
                                            label = "Train",
                                            icon = Icons.Filled.FitnessCenter,
                                            onClick = {
                                                haptics.tap()
                                                onNavigate(ModuleName.Train)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("calendar_quick_train")
                                        )
                                        CalendarQuickChip(
                                            label = "Meal",
                                            icon = Icons.Filled.Restaurant,
                                            onClick = {
                                                haptics.tap()
                                                onNavigate(ModuleName.Nutrition)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .coachmarkTarget(com.example.ui.components.CoachmarkStep.FUEL)
                                                .testTag("calendar_quick_meal")
                                        )
                                        CalendarQuickChip(
                                            label = "Steps",
                                            icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                            onClick = {
                                                haptics.tap()
                                                onNavigate(ModuleName.Steps)
                                            },
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("calendar_quick_steps")
                                        )
                                    }

                                    if (selectedDateEvents.isNotEmpty()) {
                                        Surface(
                                            onClick = {
                                                haptics.tap()
                                                dayTimelineExpanded = !dayTimelineExpanded
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            color = vc.surfaceElevated,
                                            border = BorderStroke(1.dp, vc.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("home_day_events_expand_toggle")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${selectedDateEvents.size} logged on $selectedDateLabel",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = vc.foreground,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    text = if (dayTimelineExpanded) "Hide" else "Tap to expand",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = vc.accent,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        AnimatedVisibility(visible = dayTimelineExpanded) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                selectedDateEvents.take(6).forEach { ev ->
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clip(RoundedCornerShape(14.dp))
                                                            .background(vc.surfaceElevated)
                                                            .clickable {
                                                                haptics.tap()
                                                                onNavigate(ev.module)
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        IosIconTile(
                                                            icon = ev.icon,
                                                            backgroundColor = ev.tint,
                                                            size = 28.dp,
                                                            iconSize = 14.dp
                                                        )
                                                        Text(
                                                            text = ev.title,
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = vc.foreground,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Text(
                                                            text = ev.meta,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = vc.muted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        AnimatedVisibility(visible = calendarExpanded) {
                            InteractiveWeekCalendarPager(
                                selectedDateKey = selectedDateKey,
                                todayKey = todayKey,
                                monthLabelForWeekOffset = monthLabelForWeekOffset,
                                daysForWeekOffset = daysForWeekOffset,
                                onSelectDate = { selectedDateKey = it }
                            )
                        }
                    }
                }

                // 2. LIVE 4-PILLAR DAILY RINGS (Charya · Train · Fuel · Steps)
                item(key = "home_daily_rings") {
                    HomeDailyRingsCard(
                        charyaProgress = charyaRingProgress,
                        charyaLabel = "${habitsDoneToday}/${todayHabits.size}",
                        trainProgress = trainRingProgress,
                        trainLabel = "$todayWorkoutSets sets",
                        fuelProgress = fuelRingProgress,
                        fuelLabel = "${numberFmt.format(todaysCalories)} kcal",
                        stepsProgress = stepFraction,
                        stepsLabel = numberFmt.format(stepLog.steps),
                        onNavigate = onNavigate,
                        modifier = Modifier.coachmarkTarget(com.example.ui.components.CoachmarkStep.CHARYA)
                    )
                }

                // 2b. COMPACT EMPTY-STATE STARTER CHECKLIST (shown only for fresh accounts until done or dismissed)
                val hasWorkoutDone = todayWorkoutSets > 0 || workouts.isNotEmpty()
                val hasMealDone = todaysCalories > 0 || foodLogs.isNotEmpty()
                val hasHabitDone = habitsDoneToday > 0
                val hasWeighInDone = customization.weightHistory.size >= 2
                val showStarterChecklist = !dismissStarterChecklist &&
                    (workouts.size + foodLogs.size <= 2) &&
                    !(hasWorkoutDone && hasMealDone && hasHabitDone && hasWeighInDone)
                if (showStarterChecklist) {
                    item(key = "home_starter_checklist") {
                        HomeFirstWinChecklistCard(
                            workoutDone = hasWorkoutDone,
                            mealDone = hasMealDone,
                            habitDone = hasHabitDone,
                            weighInDone = hasWeighInDone,
                            onStartTrain = { onNavigate(ModuleName.Train) },
                            onStartFuel = { onNavigate(ModuleName.Nutrition) },
                            onStartCharya = { onNavigate(ModuleName.Charya) },
                            onStartWeighIn = { showWeighInSheet = true },
                            onDismiss = { dismissStarterChecklist = true }
                        )
                    }
                }

                // 3. TODAY'S WORKOUT SPOTLIGHT (stays cleanly on "Your workout is complete" once finished)
                item(key = "home_workout_spotlight") {
                    HomeWorkoutSpotlightCard(
                        trainingProfile = trainingProfile,
                        todayWorkoutSets = todayWorkoutSets,
                        todayKey = todayKey,
                        onOpenTrain = { onNavigate(ModuleName.Train) },
                        modifier = Modifier.coachmarkTarget(com.example.ui.components.CoachmarkStep.TRAIN)
                    )
                }

                // 4. QUICK HYDRATION & READINESS STRIP
                item(key = "home_hydration_readiness") {
                    HomeHydrationReadinessStrip(
                        currentWaterLiters = currentWaterLiters,
                        waterTargetLiters = waterTargetLiters,
                        readinessScore = readinessScore,
                        sleepHours = todayWellness?.sleepHours ?: latestWellness?.sleepHours,
                        onLogWaterPour = onLogWaterPour,
                        onOpenWellness = { onNavigate(ModuleName.Wellness) },
                        readinessBandLabel = if (isHealthConnectBacked) "$statusLabel · HC" else statusLabel,
                        readinessSignalSummary = unifiedReadiness.activeWeightSummary
                    )
                }

                // 4b. BODY WEIGHT & TARGET PROGRESS (Live Bezier trend + Quick Weigh-In tape)
                item(key = "home_body_weight_progress") {
                    BodyWeightProgressCard(
                        currentWeightKg = customization.bodyWeightKg,
                        targetWeightKg = customization.targetWeightKg,
                        weightHistory = customization.weightHistory,
                        weightUnit = customization.weightUnit,
                        onOpenWeighIn = { showWeighInSheet = true },
                        modifier = Modifier.coachmarkTarget(com.example.ui.components.CoachmarkStep.SHARE)
                    )
                }

                // 5. CHARYA MOMENTUM (Tap-to-expand minimal card)
                item(key = "home_charya_mini_heatmap") {
                    TapToExpandCard(
                        title = "Charya Momentum",
                        subtitle = "$habitsDoneToday/${todayHabits.size} habits done · ${charyaTopStreakDays}d streak",
                        icon = Icons.Filled.VerifiedUser,
                        iconTint = vc.accent,
                        expanded = charyaMomentumExpanded,
                        onToggleExpand = { charyaMomentumExpanded = !charyaMomentumExpanded },
                        trailingBadge = "${habitsDoneToday}/${todayHabits.size}",
                        headerTestTag = "home_charya_momentum_toggle"
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (unifiedDisciplineDays.isNotEmpty()) {
                                UnifiedDisciplineHeatmap(
                                    days = unifiedDisciplineDays,
                                    compact = true,
                                    title = "3-IN-1 DISCIPLINE HEATMAP",
                                    testTag = "home_unified_discipline_heatmap"
                                )
                            }
                            HomeCharyaMiniHeatmapCard(
                                habits = habits,
                                todayCal = todayCal,
                                todayKey = todayKey,
                                streakDays = charyaTopStreakDays,
                                onToggleHabit = onToggleHabit,
                                onOpenCharya = { onNavigate(ModuleName.Charya) }
                            )
                        }
                    }
                }

                // 6. TODAY'S CHECKLIST (Tap-to-expand minimal card)
                item(key = "home_checklist_card") {
                    val completedTodos = todoTasks.count { it.completed }
                    TapToExpandCard(
                        title = "Today's Checklist",
                        subtitle = if (todoTasks.isEmpty()) "Tap to add focus tasks" else "$completedTodos/${todoTasks.size} completed · $todoXp XP",
                        icon = Icons.Filled.Check,
                        iconTint = vc.green,
                        expanded = checklistExpanded,
                        onToggleExpand = { checklistExpanded = !checklistExpanded },
                        trailingBadge = "$completedTodos/${todoTasks.size}",
                        headerTestTag = "home_checklist_toggle"
                    ) {
                        ChecklistCard(
                            tasks = todoTasks,
                            totalXp = todoXp,
                            remindersEnabled = todoRemindersEnabled,
                            onAddTask = onAddTodoTask,
                            onToggleTask = onToggleTodoTask,
                            onDeleteTask = onDeleteTodoTask,
                            onToggleReminders = onToggleTodoReminders
                        )
                    }
                }

                // 7. PULSE & INSIGHTS BENTO DECK (Tap-to-expand minimal overview)
                item(key = "home_ordered_bento_section") {
                    TapToExpandCard(
                        title = "Pulse & Deep Metrics",
                        subtitle = "$statusLabel readiness · Fuel, Steps, Rituals & Insights",
                        icon = Icons.Filled.BarChart,
                        iconTint = vc.accent,
                        expanded = pulseBentoExpanded,
                        onToggleExpand = { pulseBentoExpanded = !pulseBentoExpanded },
                        trailingBadge = "$readinessScore%",
                        headerTestTag = "home_pulse_bento_toggle"
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
        @Composable
        fun RenderFuelBentoCard(cardModifier: Modifier) {
            LumaBentoCard(
                modifier = cardModifier.testTag("shortcut_nutrition"),
                onClick = {
                    haptics.tap()
                    onNavigate(ModuleName.Nutrition)
                },
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "FUEL",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted
                    )
                    IosIconTile(
                        icon = Icons.Filled.Restaurant,
                        backgroundColor = vc.green,
                        size = 30.dp,
                        iconSize = 15.dp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = numberFmt.format(todaysCalories),
                    style = MaterialTheme.typography.headlineMedium,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = "/ ${numberFmt.format(calorieTarget)} kcal",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted,
                    maxLines = 1
                )
                if (todayCaloriesBurned > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.testTag("home_fuel_active_burn")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Active burn",
                            tint = vc.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "-${numberFmt.format(todayCaloriesBurned)} burned",
                            style = MaterialTheme.typography.labelSmall,
                            color = com.example.ui.theme.readableAccentText(vc.accent, vc.isDark),
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    MiniVerticalMacroBar("P", todaysProtein.toFloat() / proteinTarget.coerceAtLeast(1), vc.amber, Modifier.weight(1f))
                    MiniVerticalMacroBar("C", todaysCarbs.toFloat() / carbsTarget.coerceAtLeast(1), vc.blue, Modifier.weight(1f))
                    MiniVerticalMacroBar("F", todaysFats.toFloat() / fatsTarget.coerceAtLeast(1), vc.purple, Modifier.weight(1f))
                }
            }
        }

        @Composable
        fun RenderRecoveryBentoCard(cardModifier: Modifier) {
            LumaBentoCard(
                modifier = cardModifier.testTag("shortcut_wellness"),
                onClick = {
                    haptics.tap()
                    onNavigate(ModuleName.Wellness)
                },
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RECOVERY",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted
                    )
                    IosIconTile(
                        icon = Icons.Filled.Favorite,
                        backgroundColor = vc.rose,
                        size = 30.dp,
                        iconSize = 15.dp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = latestWellness?.let { "${it.sleepHours}h" } ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    color = vc.foreground,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = latestWellness?.mood ?: "Check in",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(18.dp))
                val waterFraction = latestWellness?.let {
                    (it.effectiveWaterLiters / it.effectiveWaterTargetLiters).toFloat().coerceIn(0f, 1f)
                } ?: 0f
                val waterSegments = (waterFraction * 8f).roundToInt().coerceIn(0, 8)
                LumaSegmentedProgressBar(
                    completed = waterSegments,
                    total = 8,
                    activeColor = vc.cyan
                )
            }
        }

        val visibleOrderedCards = remember(customization.homeCardOrder, customization.hiddenHomeCards) {
            customization.orderedHomeCards().filter { customization.isHomeCardVisible(it) }
        }
        val compactPairKeys = setOf(AppCustomization.HOME_CARD_FUEL, AppCustomization.HOME_CARD_RECOVERY)
        var cardIdx = 0
        while (cardIdx < visibleOrderedCards.size) {
            val currentKey = visibleOrderedCards[cardIdx]
            val nextKey = visibleOrderedCards.getOrNull(cardIdx + 1)

            // Pair Fuel & Recovery side-by-side when adjacent in user order
            if (currentKey in compactPairKeys && nextKey != null && nextKey in compactPairKeys) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    listOf(currentKey, nextKey).forEach { pairKey ->
                        if (pairKey == AppCustomization.HOME_CARD_FUEL) {
                            RenderFuelBentoCard(Modifier.weight(1f))
                        } else {
                            RenderRecoveryBentoCard(Modifier.weight(1f))
                        }
                    }
                }
                cardIdx += 2
                continue
            }

            when (currentKey) {
                AppCustomization.HOME_CARD_READINESS -> {
                    LumaBentoCard(
                        accentHighlight = true,
                        cornerRadius = 26.dp,
                        contentPadding = PaddingValues(16.dp),
                        onClick = if (useBiometricReadiness) ({ haptics.tap(); onNavigate(ModuleName.Wellness) }) else null,
                        modifier = Modifier.testTag("home_daily_overview_card")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = vc.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isHealthConnectBacked) "READINESS · HEALTH CONNECT" else "READINESS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vc.muted
                                )
                            }
                            PillBadge(
                                text = "$statusLabel · ${unifiedReadiness.availableSignals}/4",
                                accentColor = if (readinessScore >= 80) vc.green else if (readinessScore >= 40) vc.accent else vc.red
                            )
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            LumaArcGauge(
                                progressFraction = readinessScore / 100f,
                                scoreText = "$readinessScore",
                                caption = unifiedReadiness.suggestion,
                                accentColor = vc.accent,
                                size = 180.dp
                            )
                        }
                        Text(
                            text = unifiedReadiness.activeWeightSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                                .testTag("home_readiness_signal_summary")
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(vc.surfaceElevated)
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HeroMicroStat(
                                value = "$taskCount/${dashboardTasks.size}",
                                label = "Rituals",
                                modifier = Modifier.weight(1f)
                            )
                            Box(modifier = Modifier.width(1.dp).height(26.dp).background(vc.border))
                            HeroMicroStat(
                                value = numberFmt.format(stepLog.steps),
                                label = "Steps",
                                modifier = Modifier.weight(1f)
                            )
                            Box(modifier = Modifier.width(1.dp).height(26.dp).background(vc.border))
                            HeroMicroStat(
                                value = numberFmt.format(todaysCalories),
                                label = "Kcal",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (customization.isHomeCardVisible(AppCustomization.HOME_CARD_TRAIN) ||
                            customization.isHomeCardVisible(AppCustomization.HOME_CARD_FUEL)
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (customization.isHomeCardVisible(AppCustomization.HOME_CARD_TRAIN)) {
                                    HeroActionPill(
                                        label = "Workout",
                                        icon = Icons.Filled.AutoAwesome,
                                        invertedWhite = true,
                                        onClick = {
                                            haptics.tap()
                                            onNavigate(ModuleName.Train)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("home_hero_ai_workout")
                                    )
                                }
                                if (customization.isHomeCardVisible(AppCustomization.HOME_CARD_FUEL)) {
                                    HeroActionPill(
                                        label = "Meal",
                                        icon = Icons.Filled.AutoAwesome,
                                        invertedWhite = false,
                                        onClick = {
                                            haptics.tap()
                                            onNavigate(ModuleName.Nutrition)
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("home_hero_ai_meal")
                                    )
                                }
                            }
                        }
                    }
                }

                AppCustomization.HOME_CARD_STEPS -> {
                    LumaBentoCard(
                        onClick = {
                            haptics.tap()
                            onNavigate(ModuleName.Steps)
                        },
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.testTag("shortcut_steps")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "STEP CURVE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vc.muted
                                )
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = numberFmt.format(stepLog.steps),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = vc.foreground,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "/ ${numberFmt.format(stepLog.target)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.muted,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                            }
                            IosIconTile(
                                icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                                backgroundColor = vc.cyan,
                                size = 36.dp,
                                iconSize = 18.dp
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        LumaSmoothAreaChart(
                            values = trendValues,
                            labels = trendLabels,
                            lineColor = vc.accent,
                            height = 92.dp
                        )
                    }
                }

                AppCustomization.HOME_CARD_FUEL -> RenderFuelBentoCard(Modifier.fillMaxWidth())

                AppCustomization.HOME_CARD_RECOVERY -> RenderRecoveryBentoCard(Modifier.fillMaxWidth())

                AppCustomization.HOME_CARD_CHARYA -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        EditorialSectionHeader(
                            title = "Rituals",
                            kicker = "CORE DISCIPLINE",
                            accentColor = vc.accent,
                            trailing = "$taskCount/${dashboardTasks.size}"
                        )

                        LumaBentoCard(
                            modifier = Modifier.testTag("home_daily_progress_card"),
                            contentPadding = PaddingValues(vertical = 6.dp)
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                LumaSegmentedProgressBar(
                                    completed = taskCount,
                                    total = dashboardTasks.size,
                                    activeColor = vc.accent
                                )
                            }

                            dashboardTasks.forEachIndexed { index, task ->
                                key(task.id) {
                                val done = task.name in completedTasks
                                val taskTint = when (task.category) {
                                    ModuleName.Train -> vc.orange
                                    ModuleName.Grow -> vc.purple
                                    ModuleName.Charya -> vc.accent
                                    ModuleName.Wellness -> vc.rose
                                    else -> vc.accent
                                }
                                val tickMotion = rememberTactileTickMotion(
                                    checked = done,
                                    dimmedAlpha = 0.64f,
                                    label = "home_ritual_${task.id}"
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 54.dp)
                                        .graphicsLayer {
                                            scaleX = tickMotion.rowScale
                                            scaleY = tickMotion.rowScale
                                        }
                                        .padding(horizontal = 16.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer { alpha = tickMotion.contentAlpha }
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                haptics.tap()
                                                onNavigate(task.category)
                                            }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        IosIconTile(
                                            icon = task.icon,
                                            backgroundColor = if (done) vc.green else taskTint,
                                            size = 34.dp,
                                            iconSize = 16.dp
                                        )
                                        Text(
                                            text = task.name,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (done) vc.muted else vc.foreground,
                                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                                        )
                                    }

                                    TactileTickBadge(
                                        checked = done,
                                        motion = tickMotion,
                                        checkedContainerColor = vc.accent,
                                        uncheckedContainerColor = Color.Transparent,
                                        checkedBorderColor = vc.accent,
                                        uncheckedBorderColor = vc.border,
                                        checkedIconTint = vc.onAccent,
                                        badgeSize = 28.dp,
                                        haloContainerSize = 48.dp,
                                        iconSize = 15.dp,
                                        borderWidth = 1.5.dp,
                                        contentDescription = if (done) "Undo ${task.name}" else "Complete ${task.name}",
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .testTag("task_toggle_${task.id}")
                                            .clickable {
                                                val completesAll = !done && (taskCount + 1) >= dashboardTasks.size
                                                triggerTactileTickHaptic(
                                                    haptics = haptics,
                                                    platformHaptics = platformHaptics,
                                                    nowChecked = !done,
                                                    isMilestone = completesAll
                                                )
                                                onToggleTask(task.name)
                                            }
                                    )
                                }
                                if (index < dashboardTasks.lastIndex) {
                                    IosHairlineDivider(insetStart = 62.dp)
                                }
                                }
                            }
                        }
                    }
                }
            }
            cardIdx += 1
        }

        // 7. BOTTOM 2-COLUMN GROWTH & ANALYTICS BENTO ROW
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            LumaBentoCard(
                modifier = Modifier
                    .weight(1f)
                    .testTag("shortcut_grow"),
                onClick = {
                    haptics.tap()
                    onNavigate(ModuleName.Grow)
                },
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IosIconTile(icon = Icons.AutoMirrored.Filled.MenuBook, backgroundColor = vc.purple, size = 34.dp, iconSize = 17.dp)
                    Text(
                        text = if (goals.isNotEmpty()) "$completedGoals/${goals.size}" else "0",
                        style = MaterialTheme.typography.titleSmall,
                        color = vc.muted
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Growth", style = MaterialTheme.typography.titleLarge, color = vc.foreground)
                Spacer(modifier = Modifier.height(10.dp))
                LinearAccentProgress(
                    progressFraction = if (goals.isNotEmpty()) completedGoals.toFloat() / goals.size.toFloat() else 0f,
                    color = vc.purple,
                    height = 5.dp
                )
            }

            LumaBentoCard(
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_next_step_card"),
                onClick = {
                    haptics.tap()
                    onNavigate(ModuleName.Insights)
                },
                contentPadding = PaddingValues(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IosIconTile(icon = Icons.Filled.BarChart, backgroundColor = vc.accent, size = 34.dp, iconSize = 17.dp)
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Open Insights",
                        tint = vc.muted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("Insights", style = MaterialTheme.typography.titleLarge, color = vc.foreground)
                Spacer(modifier = Modifier.height(10.dp))
                LinearAccentProgress(
                    progressFraction = readinessScore / 100f,
                    color = vc.accent,
                    height = 5.dp
                )
            }
        }
                    }
                    }
                }
            }

            // 3. PINNED TOP UTILITY BAR (GPU-accelerated title, geometric V emblem & avatar morph)
            HomeUtilityTopBar(
                compactTitle = workspaceTitle,
                collapseProgressProvider = { collapseProgress },
                profilePhotoPath = profilePhotoPath,
                displayName = fullDisplayName,
                aacharyaWaitlist = aacharyaWaitlist,
                onOpenExplore = onOpenExplore,
                onOpenAacharya = onOpenAacharya,
                onOpenProfile = onOpenProfile,
                tapasyaTapCount = tapasyaTapTimestamps.size,
                tapasyaUnlocked = tapasyaUnlocked,
                onTapGeometricEmblem = handleGeometricEmblemTap,
                customization = customization,
                isPro = isPro,
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // 4. TAPASYA MODE EASTER EGG OVERLAY CARD (7 rapid taps on geometric V emblem)
            AnimatedVisibility(
                visible = tapasyaCardVisible,
                enter = fadeIn(tween(220)) + slideInVertically(
                    initialOffsetY = { -it / 2 },
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                ),
                exit = fadeOut(tween(160)) + slideOutVertically(
                    targetOffsetY = { -it / 2 },
                    animationSpec = tween(180)
                ),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
            ) {
                TapasyaModeEasterEggCard(
                    xpNewlyAwarded = tapasyaXpNewlyAwarded,
                    onDismiss = {
                        haptics.tap()
                        tapasyaCardVisible = false
                    }
                )
            }
        }
    }

    if (showWeighInSheet) {
        QuickWeighInSheet(
            initialWeightKg = customization.bodyWeightKg,
            initialTargetWeightKg = customization.targetWeightKg,
            weightUnit = customization.weightUnit,
            onSave = { weightKg, targetKg ->
                onLogBodyWeight(weightKg, targetKg)
            },
            onDismiss = { showWeighInSheet = false }
        )
    }
}

@Composable
private fun CalendarQuickChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = vc.surfaceElevated,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                tint = vc.accent,
                modifier = Modifier.size(13.dp)
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = vc.foreground,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = vc.foreground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HeroMicroStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = vc.foreground,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = vc.muted
        )
    }
}

@Composable
private fun MiniVerticalMacroBar(
    label: String,
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val clamped = fraction.coerceIn(0.12f, 1f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .weight(1f)
                .clip(RoundedCornerShape(999.dp))
                .background(vc.surfaceField),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(clamped)
                    .clip(RoundedCornerShape(999.dp))
                    .background(color)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
    }
}

@Composable
private fun HeroActionPill(
    label: String,
    icon: ImageVector,
    invertedWhite: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val container = when {
        invertedWhite && vc.isDark -> vc.foreground
        invertedWhite && !vc.isDark -> vc.foreground
        else -> vc.accent
    }
    val content = when {
        invertedWhite -> vc.background
        else -> vc.onAccent
    }

    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(999.dp),
        color = container,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = content,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun HomeFirstWinChecklistCard(
    workoutDone: Boolean,
    mealDone: Boolean,
    habitDone: Boolean,
    weighInDone: Boolean,
    onStartTrain: () -> Unit,
    onStartFuel: () -> Unit,
    onStartCharya: () -> Unit,
    onStartWeighIn: () -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val doneCount = listOf(workoutDone, mealDone, habitDone, weighInDone).count { it }

    LumaBentoCard(
        cornerRadius = 20.dp,
        accentHighlight = doneCount > 0,
        contentPadding = PaddingValues(14.dp),
        modifier = Modifier.testTag("home_starter_checklist_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "FIRST-DAY CHECKLIST · $doneCount/4",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.accent,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Fill each ring once to unlock your rhythm.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
                androidx.compose.material3.TextButton(
                    onClick = {
                        haptics.tap()
                        onDismiss()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("home_starter_checklist_dismiss")
                ) {
                    Text(
                        text = "Dismiss",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted
                    )
                }
            }

            StarterChecklistRow(
                title = "Log your first set or cardio",
                subtitle = "Fills Train ring & muscle heatmap",
                done = workoutDone,
                testTag = "home_starter_train",
                onClick = {
                    haptics.tap()
                    onStartTrain()
                }
            )
            StarterChecklistRow(
                title = "Record one meal",
                subtitle = "Fills Fuel ring & protein floor",
                done = mealDone,
                testTag = "home_starter_fuel",
                onClick = {
                    haptics.tap()
                    onStartFuel()
                }
            )
            StarterChecklistRow(
                title = "Check off one Charya habit",
                subtitle = "Starts your consistency streak",
                done = habitDone,
                testTag = "home_starter_charya",
                onClick = {
                    haptics.tap()
                    onStartCharya()
                }
            )
            StarterChecklistRow(
                title = "Save a weigh-in",
                subtitle = "Plots your weight trend curve",
                done = weighInDone,
                testTag = "home_starter_weighin",
                onClick = {
                    haptics.tap()
                    onStartWeighIn()
                }
            )
        }
    }
}

@Composable
private fun StarterChecklistRow(
    title: String,
    subtitle: String,
    done: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (done) vc.accentSoft else vc.surfaceField,
        border = BorderStroke(1.dp, if (done) vc.accent.copy(alpha = 0.4f) else vc.border),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (done) vc.accent else Color.Transparent)
                    .border(1.5.dp, if (done) vc.accent else vc.muted.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (done) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Completed",
                        tint = vc.onAccent,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (done) vc.muted else vc.foreground,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = vc.muted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}


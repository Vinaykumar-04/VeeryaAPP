package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.Habit
import com.example.data.ModuleName
import com.example.data.SplitDayPlan
import com.example.data.TrainingProfile
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

private val DeckCardBg = Color(0xFF0D0D0D)
private val DeckCardBorder = Color(0xFF1F1F1F)
private val DeckCrimson = Color(0xFFE50914)
private val DeckCrimsonEmpty = Color(0xFF1C0D0F)
private val DeckMutedText = Color(0xFF8E8E93)

data class HomeDatePillItem(
    val dateKey: String,
    val topLabel: String, // "TODAY" for first pill, else "THU", "WED"...
    val dayNumber: String,
    val isToday: Boolean,
    val hasActivity: Boolean
)

/**
 * Horizontal Today-First Date Pills strip for the Home screen.
 * Index 0 is ALWAYS Today's date on the left, followed by recent dates in reverse order.
 */
@Composable
fun HomeDatePillsRow(
    items: List<HomeDatePillItem>,
    selectedDateKey: String,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("home_date_pills_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { item ->
            val selected = item.dateKey == selectedDateKey
            val interactionSource = remember { MutableInteractionSource() }
            val pressed by interactionSource.collectIsPressedAsState()
            val scale by animateFloatAsState(
                targetValue = if (pressed) 0.93f else 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "date_pill_scale_${item.dateKey}"
            )
            val bgColor by animateColorAsState(
                targetValue = when {
                    selected -> Color(0x2AE50914)
                    vc.isDark -> DeckCardBg
                    else -> vc.surfaceElevated
                },
                animationSpec = tween(180),
                label = "date_pill_bg_${item.dateKey}"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    selected -> DeckCrimson
                    item.isToday -> DeckCrimson.copy(alpha = 0.45f)
                    vc.isDark -> DeckCardBorder
                    else -> vc.border
                },
                animationSpec = tween(180),
                label = "date_pill_border_${item.dateKey}"
            )
            val topColor by animateColorAsState(
                targetValue = when {
                    selected -> DeckCrimson
                    item.isToday -> DeckCrimson.copy(alpha = 0.85f)
                    else -> DeckMutedText
                },
                animationSpec = tween(180),
                label = "date_pill_top_${item.dateKey}"
            )

            val pillShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .width(if (item.isToday) 64.dp else 54.dp)
                    .height(64.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(pillShape)
                    .background(bgColor)
                    .border(BorderStroke(1.dp, borderColor), pillShape)
                    .testTag(if (item.isToday) "home_date_pill_today" else "home_date_pill_${item.dateKey}")
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        haptics.select()
                        onSelectDate(item.dateKey)
                    }
                    .padding(vertical = 7.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.topLabel,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp,
                    color = topColor,
                    maxLines = 1
                )
                Text(
                    text = item.dayNumber,
                    fontSize = 18.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected || vc.isDark) Color.White else vc.foreground,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                item.hasActivity && selected -> Color.White
                                item.hasActivity -> DeckCrimson
                                else -> Color.Transparent
                            }
                        )
                )
            }
        }
    }
}

data class HomeRingMetric(
    val label: String,
    val valueLabel: String,
    val progress: Float,
    val color: Color,
    val icon: ImageVector,
    val module: ModuleName
)

/**
 * Live 4-Pillar Daily Rings Card (Charya · Train · Fuel · Steps)
 * Renders smoothly animated concentric arcs with direct tap-to-open navigation.
 */
@Composable
fun HomeDailyRingsCard(
    charyaProgress: Float,
    charyaLabel: String,
    trainProgress: Float,
    trainLabel: String,
    fuelProgress: Float,
    fuelLabel: String,
    stepsProgress: Float,
    stepsLabel: String,
    onNavigate: (ModuleName) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val metrics = remember(
        charyaProgress, charyaLabel, trainProgress, trainLabel,
        fuelProgress, fuelLabel, stepsProgress, stepsLabel, vc
    ) {
        listOf(
            HomeRingMetric("Charya", charyaLabel, charyaProgress, DeckCrimson, Icons.Filled.LocalFireDepartment, ModuleName.Charya),
            HomeRingMetric("Train", trainLabel, trainProgress, vc.orange, Icons.Filled.FitnessCenter, ModuleName.Train),
            HomeRingMetric("Fuel", fuelLabel, fuelProgress, vc.green, Icons.Filled.Restaurant, ModuleName.Nutrition),
            HomeRingMetric("Steps", stepsLabel, stepsProgress, vc.cyan, Icons.AutoMirrored.Filled.DirectionsWalk, ModuleName.Steps)
        )
    }

    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = if (vc.isDark) DeckCardBg else vc.surfaceElevated
    val cardBorder = if (vc.isDark) DeckCardBorder else vc.border

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBg)
            .border(BorderStroke(1.dp, cardBorder), cardShape)
            .testTag("home_daily_rings_card")
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "DAILY RINGS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = DeckMutedText
            )
            val overallPct = (
                (charyaProgress.coerceIn(0f, 1f) +
                    trainProgress.coerceIn(0f, 1f) +
                    fuelProgress.coerceIn(0f, 1f) +
                    stepsProgress.coerceIn(0f, 1f)) / 4f * 100f
                ).roundToInt()
            Text(
                text = "$overallPct% COMPLETE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (overallPct >= 80) vc.green else DeckCrimson
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            metrics.forEach { ring ->
                val animatedSweep by animateFloatAsState(
                    targetValue = ring.progress.coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                    label = "home_ring_${ring.label}"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("home_ring_${ring.label.lowercase()}")
                        .clickable {
                            haptics.select()
                            onNavigate(ring.module)
                        }
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier.size(56.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(54.dp)) {
                            val strokeW = 5.5.dp.toPx()
                            val inset = strokeW / 2f
                            val arcSize = Size(size.width - strokeW, size.height - strokeW)
                            drawArc(
                                color = ring.color.copy(alpha = 0.16f),
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(inset, inset),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            if (animatedSweep > 0.01f) {
                                drawArc(
                                    color = ring.color,
                                    startAngle = -90f,
                                    sweepAngle = (animatedSweep * 360f).coerceAtLeast(10f),
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }
                        }
                        Icon(
                            imageVector = ring.icon,
                            contentDescription = ring.label,
                            tint = if (ring.progress > 0f) ring.color else DeckMutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = ring.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (vc.isDark) Color.White else vc.foreground,
                        maxLines = 1
                    )
                    Text(
                        text = ring.valueLabel,
                        fontSize = 10.sp,
                        color = DeckMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Compact Red Charya Mini-Heatmap & 1-Tap Habit Check-off Card on Home.
 */
@Composable
fun HomeCharyaMiniHeatmapCard(
    habits: List<Habit>,
    todayCal: Calendar,
    todayKey: String,
    streakDays: Int,
    onToggleHabit: (String) -> Unit,
    onOpenCharya: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val weekCount = 12
    val totalHabits = habits.size.coerceAtLeast(1)

    val weekColumns = remember(habits, todayKey) {
        val currentDow = todayCal.get(Calendar.DAY_OF_WEEK) - 1
        val currentWeekSunday = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -currentDow)
        }
        val firstWeekSunday = (currentWeekSunday.clone() as Calendar).apply {
            add(Calendar.WEEK_OF_YEAR, -(weekCount - 1))
        }
        val completionCountsByDate = mutableMapOf<String, Int>()
        habits.forEach { habit ->
            habit.completions.forEach { d ->
                completionCountsByDate[d] = (completionCountsByDate[d] ?: 0) + 1
            }
        }
        (0 until weekCount).map { wIdx ->
            (0..6).map { dIdx ->
                val cal = (firstWeekSunday.clone() as Calendar).apply {
                    add(Calendar.WEEK_OF_YEAR, wIdx)
                    add(Calendar.DAY_OF_YEAR, dIdx)
                }
                val key = DateUtils.localDateKey(cal)
                val hits = completionCountsByDate[key] ?: 0
                val ratio = if (habits.isEmpty()) 0f else (hits.toFloat() / totalHabits).coerceIn(0f, 1f)
                Triple(key, key == todayKey, if (key > todayKey) -1f else ratio)
            }
        }
    }

    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = if (vc.isDark) DeckCardBg else vc.surfaceElevated
    val cardBorder = if (vc.isDark) DeckCardBorder else vc.border

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBg)
            .border(BorderStroke(1.dp, cardBorder), cardShape)
            .testTag("home_charya_mini_heatmap_card")
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptics.tap()
                        onOpenCharya()
                    }
                ),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.LocalFireDepartment,
                    contentDescription = "Charya streak",
                    tint = DeckCrimson,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Charya Pulse",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (vc.isDark) Color.White else vc.foreground
                )
                if (streakDays > 0) {
                    Text(
                        text = "· ${streakDays}d",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = DeckCrimson
                    )
                }
            }
            Text(
                text = "Heatmap →",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = DeckMutedText
            )
        }

        // Compact 12-week x 7-row red contribution pulse grid
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gap = 3.dp
            val tileSize = ((maxWidth - gap * (weekCount - 1)) / weekCount).coerceIn(10.dp, 22.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                weekColumns.forEach { col ->
                    Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                        col.forEach { (_, isToday, ratio) ->
                            val tileColor = when {
                                ratio < 0f -> Color(0xFF10090A)
                                ratio <= 0f -> DeckCrimsonEmpty
                                ratio < 0.45f -> Color(0xFF6B1218)
                                ratio < 0.85f -> Color(0xFFB91C1C)
                                else -> DeckCrimson
                            }
                            val tileShape = RoundedCornerShape(3.dp)
                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .clip(tileShape)
                                    .background(tileColor)
                                    .then(
                                        if (isToday) Modifier.border(BorderStroke(1.dp, Color.White), tileShape)
                                        else Modifier
                                    )
                            )
                        }
                    }
                }
            }
        }

        // One-tap today's habit pills (or quick "+ Add Habit" CTA)
        if (habits.isEmpty()) {
            Surface(
                onClick = {
                    haptics.tap()
                    onOpenCharya()
                },
                shape = RoundedCornerShape(12.dp),
                color = Color(0x1FE50914),
                border = BorderStroke(1.dp, DeckCrimson.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .testTag("home_charya_add_first_habit")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add habit",
                        tint = DeckCrimson,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Create First Habit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                habits.take(5).forEach { habit ->
                    val done = todayKey in habit.completions
                    val pillBg by animateColorAsState(
                        targetValue = if (done) DeckCrimson else Color(0xFF171719),
                        animationSpec = tween(180),
                        label = "home_habit_bg_${habit.id}"
                    )
                    val pillBorder by animateColorAsState(
                        targetValue = if (done) DeckCrimson else Color(0xFF2B2B30),
                        animationSpec = tween(180),
                        label = "home_habit_border_${habit.id}"
                    )
                    val pillScale by animateFloatAsState(
                        targetValue = if (done) 1.02f else 1f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                        label = "home_habit_scale_${habit.id}"
                    )
                    Surface(
                        onClick = {
                            val nowMs = SystemClock.elapsedRealtime()
                            if (nowMs - lastTapMs < 200L) return@Surface
                            lastTapMs = nowMs
                            triggerTactileTickHaptic(
                                haptics = haptics,
                                platformHaptics = platformHaptics,
                                nowChecked = !done,
                                isMilestone = false
                            )
                            onToggleHabit(habit.id)
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = pillBg,
                        border = BorderStroke(1.dp, pillBorder),
                        modifier = Modifier
                            .graphicsLayer {
                                scaleX = pillScale
                                scaleY = pillScale
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("home_quick_habit_${habit.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Done",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = habit.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (done) Color.White else Color(0xFFD4D4D8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Today's Workout Spotlight Card on Home.
 */
@Composable
fun HomeWorkoutSpotlightCard(
    trainingProfile: TrainingProfile,
    todayWorkoutSets: Int,
    todayKey: String = DateUtils.localDateKey(),
    onOpenTrain: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val isCompletedToday = remember(trainingProfile, todayKey) {
        trainingProfile.isTodaySplitCompleted(todayKey)
    }

    val displayedDay: SplitDayPlan? = remember(trainingProfile, todayKey) {
        if (trainingProfile.weeklySplit.isEmpty()) null
        else {
            val idx = trainingProfile.displayedSplitDayIndex(todayKey)
            trainingProfile.weeklySplit.getOrNull(idx) ?: trainingProfile.weeklySplit.firstOrNull()
        }
    }

    val kickerText = if (isCompletedToday) "WORKOUT COMPLETE" else "TODAY'S SESSION"
    val titleText = when {
        isCompletedToday -> "Your workout is complete"
        displayedDay != null -> displayedDay.dayTitle
        todayWorkoutSets > 0 -> "Session Active"
        else -> "Start Training Split"
    }
    val subtitleText = when {
        isCompletedToday -> {
            val dayLabel = displayedDay?.dayTitle ?: "Today's session"
            "$dayLabel · $todayWorkoutSets sets logged · Tap for summary"
        }
        displayedDay != null -> {
            val muscles = displayedDay.focusMuscles.take(2).joinToString(" · ").ifBlank { trainingProfile.discipline }
            "$muscles · ${displayedDay.exercises.size} moves · ${displayedDay.estimatedMinutes}m"
        }
        todayWorkoutSets > 0 -> "$todayWorkoutSets sets logged today"
        else -> "Pick your split & track form"
    }
    val ctaLabel = when {
        isCompletedToday -> "Done"
        todayWorkoutSets > 0 -> "Log"
        displayedDay != null -> "Start"
        else -> "Setup"
    }

    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = if (vc.isDark) DeckCardBg else vc.surfaceElevated
    val accentTint = if (isCompletedToday) vc.green else DeckCrimson
    val cardBorder = if (isCompletedToday) {
        vc.green.copy(alpha = 0.42f)
    } else if (vc.isDark) {
        DeckCardBorder
    } else {
        vc.border
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .background(cardBg)
            .border(BorderStroke(1.dp, cardBorder), cardShape)
            .clickable {
                haptics.tap()
                onOpenTrain()
            }
            .testTag("home_workout_spotlight_card")
            .padding(horizontal = 14.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accentTint.copy(alpha = 0.16f))
                .border(BorderStroke(1.dp, accentTint.copy(alpha = 0.45f)), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isCompletedToday) Icons.Filled.Check else Icons.Filled.FitnessCenter,
                contentDescription = if (isCompletedToday) "Workout complete" else "Today's workout",
                tint = accentTint,
                modifier = Modifier.size(21.dp)
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = kickerText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp,
                color = accentTint
            )
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (vc.isDark) Color.White else vc.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = DeckMutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Surface(
            onClick = {
                haptics.select()
                onOpenTrain()
            },
            shape = RoundedCornerShape(999.dp),
            color = accentTint,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("home_workout_spotlight_cta")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = if (isCompletedToday) Icons.Filled.Check else Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Quick Hydration (+250 ml one-tap pour) & Readiness Strip on Home.
 */
@Composable
fun HomeHydrationReadinessStrip(
    currentWaterLiters: Double,
    waterTargetLiters: Double,
    readinessScore: Int,
    sleepHours: Double?,
    onLogWaterPour: (Double) -> Unit,
    onOpenWellness: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val waterFraction = (currentWaterLiters / waterTargetLiters.coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f)
    val waterText = String.format(Locale.US, "%.2f / %.1fL", currentWaterLiters, waterTargetLiters)

    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = if (vc.isDark) DeckCardBg else vc.surfaceElevated
    val cardBorder = if (vc.isDark) DeckCardBorder else vc.border

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_hydration_readiness_strip"),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Left: One-tap Hydration card
        Column(
            modifier = Modifier
                .weight(1.35f)
                .clip(cardShape)
                .background(cardBg)
                .border(BorderStroke(1.dp, cardBorder), cardShape)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = "Hydration",
                        tint = vc.cyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = waterText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (vc.isDark) Color.White else vc.foreground
                    )
                }
                Surface(
                    onClick = {
                        haptics.select()
                        onLogWaterPour(0.25)
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.cyan.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, vc.cyan.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("home_quick_water_250ml")
                ) {
                    Text(
                        text = "+250ml",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = vc.cyan,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    )
                }
            }
            LinearAccentProgress(
                progressFraction = waterFraction,
                color = vc.cyan,
                height = 5.dp
            )
        }

        // Right: Readiness & Sleep card
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(cardShape)
                .background(cardBg)
                .border(BorderStroke(1.dp, cardBorder), cardShape)
                .clickable {
                    haptics.tap()
                    onOpenWellness()
                }
                .testTag("home_readiness_quick_tile")
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = "Readiness",
                    tint = vc.rose,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "READY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = DeckMutedText
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "$readinessScore%",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (vc.isDark) Color.White else vc.foreground
                )
                Text(
                    text = sleepHours?.let { "${it}h" } ?: "Log",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeckMutedText,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

fun buildTodayFirstDatePills(
    todayCal: Calendar,
    todayKey: String,
    activeDateKeys: Set<String>,
    count: Int = 14
): List<HomeDatePillItem> {
    val dayShortFmt = SimpleDateFormat("EEE", Locale.US)
    val dayNumFmt = SimpleDateFormat("d", Locale.US)
    return (0 until count).map { daysBack ->
        val cal = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, -daysBack)
        }
        val key = DateUtils.localDateKey(cal)
        val isToday = key == todayKey
        HomeDatePillItem(
            dateKey = key,
            topLabel = if (isToday) "TODAY" else dayShortFmt.format(cal.time).uppercase(Locale.US).take(3),
            dayNumber = dayNumFmt.format(cal.time),
            isToday = isToday,
            hasActivity = key in activeDateKeys
        )
    }
}

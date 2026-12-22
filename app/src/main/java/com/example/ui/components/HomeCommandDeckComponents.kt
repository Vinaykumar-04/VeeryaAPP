package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.lerp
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class HomeDatePillItem(
    val dateKey: String,
    val topLabel: String, // 3-letter weekday ("MON", "TUE", ...)
    val dayNumber: String,
    val isToday: Boolean,
    val hasActivity: Boolean
)

/**
 * Horizontal Today-First 7-Day Forward Date Strip for the Home screen.
 * Index 0 is ALWAYS Today on the left, followed chronologically by the next 6 days.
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
    val fitSevenRow = items.size <= 7

    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (fitSevenRow) Modifier else Modifier.horizontalScroll(rememberScrollState()))
            .testTag("home_date_pills_row"),
        horizontalArrangement = Arrangement.spacedBy(if (fitSevenRow) 6.dp else 8.dp)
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
                    selected -> vc.accent.copy(alpha = if (vc.isDark) 0.22f else 0.14f)
                    vc.isDark -> vc.surfaceElevated
                    else -> vc.surfaceElevated
                },
                animationSpec = tween(180),
                label = "date_pill_bg_${item.dateKey}"
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    selected -> vc.accent
                    item.isToday -> vc.accent.copy(alpha = 0.50f)
                    else -> vc.border
                },
                animationSpec = tween(180),
                label = "date_pill_border_${item.dateKey}"
            )
            val topColor by animateColorAsState(
                targetValue = when {
                    selected -> vc.accent
                    item.isToday -> vc.accent.copy(alpha = 0.85f)
                    else -> vc.muted
                },
                animationSpec = tween(180),
                label = "date_pill_top_${item.dateKey}"
            )

            val pillShape = RoundedCornerShape(16.dp)
            Column(
                modifier = Modifier
                    .then(if (fitSevenRow) Modifier.weight(1f) else Modifier.width(54.dp))
                    .height(64.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .clip(pillShape)
                    .background(bgColor)
                    .border(BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor), pillShape)
                    .testTag(if (item.isToday) "home_date_pill_today" else "home_date_pill_${item.dateKey}")
                    .clickable(
                        interactionSource = interactionSource,
                        indication = null
                    ) {
                        haptics.select()
                        onSelectDate(item.dateKey)
                    }
                    .padding(vertical = 7.dp, horizontal = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.topLabel,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp,
                    color = topColor,
                    maxLines = 1
                )
                Text(
                    text = item.dayNumber,
                    fontSize = 17.sp,
                    lineHeight = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) vc.foreground else vc.foreground.copy(alpha = 0.90f),
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                item.isToday -> vc.accent
                                item.hasActivity && selected -> vc.foreground
                                item.hasActivity -> vc.accent.copy(alpha = 0.75f)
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
            HomeRingMetric("Charya", charyaLabel, charyaProgress, vc.accent, Icons.Filled.LocalFireDepartment, ModuleName.Charya),
            HomeRingMetric("Train", trainLabel, trainProgress, vc.orange, Icons.Filled.FitnessCenter, ModuleName.Train),
            HomeRingMetric("Fuel", fuelLabel, fuelProgress, vc.green, Icons.Filled.Restaurant, ModuleName.Nutrition),
            HomeRingMetric("Steps", stepsLabel, stepsProgress, vc.cyan, Icons.AutoMirrored.Filled.DirectionsWalk, ModuleName.Steps)
        )
    }

    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = vc.surfaceElevated
    val cardBorder = vc.border

    val rawOverallFraction = (
        charyaProgress.coerceIn(0f, 1f) +
            trainProgress.coerceIn(0f, 1f) +
            fuelProgress.coerceIn(0f, 1f) +
            stepsProgress.coerceIn(0f, 1f)
        ) / 4f
    var overallEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        overallEntered = true
    }
    val animatedOverallFraction by animateFloatAsState(
        targetValue = if (overallEntered) rawOverallFraction else 0f,
        animationSpec = spring(
            dampingRatio = 0.78f,
            stiffness = 240f
        ),
        label = "home_rings_overall_fraction"
    )
    val overallPct = (rawOverallFraction * 100f).roundToInt()
    val displayOverallPct = (animatedOverallFraction * 100f).roundToInt().coerceIn(0, 100)
    val headerPctColor by animateColorAsState(
        targetValue = if (overallPct >= 80) vc.green else vc.accent,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "home_rings_header_pct_color"
    )
    var prevOverallPct by remember { mutableStateOf(overallPct) }
    val headerPctScale = remember { Animatable(1f) }
    LaunchedEffect(overallPct) {
        if (overallPct > prevOverallPct) {
            headerPctScale.snapTo(0.92f)
            headerPctScale.animateTo(
                targetValue = if (overallPct >= 100) 1.12f else 1.07f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            headerPctScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        prevOverallPct = overallPct
    }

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
                color = vc.muted
            )
            Text(
                text = "$displayOverallPct% COMPLETE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = headerPctColor,
                modifier = Modifier.graphicsLayer {
                    scaleX = headerPctScale.value
                    scaleY = headerPctScale.value
                }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            metrics.forEachIndexed { index, ring ->
                AnimatedHomeDailyRingItem(
                    ring = ring,
                    staggerDelayMs = index * 65L,
                    onClick = {
                        haptics.select()
                        onNavigate(ring.module)
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun AnimatedHomeDailyRingItem(
    ring: HomeRingMetric,
    staggerDelayMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val clampedProgress = ring.progress.coerceIn(0f, 1f)
    val isComplete = clampedProgress >= 0.999f

    var hasEntered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (staggerDelayMs > 0L) delay(staggerDelayMs)
        hasEntered = true
    }

    // Spring-driven arc sweep with smooth gentle settle on progress fill
    val animatedSweep by animateFloatAsState(
        targetValue = if (hasEntered) clampedProgress else 0f,
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = 240f
        ),
        label = "home_ring_sweep_${ring.label}"
    )

    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "home_ring_press_${ring.label}"
    )

    // Completion / increase recoil + spring pop + expanding halo burst
    var previousProgress by remember { mutableFloatStateOf(clampedProgress) }
    val ringPopScale = remember { Animatable(1f) }
    val iconPopScale = remember { Animatable(1f) }
    val haloScale = remember { Animatable(1f) }
    val haloAlpha = remember { Animatable(0f) }

    LaunchedEffect(clampedProgress) {
        val delta = clampedProgress - previousProgress
        val justCompleted = previousProgress < 0.999f && clampedProgress >= 0.999f
        previousProgress = clampedProgress

        if (delta > 0.005f) {
            launch {
                ringPopScale.snapTo(if (justCompleted) 0.90f else 0.94f)
                ringPopScale.animateTo(
                    targetValue = if (justCompleted) 1.13f else 1.07f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                ringPopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.68f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                iconPopScale.snapTo(0.82f)
                iconPopScale.animateTo(
                    targetValue = if (justCompleted) 1.24f else 1.14f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
                iconPopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                haloScale.snapTo(0.96f)
                haloAlpha.snapTo(if (justCompleted) 0.72f else 0.50f)
                launch {
                    haloScale.animateTo(
                        targetValue = if (justCompleted) 1.36f else 1.24f,
                        animationSpec = tween(
                            durationMillis = if (justCompleted) 540 else 420,
                            easing = FastOutSlowInEasing
                        )
                    )
                }
                haloAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = if (justCompleted) 540 else 420,
                        easing = FastOutSlowInEasing
                    )
                )
            }
        } else if (delta < -0.005f) {
            // Subtle settle when progress decreases (e.g. unchecking a habit)
            launch {
                ringPopScale.animateTo(0.96f, animationSpec = tween(durationMillis = 90))
                ringPopScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.75f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
        }
    }

    val iconTint by animateColorAsState(
        targetValue = if (clampedProgress > 0f) ring.color else vc.muted,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "home_ring_icon_tint_${ring.label}"
    )
    val completionAuraAlpha by animateFloatAsState(
        targetValue = if (hasEntered && isComplete) 0.14f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "home_ring_complete_aura_${ring.label}"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .testTag("home_ring_${ring.label.lowercase()}")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer {
                    scaleX = ringPopScale.value
                    scaleY = ringPopScale.value
                },
            contentAlignment = Alignment.Center
        ) {
            // Expanding pulse halo burst on progress increase or ring closure
            if (haloAlpha.value > 0.01f) {
                Canvas(
                    modifier = Modifier
                        .size(54.dp)
                        .graphicsLayer {
                            scaleX = haloScale.value
                            scaleY = haloScale.value
                            alpha = haloAlpha.value
                        }
                ) {
                    val haloStroke = 2.5.dp.toPx()
                    drawCircle(
                        color = ring.color,
                        radius = (size.minDimension - haloStroke) / 2f,
                        style = Stroke(width = haloStroke)
                    )
                }
            }

            Canvas(modifier = Modifier.size(54.dp)) {
                val strokeW = 5.5.dp.toPx()
                val inset = strokeW / 2f
                val arcSize = Size(size.width - strokeW, size.height - strokeW)
                val sweepDeg = (animatedSweep.coerceIn(0f, 1f) * 360f)

                // Soft interior aura bloom when a pillar hits 100%
                if (completionAuraAlpha > 0.005f) {
                    drawCircle(
                        color = ring.color.copy(alpha = completionAuraAlpha),
                        radius = (size.minDimension - strokeW * 1.4f) / 2f
                    )
                }

                // Track
                drawArc(
                    color = ring.color.copy(alpha = 0.16f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                )

                if (sweepDeg > 1f) {
                    // Subtle soft luminous halo stroke beneath active arc
                    drawArc(
                        color = ring.color.copy(alpha = if (isComplete) 0.30f else 0.16f),
                        startAngle = -90f,
                        sweepAngle = sweepDeg.coerceAtLeast(10f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokeW + 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Crisp foreground progress arc
                    drawArc(
                        color = ring.color,
                        startAngle = -90f,
                        sweepAngle = sweepDeg.coerceAtLeast(10f),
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
                tint = iconTint,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer {
                        scaleX = iconPopScale.value
                        scaleY = iconPopScale.value
                    }
            )
        }
        Text(
            text = ring.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = vc.foreground,
            maxLines = 1
        )
        Text(
            text = ring.valueLabel,
            fontSize = 10.sp,
            color = vc.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    val cardBg = vc.surfaceElevated
    val cardBorder = vc.border
    val futureTileColor = vc.surfaceField.copy(alpha = 0.45f)
    val emptyTileColor = vc.surfaceField
    val lowTileColor = lerp(vc.surfaceField, vc.accent, 0.35f)
    val midTileColor = lerp(vc.surfaceField, vc.accent, 0.70f)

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
                    tint = vc.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Charya Pulse",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                if (streakDays > 0) {
                    Text(
                        text = "· ${streakDays}d",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent
                    )
                }
            }
            Text(
                text = "Heatmap →",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = vc.muted
            )
        }

        // Compact 12-week x 7-row accent contribution pulse grid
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
                                ratio < 0f -> futureTileColor
                                ratio <= 0f -> emptyTileColor
                                ratio < 0.45f -> lowTileColor
                                ratio < 0.85f -> midTileColor
                                else -> vc.accent
                            }
                            val tileShape = RoundedCornerShape(3.dp)
                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .clip(tileShape)
                                    .background(tileColor)
                                    .then(
                                        if (isToday) Modifier.border(BorderStroke(1.dp, vc.foreground), tileShape)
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
                color = vc.accent.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.5f)),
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
                        tint = vc.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Create First Habit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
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
                        targetValue = if (done) vc.accent else vc.surfaceField,
                        animationSpec = tween(180),
                        label = "home_habit_bg_${habit.id}"
                    )
                    val pillBorder by animateColorAsState(
                        targetValue = if (done) vc.accent else vc.border,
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
                                    tint = vc.onAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = habit.title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (done) vc.onAccent else vc.foreground.copy(alpha = 0.88f),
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
    val cardBg = vc.surfaceElevated
    val accentTint = if (isCompletedToday) vc.green else vc.accent
    val cardBorder = if (isCompletedToday) {
        vc.green.copy(alpha = 0.42f)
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
                color = vc.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = vc.muted,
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
                    tint = vc.onAccent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = vc.onAccent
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
    readinessBandLabel: String? = null,
    readinessSignalSummary: String? = null,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val waterFraction = (currentWaterLiters / waterTargetLiters.coerceAtLeast(0.5)).toFloat().coerceIn(0f, 1f)
    val waterText = String.format(Locale.US, "%.2f / %.1fL", currentWaterLiters, waterTargetLiters)

    val cardShape = RoundedCornerShape(20.dp)
    val cardBg = vc.surfaceElevated
    val cardBorder = vc.border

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
                        color = vc.foreground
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
                    text = readinessBandLabel?.uppercase(Locale.US) ?: "READY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
                    color = vc.foreground
                )
                Text(
                    text = sleepHours?.let { "${it}h" } ?: "Log",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
            if (!readinessSignalSummary.isNullOrBlank()) {
                Text(
                    text = readinessSignalSummary,
                    fontSize = 9.sp,
                    color = vc.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

fun buildTodayFirstDatePills(
    todayCal: Calendar,
    todayKey: String,
    activeDateKeys: Set<String>,
    count: Int = 7
): List<HomeDatePillItem> {
    val dayShortFmt = SimpleDateFormat("EEE", Locale.US)
    val dayNumFmt = SimpleDateFormat("d", Locale.US)
    return (0 until count).map { daysForward ->
        val cal = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, daysForward)
        }
        val key = DateUtils.localDateKey(cal)
        val isToday = key == todayKey
        HomeDatePillItem(
            dateKey = key,
            topLabel = dayShortFmt.format(cal.time).uppercase(Locale.US).take(3),
            dayNumber = dayNumFmt.format(cal.time),
            isToday = isToday,
            hasActivity = key in activeDateKeys
        )
    }
}

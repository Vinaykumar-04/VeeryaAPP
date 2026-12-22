package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.data.AppConstants
import com.example.data.DateUtils
import com.example.data.DefaultSupplements
import com.example.data.DomainLogic
import com.example.data.FoodLog
import com.example.data.NutritionGoal
import com.example.data.SupplementItem
import com.example.data.SupplementLog
import com.example.ui.components.FuelSupplementStackCard
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaArcGauge
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.BodyMetricsQuestionsSheet
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.SmartQuotaChip
import com.example.ui.components.StyledTextField
import com.example.ui.components.formatCompactBodyChip
import com.example.ui.components.sanitizeDecimalInput
import com.example.ui.components.sanitizeIntInput
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import com.example.viewmodel.AiFoodState
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

private data class PlanPresetMeta(
    val key: String,
    val description: String,
    val icon: ImageVector
)

private val planPresets = listOf(
    PlanPresetMeta("Cut", "Deficit · high protein", Icons.Filled.Bolt),
    PlanPresetMeta("Bulk", "Lean surplus", Icons.Filled.Eco),
    PlanPresetMeta("Fat Loss", "Aggressive deficit", Icons.Filled.TrackChanges),
    PlanPresetMeta("Maintenance", "Balanced recomp", Icons.Filled.Scale)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NutritionScreen(
    foodLogs: List<FoodLog>,
    nutritionGoal: NutritionGoal?,
    aiFoodState: AiFoodState,
    onCalculateFoodAi: (query: String, mealType: String) -> Unit,
    onClearAiFoodState: () -> Unit,
    onAddFood: (name: String, calories: Int, protein: Int, carbs: Int, fats: Int, mealType: String) -> Unit,
    onDeleteFood: (String) -> Unit,
    onUpdateGoal: (NutritionGoal) -> Unit,
    todayCaloriesBurned: Int = 0,
    gender: String = "",
    ageYears: Int = 0,
    heightCm: Double = 0.0,
    bodyWeightKg: Double = com.example.data.WorkoutConstraints.DEFAULT_BODY_WEIGHT_KG,
    weightUnit: String = "kg",
    onUpdateBodyWeightKg: (Double) -> Unit = {},
    onUpdateBodyMetrics: (gender: String, ageYears: Int, heightCm: Double, weightKg: Double) -> Unit = { _, _, _, w -> onUpdateBodyWeightKg(w) },
    isPro: Boolean = false,
    remainingSmartUsesToday: Int = 5,
    dailySmartAllowanceToday: Int = 5,
    onOpenPaywall: (String?) -> Unit = {},
    supplements: List<SupplementItem> = DefaultSupplements.defaults(),
    supplementLogs: List<SupplementLog> = emptyList(),
    onToggleSupplementTaken: (String) -> Unit = {},
    onAddSupplement: (SupplementItem) -> Unit = {},
    onUpdateSupplement: (SupplementItem) -> Unit = {},
    onMoveSupplement: (supplementId: String, direction: Int) -> Unit = { _, _ -> },
    onDeleteSupplement: (String) -> Unit = {},
    onRestoreDefaultSupplements: () -> Unit = {},
    onUpdateSupplementReminder: (supplementId: String, enabled: Boolean, hour: Int, minute: Int) -> Unit = { _, _, _, _ -> },
    customization: com.example.data.AppCustomization = com.example.data.AppCustomization(),
    localFoods: List<com.example.data.core.LocalFoodItem> = emptyList(),
    savedRecipes: List<com.example.data.SavedMealRecipe> = emptyList(),
    onSaveRecipe: (com.example.data.SavedMealRecipe) -> Unit = {},
    onDeleteRecipe: (String) -> Unit = {},
    onStatusMessage: (String) -> Unit = {}
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var dayEpoch by remember { mutableIntStateOf(0) }
    var lastObservedDateKey by remember { mutableStateOf(DateUtils.localDateKey()) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val latestKey = DateUtils.localDateKey()
                if (latestKey != lastObservedDateKey) {
                    lastObservedDateKey = latestKey
                    dayEpoch++
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var lastAddFoodAtMs by remember { mutableLongStateOf(0L) }
    val today = remember(dayEpoch) { DateUtils.localDateKey() }
    val todaysLogs = remember(foodLogs, today) { foodLogs.filter { it.date == today } }
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    var activeMeal by remember { mutableStateOf(AppConstants.MEAL_TYPES.first()) }
    var customMealSlots by remember { mutableStateOf<List<String>>(emptyList()) }
    var showCustomMealSheet by remember { mutableStateOf(false) }
    var foodName by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatsText by remember { mutableStateOf("") }
    var servingGrams by remember { mutableIntStateOf(100) }
    var baseServingGrams by remember { mutableIntStateOf(100) }
    var baseCalories by remember { mutableStateOf<Int?>(null) }
    var baseProtein by remember { mutableStateOf<Int?>(null) }
    var baseCarbs by remember { mutableStateOf<Int?>(null) }
    var baseFats by remember { mutableStateOf<Int?>(null) }
    var offlineMealResult by remember { mutableStateOf<com.example.domain.LocalMealParseResult?>(null) }

    val applyServingGrams: (Int) -> Unit = { targetGrams ->
        val clamped = targetGrams.coerceIn(10, 500)
        if (baseCalories == null && caloriesText.isNotBlank()) {
            baseServingGrams = servingGrams.coerceAtLeast(10)
            baseCalories = caloriesText.toIntOrNull()
            baseProtein = proteinText.toIntOrNull()
            baseCarbs = carbsText.toIntOrNull()
            baseFats = fatsText.toIntOrNull()
        }
        val bCal = baseCalories
        if (bCal != null && baseServingGrams > 0) {
            val ratio = clamped.toDouble() / baseServingGrams.toDouble()
            caloriesText = (bCal * ratio).roundToInt().coerceIn(0, 5000).toString()
            baseProtein?.let { proteinText = (it * ratio).roundToInt().coerceIn(0, 300).toString() }
            baseCarbs?.let { carbsText = (it * ratio).roundToInt().coerceIn(0, 600).toString() }
            baseFats?.let { fatsText = (it * ratio).roundToInt().coerceIn(0, 250).toString() }
        }
        servingGrams = clamped
    }
    var showPlanSheet by remember { mutableStateOf(false) }
    var showBodyMetricsSheet by remember { mutableStateOf(false) }
    var showRecipesSheet by remember { mutableStateOf(false) }
    val yesterdayKey = remember(dayEpoch) {
        DateUtils.localDateKey(DateUtils.addDays(DateUtils.todayCalendar(), -1))
    }
    val hasYesterdayMeals = remember(foodLogs, yesterdayKey) {
        foodLogs.any { it.date == yesterdayKey }
    }

    // Ordered strictly: Breakfast -> Lunch -> Snack -> Dinner -> any user-created custom meals
    val orderedMealTypes = remember(foodLogs, customMealSlots) {
        val base = AppConstants.MEAL_TYPES
        val loggedCustom = foodLogs
            .map { it.mealType.trim() }
            .filter { it.isNotEmpty() && it !in base }
            .distinct()
        val extra = (loggedCustom + customMealSlots).distinct()
        base + extra
    }

    LaunchedEffect(aiFoodState) {
        if (aiFoodState is AiFoodState.Success) {
            val est = aiFoodState.estimate
            foodName = est.foodName
            caloriesText = est.calories.toString()
            proteinText = est.protein.toString()
            carbsText = est.carbs.toString()
            fatsText = est.fats.toString()
            servingGrams = 100
            baseServingGrams = 100
            baseCalories = est.calories
            baseProtein = est.protein
            baseCarbs = est.carbs
            baseFats = est.fats
        }
    }

    val totalCalories = todaysLogs.sumOf { it.calories }
    val totalProtein = todaysLogs.sumOf { it.protein }
    val totalCarbs = todaysLogs.sumOf { it.carbs }
    val totalFats = todaysLogs.sumOf { it.fats }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(vc.accent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, 28.dp.toPx()),
                        radius = size.width * 0.62f
                    ),
                    radius = size.width * 0.62f,
                    center = Offset(size.width * 0.85f, 28.dp.toPx())
                )
            },
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Fuel",
            trailing = {
                Surface(
                    onClick = { showPlanSheet = true },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(if (nutritionGoal != null) "nutrition_edit_plan_button" else "nutrition_configure_plan_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = null,
                            tint = vc.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (nutritionGoal != null) "Plan" else "Set Plan",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground
                        )
                    }
                }
            }
        )

        com.example.ui.components.ScheduleQuoteWhisper(
            context = com.example.data.QuoteScreenContext.FUEL,
            customization = customization,
            isPro = isPro
        )

        // Compact Body Profile chip (Gender · Age · Height · Weight)
        val hasFullBody = gender.isNotBlank() && ageYears in 13..100 && heightCm in 100.0..250.0
        Surface(
            onClick = {
                haptics.tap()
                showBodyMetricsSheet = true
            },
            shape = RoundedCornerShape(16.dp),
            color = if (hasFullBody) vc.surfaceElevated else vc.accentSoft,
            border = BorderStroke(1.dp, if (hasFullBody) vc.border else vc.accent.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("fuel_body_metrics_chip")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Scale,
                        contentDescription = "Body Profile",
                        tint = if (hasFullBody) vc.accent else readableAccentText(vc.accent, vc.isDark),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (hasFullBody) {
                            formatCompactBodyChip(gender, ageYears, heightCm, bodyWeightKg, weightUnit)
                        } else {
                            "Gender · Age · Height · Weight"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = vc.foreground,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (hasFullBody) "Edit" else "Set",
                    style = MaterialTheme.typography.labelMedium,
                    color = readableAccentText(vc.accent, vc.isDark),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // LUMA FUEL HERO RING + MACRO BARS CARD
        if (nutritionGoal != null) {
            val calProgress = min(totalCalories.toFloat() / nutritionGoal.targetCalories.coerceAtLeast(1).toFloat(), 1f)
            val remainingCal = (nutritionGoal.targetCalories - totalCalories).coerceAtLeast(0)

            LumaBentoCard(
                accentHighlight = true,
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    LumaArcGauge(
                        progressFraction = calProgress,
                        scoreText = numberFmt.format(totalCalories),
                        caption = "Kcal",
                        accentColor = vc.accent,
                        size = 152.dp
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PillBadge(text = nutritionGoal.plan, accentColor = vc.accent)
                        Text(
                            text = if (remainingCal == 0) "Target reached" else "${numberFmt.format(remainingCal)} left",
                            style = MaterialTheme.typography.titleLarge,
                            color = vc.foreground
                        )
                        Text(
                            text = "Goal ${numberFmt.format(nutritionGoal.targetCalories)} kcal/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                IosHairlineDivider(insetStart = 0.dp)
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MacroBarColumn(
                        label = "Protein",
                        current = totalProtein,
                        target = nutritionGoal.targetProtein,
                        color = vc.amber,
                        modifier = Modifier.weight(1f)
                    )
                    MacroBarColumn(
                        label = "Carbs",
                        current = totalCarbs,
                        target = nutritionGoal.targetCarbs,
                        color = vc.blue,
                        modifier = Modifier.weight(1f)
                    )
                    MacroBarColumn(
                        label = "Fats",
                        current = totalFats,
                        target = nutritionGoal.targetFats,
                        color = vc.purple,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Active Burn & Net Calorie Balance strip (tracked separately from food target)
                val netCalories = (totalCalories - todayCaloriesBurned).coerceAtLeast(0)
                val burnReadable = readableAccentText(vc.accent, vc.isDark)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.surfaceField)
                        .border(
                            BorderStroke(
                                1.dp,
                                if (todayCaloriesBurned > 0) vc.accent.copy(alpha = 0.45f) else vc.border
                            ),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("fuel_active_burn_strip"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "EATEN",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted
                        )
                        Text(
                            text = "${numberFmt.format(totalCalories)} kcal",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Active burn",
                            tint = if (todayCaloriesBurned > 0) vc.accent else vc.muted,
                            modifier = Modifier.size(16.dp)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "ACTIVE BURN",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted
                            )
                            Text(
                                text = if (todayCaloriesBurned > 0) "-${numberFmt.format(todayCaloriesBurned)} kcal" else "0 kcal",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (todayCaloriesBurned > 0) burnReadable else vc.muted,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.testTag("fuel_active_burn_value")
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "NET BALANCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted
                        )
                        Text(
                            text = "${numberFmt.format(netCalories)} kcal",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.testTag("fuel_net_balance_value")
                        )
                    }
                }
            }
        } else {
            LumaBentoCard(
                accentHighlight = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosIconTile(
                        icon = Icons.Filled.TrackChanges,
                        backgroundColor = vc.accent,
                        size = 42.dp,
                        iconSize = 20.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Macro Plan",
                            style = MaterialTheme.typography.titleMedium,
                            color = vc.foreground
                        )
                        Text(
                            text = "Cut · Bulk · Fat Loss · Maintain",
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                PrimaryAccentButton(
                    text = "Set Plan",
                    onClick = { showPlanSheet = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (todayCaloriesBurned > 0) {
                LumaBentoCard(
                    accentHighlight = false,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fuel_active_burn_no_plan_strip"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "ACTIVE WORKOUT BURN",
                                style = MaterialTheme.typography.labelSmall,
                                color = vc.muted
                            )
                            Text(
                                text = "-${numberFmt.format(todayCaloriesBurned)} kcal burned today",
                                style = MaterialTheme.typography.titleSmall,
                                color = readableAccentText(vc.accent, vc.isDark),
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "Net ${numberFmt.format(totalCalories - todayCaloriesBurned)} kcal",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // TAP-TO-EXPAND CUSTOMIZABLE SUPPLEMENT STACK
        FuelSupplementStackCard(
            supplements = supplements,
            supplementLogs = supplementLogs,
            todayDateKey = today,
            onToggleTaken = onToggleSupplementTaken,
            onAddSupplement = onAddSupplement,
            onUpdateSupplement = onUpdateSupplement,
            onMoveSupplement = onMoveSupplement,
            onDeleteSupplement = onDeleteSupplement,
            onRestoreDefaults = onRestoreDefaultSupplements,
            onUpdateReminder = onUpdateSupplementReminder
        )

        // NATURAL-LANGUAGE MEAL LOGGER
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "LOG MEAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted
                    )
                }
                SmartQuotaChip(
                    isPro = isPro,
                    remainingToday = remainingSmartUsesToday,
                    dailyAllowance = dailySmartAllowanceToday,
                    onUpgradeClick = { onOpenPaywall("Unlimited Fuel Macro Estimates") },
                    unitLabel = "free left"
                )
            }
            LumaBentoCard(contentPadding = PaddingValues(18.dp)) {
                // Horizontally scrollable ordered meal strip: Breakfast -> Lunch -> Snack -> Dinner -> Custom + Add
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    orderedMealTypes.forEach { meal ->
                        val selected = meal == activeMeal
                        Surface(
                            onClick = {
                                haptics.select()
                                activeMeal = meal
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) vc.accent else vc.surfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (selected) vc.accent else vc.border
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 44.dp)
                                .testTag("nutrition_meal_${meal.lowercase().replace(" ", "_")}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = meal,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) vc.onAccent else vc.foreground,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Customizable extra meal chip
                    val readableCustomAccent = readableAccentText(vc.accent, vc.isDark)
                    Surface(
                        onClick = {
                            haptics.tap()
                            showCustomMealSheet = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 44.dp)
                            .testTag("nutrition_add_custom_meal_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add custom meal",
                                tint = readableCustomAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Custom",
                                style = MaterialTheme.typography.labelLarge,
                                color = readableCustomAccent,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                // Fast daily logging helpers: 1-tap Copy Yesterday + Saved Custom Recipes
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            val result = com.example.data.CustomRecipeStore.resolveCopyYesterdayMeals(
                                allLogs = foodLogs,
                                yesterdayKey = yesterdayKey,
                                activeMealType = activeMeal
                            )
                            if (result.logs.isEmpty()) {
                                haptics.warning()
                                onStatusMessage("No meals logged yesterday to copy.")
                            } else {
                                haptics.success()
                                result.logs.forEach { log ->
                                    onAddFood(
                                        log.name,
                                        log.calories,
                                        log.protein,
                                        log.carbs,
                                        log.fats,
                                        if (result.matchedActiveMealOnly) activeMeal else log.mealType
                                    )
                                }
                                val scopeLabel = if (result.matchedActiveMealOnly) activeMeal else "yesterday"
                                onStatusMessage("Copied ${result.logs.size} item(s) from $scopeLabel.")
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (hasYesterdayMeals) vc.accentSoft else vc.surfaceField,
                        border = BorderStroke(1.dp, if (hasYesterdayMeals) vc.accent.copy(alpha = 0.45f) else vc.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("nutrition_copy_yesterday_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy yesterday meals",
                                tint = if (hasYesterdayMeals) vc.accent else vc.muted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Copy Yesterday",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (hasYesterdayMeals) vc.foreground else vc.muted,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.tap()
                            showRecipesSheet = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = vc.surfaceField,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("nutrition_open_recipes_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (savedRecipes.isNotEmpty()) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = "Open saved recipes",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (savedRecipes.isNotEmpty()) "Recipes (${savedRecipes.size})" else "Recipes",
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.foreground,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 1-tap Favorites / Saved Recipes quick-add strip
                if (savedRecipes.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("nutrition_favorites_strip"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        savedRecipes.take(12).forEach { recipe ->
                            Surface(
                                onClick = {
                                    haptics.success()
                                    onAddFood(
                                        recipe.name,
                                        recipe.calories,
                                        recipe.protein,
                                        recipe.carbs,
                                        recipe.fats,
                                        activeMeal
                                    )
                                    onStatusMessage("Added ${recipe.name} to $activeMeal.")
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = vc.accentSoft,
                                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("nutrition_favorite_chip_${recipe.id}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Quick add ${recipe.name}",
                                        tint = vc.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = recipe.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = vc.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${recipe.calories} kcal · P${recipe.protein}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = vc.muted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                androidx.compose.material3.OutlinedTextField(
                    value = foodName,
                    onValueChange = { next ->
                        foodName = next.take(com.example.domain.LocalMealParser.MAX_INPUT_CHARS)
                        offlineMealResult = null
                    },
                    label = { Text("Meal (unlimited items)") },
                    placeholder = { Text("e.g. 2 boiled eggs, 150g grilled chicken, 1 bowl dal tadka, 2 rotis, 1 banana") },
                    singleLine = false,
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = vc.accent,
                        unfocusedBorderColor = vc.border,
                        focusedTextColor = vc.foreground,
                        unfocusedTextColor = vc.foreground,
                        focusedLabelColor = vc.accent,
                        unfocusedLabelColor = vc.muted
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nutrition_food_name_input")
                )
                Text(
                    text = "${foodName.length}/${com.example.domain.LocalMealParser.MAX_INPUT_CHARS}",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))
                val isCalculatingAi = aiFoodState is AiFoodState.Loading
                val freeEstimatesExhausted = !isPro && remainingSmartUsesToday <= 0
                if (freeEstimatesExhausted) {
                    PrimaryAccentButton(
                        text = "Get Veerya Pro · Unlimited Estimates",
                        icon = Icons.Filled.Lock,
                        onClick = {
                            haptics.select()
                            onOpenPaywall("Unlimited Fuel Macro Estimates")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nutrition_ai_upgrade_pro_button")
                    )
                } else {
                    IosSecondaryButton(
                        text = if (isCalculatingAi) "Estimating..." else "Estimate Macros",
                        icon = if (isCalculatingAi) null else Icons.Filled.AutoAwesome,
                        enabled = foodName.trim().isNotEmpty() && !isCalculatingAi,
                        onClick = {
                            haptics.tap()
                            if (localFoods.isNotEmpty()) {
                                val parsed = com.example.domain.LocalMealParser.parse(foodName, localFoods)
                                if (parsed.hasMatches) {
                                    offlineMealResult = parsed
                                    caloriesText = parsed.totalCalories.toString()
                                    proteinText = parsed.totalProteinG.toInt().toString()
                                    carbsText = parsed.totalCarbsG.toInt().toString()
                                    fatsText = parsed.totalFatG.toInt().toString()
                                    servingGrams = 100
                                    baseServingGrams = 100
                                    baseCalories = parsed.totalCalories
                                    baseProtein = parsed.totalProteinG.toInt()
                                    baseCarbs = parsed.totalCarbsG.toInt()
                                    baseFats = parsed.totalFatG.toInt()
                                    haptics.success()
                                    // Silently invoke AI only if nothing was matched locally
                                    return@IosSecondaryButton
                                }
                            }
                            offlineMealResult = null
                            onCalculateFoodAi(foodName, activeMeal)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("nutrition_ai_calculate_button")
                    )
                }

                val localParsed = offlineMealResult
                if (localParsed != null && localParsed.hasMatches) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(vc.accentSoft)
                            .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.35f)), RoundedCornerShape(16.dp))
                            .padding(12.dp)
                            .testTag("nutrition_offline_estimate_banner"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Offline Estimate",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = vc.accent
                            )
                            Text(
                                text = "${localParsed.totalCalories} kcal · ${localParsed.totalProteinG.toInt()}g P",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground
                            )
                        }
                        Text(
                            text = localParsed.summaryLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                        if (localParsed.unmatchedSegments.isNotEmpty() && !freeEstimatesExhausted) {
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    offlineMealResult = null
                                    onCalculateFoodAi(foodName, activeMeal)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("nutrition_refine_with_ai_button")
                            ) {
                                Text(
                                    text = "Refine ${localParsed.unmatchedSegments.size} unmatched item(s) with AI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = vc.accent
                                )
                            }
                        }
                    }
                }

                if (isCalculatingAi) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = vc.accent
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Analyzing portion & nutrition...", style = MaterialTheme.typography.bodySmall, color = vc.muted)
                    }
                }

                when (aiFoodState) {
                    is AiFoodState.Success -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(vc.accentSoft)
                                .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.3f)), RoundedCornerShape(16.dp))
                                .testTag("nutrition_ai_result_banner")
                                .padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = vc.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Estimate · ${aiFoodState.estimate.servingNote}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = vc.foreground
                                )
                                if (aiFoodState.estimate.breakdown.isNotBlank()) {
                                    Text(
                                        text = aiFoodState.estimate.breakdown,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.muted
                                    )
                                }
                            }
                            IconButton(
                                onClick = onClearAiFoodState,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss estimate note",
                                    tint = vc.muted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    is AiFoodState.Error -> {
                        Spacer(modifier = Modifier.height(12.dp))
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(vc.dangerBg)
                                .border(BorderStroke(1.dp, vc.dangerBorder), RoundedCornerShape(16.dp))
                                .testTag("nutrition_ai_error_banner")
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ErrorOutline,
                                    contentDescription = null,
                                    tint = vc.red,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = aiFoodState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.dangerText,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onClearAiFoodState,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Dismiss error",
                                        tint = vc.muted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            if (foodName.trim().isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Surface(
                                        onClick = {
                                            haptics.tap()
                                            onCalculateFoodAi(foodName, activeMeal)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = vc.accentSoft,
                                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.45f)),
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .testTag("nutrition_ai_retry_button")
                                    ) {
                                        Text(
                                            text = "Retry",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = vc.accent,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    else -> Unit
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Horizontal Gram-Ruler Scrubber + Preset/Fill Chips
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(vc.surfaceField.copy(alpha = if (vc.isDark) 0.72f else 0.90f))
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(16.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("nutrition_gram_ruler_card"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "SERVING WEIGHT",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "${servingGrams}g${if (baseCalories != null) " · scaled" else ""}",
                            style = MaterialTheme.typography.labelLarge,
                            color = vc.accent,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.testTag("nutrition_serving_grams_label")
                        )
                    }

                    GramRulerScrubber(
                        valueGrams = servingGrams,
                        minGrams = 10,
                        maxGrams = 500,
                        onValueChange = { next ->
                            if (next != servingGrams) {
                                if (next / 10 != servingGrams / 10) {
                                    haptics.select()
                                }
                                applyServingGrams(next)
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("nutrition_gram_ruler_scrubber")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(50, 100, 150, 200, 250, 350).forEach { preset ->
                            val selected = servingGrams == preset
                            Surface(
                                onClick = {
                                    haptics.select()
                                    applyServingGrams(preset)
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) vc.accentSoft else vc.surfaceElevated,
                                border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("nutrition_gram_preset_$preset")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${preset}g",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) vc.accent else vc.foreground,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StyledTextField(
                        value = caloriesText,
                        onValueChange = {
                            val clean = sanitizeIntInput(it, maxDigits = 5)
                            caloriesText = clean
                            baseCalories = null
                        },
                        label = "Calories",
                        placeholder = "250",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nutrition_calories_input")
                    )
                    StyledTextField(
                        value = proteinText,
                        onValueChange = {
                            val clean = sanitizeIntInput(it, maxDigits = 4)
                            proteinText = clean
                            baseCalories = null
                        },
                        label = "Protein (g)",
                        placeholder = "30",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StyledTextField(
                        value = carbsText,
                        onValueChange = {
                            val clean = sanitizeIntInput(it, maxDigits = 4)
                            carbsText = clean
                            baseCalories = null
                        },
                        label = "Carbs (g)",
                        placeholder = "25",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    StyledTextField(
                        value = fatsText,
                        onValueChange = {
                            val clean = sanitizeIntInput(it, maxDigits = 4)
                            fatsText = clean
                            baseCalories = null
                        },
                        label = "Fats (g)",
                        placeholder = "10",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                val parsedCalories = caloriesText.toIntOrNull()
                val parsedProtein = if (proteinText.isBlank()) 0 else proteinText.toIntOrNull()
                val parsedCarbs = if (carbsText.isBlank()) 0 else carbsText.toIntOrNull()
                val parsedFats = if (fatsText.isBlank()) 0 else fatsText.toIntOrNull()
                val mealValidationError = when {
                    caloriesText.isNotBlank() && (parsedCalories == null || parsedCalories !in 0..5000) ->
                        "Enter calories between 0 and 5,000 kcal per meal."
                    proteinText.isNotBlank() && (parsedProtein == null || parsedProtein !in 0..300) ->
                        "Enter realistic protein between 0 and 300g per meal."
                    carbsText.isNotBlank() && (parsedCarbs == null || parsedCarbs !in 0..600) ->
                        "Enter realistic carbs between 0 and 600g per meal."
                    fatsText.isNotBlank() && (parsedFats == null || parsedFats !in 0..250) ->
                        "Enter realistic fats between 0 and 250g per meal."
                    foodName.trim().isNotEmpty() && caloriesText.isNotBlank() &&
                        (parsedCalories ?: 0) == 0 && (parsedProtein ?: 0) == 0 &&
                        (parsedCarbs ?: 0) == 0 && (parsedFats ?: 0) == 0 ->
                        "Enter calories or at least one macro above 0."
                    else -> null
                }
                if (mealValidationError != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = mealValidationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.dangerText,
                        modifier = Modifier.testTag("nutrition_validation_error")
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                val canAdd = foodName.trim().isNotEmpty() && caloriesText.isNotBlank() && mealValidationError == null
                PrimaryAccentButton(
                    text = "Add to $activeMeal",
                    icon = Icons.Filled.Add,
                    enabled = canAdd,
                    onClick = {
                        val nowMs = SystemClock.elapsedRealtime()
                        if (nowMs - lastAddFoodAtMs < 350L) return@PrimaryAccentButton
                        lastAddFoodAtMs = nowMs
                        haptics.success()
                        onAddFood(
                            foodName.trim(),
                            (parsedCalories ?: 0).coerceIn(0, 5000),
                            (parsedProtein ?: 0).coerceIn(0, 300),
                            (parsedCarbs ?: 0).coerceIn(0, 600),
                            (parsedFats ?: 0).coerceIn(0, 250),
                            activeMeal
                        )
                        foodName = ""
                        caloriesText = ""
                        proteinText = ""
                        carbsText = ""
                        fatsText = ""
                        servingGrams = 100
                        baseServingGrams = 100
                        baseCalories = null
                        baseProtein = null
                        baseCarbs = null
                        baseFats = null
                        offlineMealResult = null
                        onClearAiFoodState()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nutrition_add_food_button")
                )
                Spacer(modifier = Modifier.height(8.dp))
                IosSecondaryButton(
                    text = "Save as Recipe",
                    icon = Icons.Filled.BookmarkBorder,
                    enabled = canAdd,
                    onClick = {
                        val trimmed = foodName.trim()
                        if (trimmed.isEmpty()) return@IosSecondaryButton
                        val recipe = com.example.data.SavedMealRecipe(
                            id = java.util.UUID.randomUUID().toString(),
                            name = trimmed,
                            calories = (parsedCalories ?: 0).coerceIn(0, 5000),
                            protein = (parsedProtein ?: 0).coerceIn(0, 300),
                            carbs = (parsedCarbs ?: 0).coerceIn(0, 600),
                            fats = (parsedFats ?: 0).coerceIn(0, 250),
                            servingNote = offlineMealResult?.summaryLabel.orEmpty(),
                            mealType = activeMeal
                        )
                        haptics.success()
                        onSaveRecipe(recipe)
                        onStatusMessage("Saved \"$trimmed\" to Recipes.")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("nutrition_save_recipe_button")
                )
            }
        }

        if (showRecipesSheet) {
            IosBottomSheet(
                onDismissRequest = { showRecipesSheet = false },
                title = "Saved Recipes",
                subtitle = "1-tap reusable meals logged into $activeMeal"
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (savedRecipes.isEmpty()) {
                        Text(
                            text = "No saved recipes yet. Enter any meal or run an Offline Estimate, then tap \"Save as Recipe\" for 1-tap logging.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = vc.muted
                        )
                    } else {
                        savedRecipes.forEach { recipe ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(vc.surfaceField)
                                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = recipe.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = vc.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${recipe.calories} kcal · ${recipe.protein}g P · ${recipe.carbs}g C · ${recipe.fats}g F",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = vc.muted
                                    )
                                }
                                Surface(
                                    onClick = {
                                        haptics.success()
                                        onAddFood(
                                            recipe.name,
                                            recipe.calories,
                                            recipe.protein,
                                            recipe.carbs,
                                            recipe.fats,
                                            activeMeal
                                        )
                                        onStatusMessage("Logged \"${recipe.name}\" to $activeMeal.")
                                        showRecipesSheet = false
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = vc.accent,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp)
                                        .testTag("recipe_log_${recipe.id}")
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                        Text(
                                            text = "Log",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = vc.onAccent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.warning()
                                        onDeleteRecipe(recipe.id)
                                    },
                                    modifier = Modifier.testTag("recipe_delete_${recipe.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.DeleteOutline,
                                        contentDescription = "Delete ${recipe.name}",
                                        tint = vc.muted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // TODAY'S INTAKE BY MEAL (Breakfast -> Lunch -> Snack -> Dinner -> Custom)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialSectionHeader(
                title = "Today's Meals",
                kicker = "DAILY FUEL",
                accentColor = vc.accent,
                trailing = "$totalCalories kcal"
            )
            orderedMealTypes.forEach { meal ->
                val mealLogs = todaysLogs.filter { it.mealType == meal }
                MealSectionCard(
                    meal = meal,
                    logs = mealLogs,
                    savedRecipes = savedRecipes,
                    onToggleFavorite = { log ->
                        val existing = savedRecipes.firstOrNull {
                            it.name.equals(log.name, ignoreCase = true) && it.calories == log.calories
                        }
                        if (existing != null) {
                            haptics.tap()
                            onDeleteRecipe(existing.id)
                            onStatusMessage("Removed ${log.name} from favorites.")
                        } else {
                            haptics.success()
                            onSaveRecipe(
                                com.example.data.SavedMealRecipe(
                                    id = "fav_${java.util.UUID.randomUUID()}",
                                    name = log.name,
                                    calories = log.calories,
                                    protein = log.protein,
                                    carbs = log.carbs,
                                    fats = log.fats,
                                    mealType = log.mealType
                                )
                            )
                            onStatusMessage("Saved ${log.name} to favorites.")
                        }
                    },
                    onDelete = { id ->
                        haptics.warning()
                        onDeleteFood(id)
                    }
                )
            }
        }

        if (foodLogs.isNotEmpty()) {
            WeeklyNutritionSummary(
                logs = foodLogs,
                goal = nutritionGoal,
                numberFmt = numberFmt,
                dayEpoch = dayEpoch
            )
        }
    }

    if (showCustomMealSheet) {
        var customNameInput by remember { mutableStateOf("") }
        IosBottomSheet(
            onDismissRequest = { showCustomMealSheet = false },
            title = "Custom Meal"
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AppConstants.CUSTOM_MEAL_SUGGESTIONS.forEach { preset ->
                    SelectableChip(
                        label = preset,
                        selected = customNameInput.equals(preset, ignoreCase = true),
                        onClick = {
                            haptics.select()
                            customNameInput = preset
                        },
                        modifier = Modifier.testTag("custom_meal_preset_${preset.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            StyledTextField(
                value = customNameInput,
                onValueChange = { if (it.length <= 24) customNameInput = it },
                label = "Meal Name",
                placeholder = "e.g. Pre-Workout, Late Night",
                modifier = Modifier.testTag("custom_meal_name_input")
            )

            Spacer(modifier = Modifier.height(18.dp))

            PrimaryAccentButton(
                text = "Add Meal Slot",
                icon = Icons.Filled.Add,
                enabled = customNameInput.trim().isNotEmpty(),
                onClick = {
                    val clean = customNameInput.trim()
                    if (clean.isNotEmpty()) {
                        haptics.success()
                        if (clean !in AppConstants.MEAL_TYPES && clean !in customMealSlots) {
                            customMealSlots = customMealSlots + clean
                        }
                        activeMeal = clean
                        showCustomMealSheet = false
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_meal_confirm_button")
            )
        }
    }

    if (showPlanSheet) {
        PlanConfigBottomSheet(
            initialPlan = nutritionGoal?.plan ?: "Maintenance",
            initialGender = gender,
            initialAgeYears = ageYears,
            initialHeightCm = heightCm,
            initialBodyWeightKg = bodyWeightKg,
            weightUnit = weightUnit,
            onDismiss = { showPlanSheet = false },
            onApply = { goal, updatedGender, updatedAge, updatedHeightCm, updatedWeightKg ->
                haptics.success()
                onUpdateBodyMetrics(updatedGender, updatedAge, updatedHeightCm, updatedWeightKg)
                onUpdateGoal(goal)
                showPlanSheet = false
            }
        )
    }

    if (showBodyMetricsSheet) {
        BodyMetricsQuestionsSheet(
            currentGender = gender,
            currentAgeYears = ageYears,
            currentHeightCm = heightCm,
            currentWeightKg = bodyWeightKg,
            weightUnit = weightUnit,
            onDismiss = { showBodyMetricsSheet = false },
            onSaveBodyMetrics = { g, a, hCm, wKg ->
                onUpdateBodyMetrics(g, a, hCm, wKg)
                if (nutritionGoal != null) {
                    onUpdateGoal(
                        DomainLogic.calculateNutritionTargets(
                            plan = nutritionGoal.plan,
                            bodyWeightKg = wKg,
                            bodyFatPct = null,
                            gender = g,
                            ageYears = a,
                            heightCm = hCm
                        )
                    )
                }
            }
        )
    }
}

@Composable
private fun MacroBarColumn(
    label: String,
    current: Int,
    target: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val progress = if (target > 0) min(current.toFloat() / target.toFloat(), 1f) else 0f
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Text(
            text = "${current}g",
            style = MaterialTheme.typography.titleMedium,
            color = vc.foreground,
            fontWeight = FontWeight.Bold
        )
        LinearAccentProgress(progressFraction = progress, color = color, height = 5.dp)
        Text(
            text = "/ ${target}g",
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
    }
}

@Composable
private fun MealSectionCard(
    meal: String,
    logs: List<FoodLog>,
    savedRecipes: List<com.example.data.SavedMealRecipe> = emptyList(),
    onToggleFavorite: (FoodLog) -> Unit = {},
    onDelete: (String) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    var expanded by remember { mutableStateOf(true) }
    val mealColor = when (meal) {
        "Breakfast" -> vc.amber
        "Lunch" -> vc.green
        "Snack" -> vc.cyan
        "Dinner" -> vc.indigo
        else -> vc.purple
    }
    val calories = logs.sumOf { it.calories }
    val protein = logs.sumOf { it.protein }
    val carbs = logs.sumOf { it.carbs }
    val fats = logs.sumOf { it.fats }

    LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .testTag("meal_section_${meal.lowercase().replace(" ", "_")}")
                .clickable {
                    haptics.tap()
                    expanded = !expanded
                }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IosIconTile(icon = Icons.Filled.Restaurant, backgroundColor = mealColor, size = 36.dp, iconSize = 18.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(meal, style = MaterialTheme.typography.titleMedium, color = vc.foreground)
                Text(
                    text = "${logs.size} item${if (logs.size != 1) "s" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "$calories kcal",
                    style = MaterialTheme.typography.titleSmall,
                    color = vc.foreground
                )
                Text(
                    text = "P:${protein} C:${carbs} F:${fats}",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
            }
            Icon(
                imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                contentDescription = if (expanded) "Collapse $meal" else "Expand $meal",
                tint = vc.muted
            )
        }

        AnimatedVisibility(visible = expanded && logs.isNotEmpty()) {
            Column {
                IosHairlineDivider(insetStart = 0.dp)
                logs.forEachIndexed { idx, log ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = vc.foreground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${log.calories} kcal · P:${log.protein}g C:${log.carbs}g F:${log.fats}g",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                        val isSavedFavorite = savedRecipes.any {
                            it.name.equals(log.name, ignoreCase = true) && it.calories == log.calories
                        }
                        IconButton(
                            onClick = { onToggleFavorite(log) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("meal_favorite_toggle_${log.id}")
                        ) {
                            Icon(
                                imageVector = if (isSavedFavorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                contentDescription = if (isSavedFavorite) "Remove ${log.name} from favorites" else "Save ${log.name} to favorites",
                                tint = if (isSavedFavorite) vc.accent else vc.muted
                            )
                        }
                        IconButton(
                            onClick = { onDelete(log.id) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete ${log.name}",
                                tint = vc.muted
                            )
                        }
                    }
                    if (idx < logs.lastIndex) {
                        IosHairlineDivider(insetStart = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyNutritionSummary(
    logs: List<FoodLog>,
    goal: NutritionGoal?,
    numberFmt: NumberFormat,
    dayEpoch: Int = 0
) {
    val vc = VeeryaTheme.colors
    val todayCal = remember(dayEpoch) { DateUtils.todayCalendar() }
    val last7Days = remember(logs, todayCal) {
        logs.filter { log ->
            val ago = DateUtils.daysAgo(log.date, todayCal)
            ago != null && ago in 0..6
        }.groupBy { it.date }
    }
    if (last7Days.isEmpty()) return

    val activeDays = last7Days.size.coerceAtLeast(1)
    val divisor = activeDays.toDouble()
    val avgCalories = (last7Days.values.sumOf { d -> d.sumOf { it.calories } } / divisor).roundToInt()
    val avgProtein = (last7Days.values.sumOf { d -> d.sumOf { it.protein } } / divisor).roundToInt()
    val avgCarbs = (last7Days.values.sumOf { d -> d.sumOf { it.carbs } } / divisor).roundToInt()
    val avgFats = (last7Days.values.sumOf { d -> d.sumOf { it.fats } } / divisor).roundToInt()
    val adherence = ((activeDays / 7.0) * 100.0).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        EditorialSectionHeader(
            title = "7-Day Trends",
            kicker = "AVG ACROSS $activeDays LOGGED ${if (activeDays == 1) "DAY" else "DAYS"}",
            accentColor = vc.accent,
            trailing = "$activeDays/7 days · $adherence%"
        )
        LumaBentoCard(contentPadding = PaddingValues(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WeeklyStatTile(
                    label = "Avg Calories",
                    value = "${numberFmt.format(avgCalories)} kcal",
                    diff = goal?.let { avgCalories - it.targetCalories },
                    unit = "",
                    modifier = Modifier.weight(1f)
                )
                WeeklyStatTile(
                    label = "Avg Protein",
                    value = "${avgProtein}g",
                    diff = goal?.let { avgProtein - it.targetProtein },
                    unit = "g",
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                WeeklyStatTile(
                    label = "Avg Carbs",
                    value = "${avgCarbs}g",
                    diff = goal?.let { avgCarbs - it.targetCarbs },
                    unit = "g",
                    modifier = Modifier.weight(1f)
                )
                WeeklyStatTile(
                    label = "Avg Fats",
                    value = "${avgFats}g",
                    diff = goal?.let { avgFats - it.targetFats },
                    unit = "g",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun WeeklyStatTile(
    label: String,
    value: String,
    diff: Int?,
    unit: String,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(2.dp))
        Text(value, style = MaterialTheme.typography.titleLarge, color = vc.foreground)
        if (diff != null) {
            val sign = if (diff > 0) "+" else ""
            Text(
                text = "$sign$diff$unit vs target",
                style = MaterialTheme.typography.labelSmall,
                color = if (diff > 0) vc.amber else vc.green
            )
        }
    }
}

@Composable
private fun PlanConfigBottomSheet(
    initialPlan: String,
    initialGender: String,
    initialAgeYears: Int,
    initialHeightCm: Double,
    initialBodyWeightKg: Double,
    weightUnit: String,
    onDismiss: () -> Unit,
    onApply: (NutritionGoal, String, Int, Double, Double) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val isLbs = weightUnit == "lbs"
    val initialWeightDisplay = remember(initialBodyWeightKg, isLbs) {
        val v = if (isLbs) {
            kotlin.math.round(initialBodyWeightKg * 2.20462 * 10.0) / 10.0
        } else {
            initialBodyWeightKg
        }
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
    }

    var selectedPlan by remember { mutableStateOf(initialPlan) }
    var selectedGender by remember(initialGender) { mutableStateOf(initialGender.ifBlank { "Male" }) }
    var ageText by remember(initialAgeYears) {
        mutableStateOf(if (initialAgeYears in 13..100) initialAgeYears.toString() else "")
    }
    var heightText by remember(initialHeightCm) {
        mutableStateOf(
            if (initialHeightCm in 100.0..250.0) {
                if (initialHeightCm % 1.0 == 0.0) initialHeightCm.toInt().toString()
                else String.format(Locale.US, "%.1f", initialHeightCm)
            } else ""
        )
    }
    var weightText by remember(initialWeightDisplay) { mutableStateOf(initialWeightDisplay) }
    var bodyFatText by remember { mutableStateOf("") }

    val parsedAge = ageText.toIntOrNull()
    val parsedHeight = heightText.toDoubleOrNull()
    val rawDisplayWeight = weightText.toDoubleOrNull()
    val rawWeightKg = rawDisplayWeight?.let { if (isLbs) it / 2.20462 else it }
    val weightKgForCalc = rawWeightKg?.coerceIn(30.0, 250.0) ?: initialBodyWeightKg.coerceIn(30.0, 250.0)
    val bodyFatVal = bodyFatText.toDoubleOrNull()?.coerceIn(3.0, 50.0)
    val preview = remember(selectedPlan, selectedGender, parsedAge, parsedHeight, weightKgForCalc, bodyFatVal) {
        DomainLogic.calculateNutritionTargets(
            plan = selectedPlan,
            bodyWeightKg = weightKgForCalc,
            bodyFatPct = bodyFatVal,
            gender = selectedGender,
            ageYears = parsedAge?.takeIf { it in 13..100 } ?: 0,
            heightCm = parsedHeight?.takeIf { it.isFinite() && it in 100.0..250.0 } ?: 0.0
        )
    }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Fuel Plan"
    ) {
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            planPresets.forEachIndexed { idx, preset ->
                val active = selectedPlan == preset.key
                val accent = when (preset.key) {
                    "Cut" -> vc.red
                    "Bulk" -> vc.green
                    "Fat Loss" -> vc.orange
                    else -> vc.blue
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clickable {
                            haptics.select()
                            selectedPlan = preset.key
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IosIconTile(icon = preset.icon, backgroundColor = accent)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.key, style = MaterialTheme.typography.titleMedium, color = vc.foreground)
                        Text(preset.description, style = MaterialTheme.typography.bodySmall, color = vc.muted)
                    }
                    if (active) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = vc.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (idx < planPresets.lastIndex) {
                    IosHairlineDivider(insetStart = 66.dp)
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        Text("GENDER", style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Male", "Female", "Other").forEach { opt ->
                val active = selectedGender == opt
                Surface(
                    onClick = {
                        haptics.select()
                        selectedGender = opt
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (active) vc.accent else vc.border),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .testTag("fuel_plan_gender_${opt.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) readableAccentText(vc.accent, vc.isDark) else vc.muted
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StyledTextField(
                value = ageText,
                onValueChange = { ageText = sanitizeIntInput(it, maxDigits = 3) },
                label = "Age",
                placeholder = "25",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .testTag("fuel_plan_age_input")
            )
            StyledTextField(
                value = heightText,
                onValueChange = { heightText = sanitizeDecimalInput(it, maxWholeDigits = 3, maxFractionDigits = 1) },
                label = "Height (cm)",
                placeholder = "175",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(1f)
                    .testTag("fuel_plan_height_input")
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StyledTextField(
                value = weightText,
                onValueChange = { weightText = sanitizeDecimalInput(it, maxWholeDigits = 3, maxFractionDigits = 1) },
                label = "Weight ($weightUnit)",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier
                    .weight(1f)
                    .testTag("fuel_plan_weight_input")
            )
            StyledTextField(
                value = bodyFatText,
                onValueChange = { bodyFatText = sanitizeDecimalInput(it, maxWholeDigits = 2, maxFractionDigits = 1) },
                label = "Body Fat %",
                placeholder = "Optional",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }

        val rawBodyFatVal = if (bodyFatText.isBlank()) null else bodyFatText.toDoubleOrNull()
        val planValidationError = when {
            rawWeightKg == null || !rawWeightKg.isFinite() || rawWeightKg !in 30.0..250.0 -> {
                if (isLbs) "Weight: 66–550 lbs" else "Weight: 30–250 kg"
            }
            ageText.isNotBlank() && (parsedAge == null || parsedAge !in 13..100) -> "Age: 13–100"
            heightText.isNotBlank() && (parsedHeight == null || !parsedHeight.isFinite() || parsedHeight !in 100.0..250.0) -> "Height: 100–250 cm"
            bodyFatText.isNotBlank() && (rawBodyFatVal == null || rawBodyFatVal !in 3.0..50.0) -> "Body fat: 3–50%"
            else -> null
        }
        if (planValidationError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = planValidationError,
                style = MaterialTheme.typography.bodySmall,
                color = vc.dangerText,
                modifier = Modifier.testTag("nutrition_plan_validation_error")
            )
        }

        Spacer(modifier = Modifier.height(14.dp))
        LumaBentoCard(accentHighlight = true, contentPadding = PaddingValues(14.dp)) {
            Text(
                text = "DAILY TARGETS",
                style = MaterialTheme.typography.labelMedium,
                color = readableAccentText(vc.accent, vc.isDark)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PreviewMetric("${preview.targetCalories}", "Kcal")
                PreviewMetric("${preview.targetProtein}g", "Protein")
                PreviewMetric("${preview.targetCarbs}g", "Carbs")
                PreviewMetric("${preview.targetFats}g", "Fats")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryAccentButton(
            text = "Apply Plan",
            enabled = planValidationError == null && rawWeightKg != null,
            onClick = {
                val syncedKg = kotlin.math.round((rawWeightKg ?: weightKgForCalc) * 10.0) / 10.0
                val syncedAge = parsedAge?.takeIf { it in 13..100 } ?: initialAgeYears
                val syncedHeight = parsedHeight?.takeIf { it.isFinite() && it in 100.0..250.0 }
                    ?.let { kotlin.math.round(it * 10.0) / 10.0 }
                    ?: initialHeightCm
                onApply(preview, selectedGender, syncedAge, syncedHeight, syncedKg)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("nutrition_apply_plan_button")
        )
    }
}

@Composable
private fun PreviewMetric(value: String, label: String) {
    val vc = VeeryaTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleMedium, color = vc.foreground, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = vc.muted)
    }
}

@Composable
private fun GramRulerScrubber(
    valueGrams: Int,
    minGrams: Int,
    maxGrams: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val safeSpan = (maxGrams - minGrams).coerceAtLeast(1)
    val fraction = ((valueGrams - minGrams).toFloat() / safeSpan.toFloat()).coerceIn(0f, 1f)
    val tickStep = 10
    val tickCount = ((maxGrams - minGrams) / tickStep) + 1

    fun xToGrams(x: Float, widthPx: Float): Int {
        if (widthPx <= 0f) return valueGrams
        val raw = (x / widthPx).coerceIn(0f, 1f)
        val unrounded = minGrams + raw * safeSpan
        val snapped = ((unrounded / 5f).roundToInt() * 5).coerceIn(minGrams, maxGrams)
        return snapped
    }

    Box(
        modifier = modifier
            .pointerInput(minGrams, maxGrams) {
                detectTapGestures { offset ->
                    onValueChange(xToGrams(offset.x, size.width.toFloat()))
                }
            }
            .pointerInput(minGrams, maxGrams) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onValueChange(xToGrams(change.position.x, size.width.toFloat()))
                }
            }
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val trackY = h / 2f
            val indicatorX = w * fraction

            // Soft baseline rail
            drawRoundRect(
                color = vc.border.copy(alpha = 0.55f),
                topLeft = Offset(0f, trackY - 1.dp.toPx()),
                size = Size(w, 2.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.dp.toPx(), 1.dp.toPx())
            )

            // Active filled rail
            drawRoundRect(
                color = vc.accent.copy(alpha = 0.45f),
                topLeft = Offset(0f, trackY - 1.5.dp.toPx()),
                size = Size(indicatorX.coerceAtLeast(2f), 3.dp.toPx()),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )

            // Ruler ticks
            for (i in 0 until tickCount) {
                val gramsAtTick = minGrams + i * tickStep
                val t = ((gramsAtTick - minGrams).toFloat() / safeSpan.toFloat()).coerceIn(0f, 1f)
                val x = w * t
                val isMajor = gramsAtTick % 50 == 0
                val tickH = if (isMajor) 22.dp.toPx() else 12.dp.toPx()
                val tickW = if (isMajor) 2.2.dp.toPx() else 1.4.dp.toPx()
                val isPassed = gramsAtTick <= valueGrams
                drawRoundRect(
                    color = if (isPassed) vc.accent else vc.muted.copy(alpha = 0.45f),
                    topLeft = Offset(x - tickW / 2f, trackY - tickH / 2f),
                    size = Size(tickW, tickH),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(tickW / 2f, tickW / 2f)
                )
            }

            // Active thumb needle
            val needleW = 4.dp.toPx()
            val needleH = 30.dp.toPx()
            drawRoundRect(
                color = vc.accent,
                topLeft = Offset((indicatorX - needleW / 2f).coerceIn(0f, w - needleW), trackY - needleH / 2f),
                size = Size(needleW, needleH),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(needleW / 2f, needleW / 2f)
            )
            drawCircle(
                color = vc.onAccent,
                radius = 2.dp.toPx(),
                center = Offset(indicatorX.coerceIn(needleW / 2f, w - needleW / 2f), trackY)
            )
        }
    }
}


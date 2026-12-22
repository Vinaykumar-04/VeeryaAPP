package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DashboardCustomize
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppCustomization
import com.example.data.AppIconBackground
import com.example.data.DateUtils
import com.example.data.FoodLog
import com.example.data.Habit
import com.example.data.NutritionGoal
import com.example.data.ProEntitlementState
import com.example.data.StepLog
import com.example.data.TodoTask
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.data.WarriorRewardRank
import com.example.data.WellnessLog
import com.example.data.WorkoutLog
import com.example.firebase.UserProfile
import com.example.notifications.VeeryaNotificationManager
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.InteractiveWeekCalendarPager
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.LumaWeekDayItem
import com.example.ui.components.MinimalEmptyStateCard
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ProLockedFeatureCard
import com.example.ui.components.ProTrialPillBadge
import com.example.ui.components.rememberActiveDateKey
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.update.AppUpdateInfo
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun SettingsScreen(
    theme: String,
    customization: AppCustomization,
    stepLog: StepLog,
    foodLogs: List<FoodLog>,
    nutritionGoal: NutritionGoal?,
    wellnessLogs: List<WellnessLog> = emptyList(),
    workouts: List<WorkoutLog> = emptyList(),
    habits: List<Habit> = emptyList(),
    todoTasks: List<TodoTask> = emptyList(),
    todoXp: Int = 0,
    todoRemindersEnabled: Boolean = true,
    userProfile: UserProfile?,
    userPhoneNumber: String?,
    onThemeChange: (String) -> Unit,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onUpdateProfile: (displayName: String, primaryGoal: String, dailyStepTarget: Int) -> Unit,
    onSelectProfilePhoto: (Uri) -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    onSendTestThreeHourAlert: () -> Unit,
    onSendTestFoodAlert: () -> Unit,
    onSendTestStepAlert: () -> Unit,
    onPinHydrationWidget: () -> Unit = {},
    onPinPriorityWidget: () -> Unit = {},
    onPinStepsWidget: () -> Unit,
    onPinFuelWidget: () -> Unit,
    onPinChecklistWidget: () -> Unit = {},
    onReplayTutorial: () -> Unit,
    onSignOut: () -> Unit,
    onExportData: () -> Unit,
    onImportData: () -> Unit,
    onClearAllData: () -> Unit,
    isPro: Boolean = false,
    proState: ProEntitlementState = ProEntitlementState(),
    remainingSmartUsesToday: Int = 3,
    dailySmartAllowanceToday: Int = 3,
    onOpenPaywall: (String?) -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onOpenSmartLimitSheet: () -> Unit = {},
    onOpenHealthConnect: () -> Unit = {},
    onNavigateToTrain: () -> Unit = {},
    appUpdateInfo: AppUpdateInfo? = null,
    onDownloadUpdate: () -> Unit = {},
    selectedAppIconBackground: AppIconBackground = AppIconBackground.OBSIDIAN,
    matchAppIconToTheme: Boolean = false,
    isRoyalGoldIconUnlocked: Boolean = false,
    tapasyaUnlocked: Boolean = false,
    onSelectAppIconBackground: (AppIconBackground) -> Unit = {},
    onToggleMatchAppIconToTheme: (Boolean) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onDiscoverVersionEasterEgg: () -> Unit = {},
    backLabel: String = "Back",
    onBack: (() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val haptics = LocalVeeryaHaptics.current

    var activeSubmenu by remember { mutableStateOf<SettingsSubmenu?>(null) }
    var showConfirmDeleteSheet by remember { mutableStateOf(false) }
    var showCalendarSheet by remember { mutableStateOf(false) }
    var showPrWallSheet by remember { mutableStateOf(false) }
    var selectedTrophyFilter by remember { mutableStateOf("All") }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    // System back button pops any active drill-down submenu back to root Settings
    BackHandler(enabled = activeSubmenu != null) {
        haptics.tap()
        activeSubmenu = null
    }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            haptics.success()
            onSelectProfilePhoto(uri)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingNotificationAction
        pendingNotificationAction = null
        if (granted) {
            action?.invoke()
        }
    }

    val runWithNotificationPermission: (() -> Unit) -> Unit = { action ->
        if (VeeryaNotificationManager.hasNotificationPermission(context)) {
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingNotificationAction = action
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            action()
        }
    }

    val launchGalleryPicker: () -> Unit = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    val displayName = userProfile?.displayName?.ifBlank { "Member" } ?: "Member"
    val accountSubtitle = userProfile?.email?.ifBlank { null }
        ?: userPhoneNumber?.ifBlank { null }
        ?: "Account"
    val primaryGoal = userProfile?.primaryGoal?.ifBlank { "Discipline" } ?: "Discipline"
    val stepTarget = stepLog.target

    val todayKey = rememberActiveDateKey()
    var selectedCalendarDateKey by remember(todayKey) { mutableStateOf(todayKey) }
    val todaysMeals = remember(foodLogs, todayKey) { foodLogs.filter { it.date == todayKey } }
    val todaysCalories = todaysMeals.sumOf { it.calories }
    val todaysProtein = todaysMeals.sumOf { it.protein }
    val todaysCarbs = todaysMeals.sumOf { it.carbs }
    val todaysFats = todaysMeals.sumOf { it.fats }
    val calorieTarget = nutritionGoal?.targetCalories ?: 2200
    val warriorRank = remember(todoXp) { WarriorRewardRank.rankForXp(todoXp) }

    val prTrophies = remember(workouts, customization.weightUnit) {
        TrainingIntelligence.buildTrophyWall(
            workouts = workouts,
            weightUnit = customization.weightUnit
        )
    }
    val filteredTrophies = remember(prTrophies, selectedTrophyFilter) {
        if (selectedTrophyFilter == "All") prTrophies
        else prTrophies.filter { it.discipline.equals(selectedTrophyFilter, ignoreCase = true) }
    }

    val todayCal = remember(todayKey) { DateUtils.todayCalendar() }
    val startOfCurrentWeek = remember(todayCal) {
        (todayCal.clone() as Calendar).apply {
            val dow = get(Calendar.DAY_OF_WEEK)
            val daysSinceMonday = (dow - Calendar.MONDAY + 7) % 7
            add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        }
    }
    val monthLabelForWeekOffset: (Int) -> String = remember(startOfCurrentWeek) {
        val monthFmt = SimpleDateFormat("MMM yyyy", Locale.US)
        val formatter: (Int) -> String = { offset ->
            val midWeek = (startOfCurrentWeek.clone() as Calendar).apply {
                add(Calendar.WEEK_OF_YEAR, offset)
                add(Calendar.DAY_OF_YEAR, 3)
            }
            monthFmt.format(midWeek.time)
        }
        formatter
    }
    val daysForWeekOffset: (Int) -> List<LumaWeekDayItem> = remember(
        habits, workouts, foodLogs, wellnessLogs, stepLog, startOfCurrentWeek, todayKey
    ) {
        val dayShortFmt = SimpleDateFormat("EEE", Locale.US)
        val dayNumFmt = SimpleDateFormat("d", Locale.US)
        val stepRatio = if (stepLog.target > 0) (stepLog.steps.toFloat() / stepLog.target).coerceIn(0f, 1f) else 0f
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
                val stepsScore = if (stepLog.date == key && stepLog.steps > 0) stepRatio else 0f
                val score = (habitHits * 0.25f) + (workoutHits * 0.35f) + (mealHits * 0.18f) +
                    (wellnessHit * 0.25f) + (stepsScore * 0.35f)
                LumaWeekDayItem(
                    dateKey = key,
                    dayShort = dayShortFmt.format(cal.time).take(3),
                    dayNumber = dayNumFmt.format(cal.time),
                    isToday = key == todayKey,
                    hasActivity = score > 0.05f,
                    completionFraction = score.coerceIn(0f, 1f)
                )
            }
        }
        builder
    }

    AnimatedContent(
        targetState = activeSubmenu,
        transitionSpec = {
            val isDrillingIn = targetState != null && initialState == null
            if (isDrillingIn) {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 3 } +
                    fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -it / 5 } +
                        fadeOut(tween(160)))
            } else {
                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 3 } +
                    fadeIn(tween(200))) togetherWith
                    (slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { it / 3 } +
                        fadeOut(tween(160)))
            }
        },
        label = "settings_drilldown_content"
    ) { submenu ->
        if (submenu == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_root_menu"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosLargeTitleHeader(
                    title = "Settings",
                    backLabel = backLabel,
                    onBack = onBack
                )

                // Minimized Calendar & PR Wall quick menu buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = {
                            haptics.select()
                            showCalendarSheet = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_minimized_calendar_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DateRange,
                                contentDescription = "Calendar",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = "Calendar",
                                style = MaterialTheme.typography.labelLarge,
                                color = vc.foreground,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            haptics.select()
                            showPrWallSheet = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("settings_minimized_pr_wall_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = "PR Wall",
                                tint = vc.amber,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = if (prTrophies.isNotEmpty()) "PR Wall (${prTrophies.size})" else "PR Wall",
                                style = MaterialTheme.typography.labelLarge,
                                color = vc.foreground,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 1. ACCOUNT
                EditorialSectionHeader(
                    title = "Account",
                    accentColor = vc.accent
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    CompactSettingsMenuRow(
                        title = "Profile",
                        leadingIcon = Icons.Filled.Person,
                        leadingTint = vc.accent,
                        trailingValue = displayName,
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.ProfileIdentity
                        },
                        modifier = Modifier.testTag("settings_menu_profile_identity")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Title & Motto",
                        leadingIcon = Icons.Filled.Edit,
                        leadingTint = vc.blue,
                        trailingValue = customization.customHomeTitle.ifBlank { "Default" },
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.ProfileIdentity
                        },
                        modifier = Modifier.testTag("settings_menu_workspace_title")
                    )
                }

                // 2. PRO & RANK
                EditorialSectionHeader(
                    title = "Pro & Rank",
                    accentColor = vc.accent
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    CompactSettingsMenuRow(
                        title = "Veerya Pro",
                        leadingIcon = Icons.Filled.WorkspacePremium,
                        leadingTint = vc.accent,
                        trailingValue = when {
                            proState.isTrialActiveNow() -> "${proState.trialDaysRemaining()}d trial"
                            isPro -> "Active"
                            proState.trialUsed -> "Upgrade"
                            else -> "7d Trial"
                        },
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.ProRewards
                        },
                        modifier = Modifier.testTag("settings_menu_pro_rewards")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Rank & XP",
                        leadingIcon = Icons.Filled.EmojiEvents,
                        leadingTint = vc.amber,
                        trailingValue = "$warriorRank · $todoXp",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.ProRewards
                        },
                        modifier = Modifier.testTag("settings_menu_warrior_rewards")
                    )
                }

                // 3. LAYOUT
                EditorialSectionHeader(
                    title = "Layout",
                    accentColor = vc.cyan
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    val visibleHomeCards = AppCustomization.DEFAULT_HOME_CARD_ORDER.count {
                        customization.isHomeCardVisible(it)
                    }
                    CompactSettingsMenuRow(
                        title = "Home Cards",
                        leadingIcon = Icons.Filled.DashboardCustomize,
                        leadingTint = vc.cyan,
                        trailingValue = "$visibleHomeCards/${AppCustomization.DEFAULT_HOME_CARD_ORDER.size}",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.WorkspaceLayout
                        },
                        modifier = Modifier.testTag("settings_menu_workspace_layout")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Widgets",
                        leadingIcon = Icons.Filled.Widgets,
                        leadingTint = vc.purple,
                        trailingValue = "5",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.WorkspaceLayout
                        },
                        modifier = Modifier.testTag("settings_menu_widget_studio")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Rhythm",
                        leadingIcon = Icons.Filled.Schedule,
                        leadingTint = vc.green,
                        trailingValue = if (customization.rhythmIntervalHours > 0) {
                            "${customization.rhythmIntervalHours}h"
                        } else {
                            "Off"
                        },
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.WorkspaceLayout
                        },
                        modifier = Modifier.testTag("settings_menu_rhythm_notifications")
                    )
                }

                // 4. APPEARANCE
                EditorialSectionHeader(
                    title = "Appearance",
                    accentColor = vc.accent
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    val accentLabel = when (customization.accentKey) {
                        AppCustomization.ACCENT_CUSTOM -> customization.customAccentHex
                        AppCustomization.ACCENT_AMBER -> "Amber"
                        AppCustomization.ACCENT_CYAN -> "Cyan"
                        AppCustomization.ACCENT_EMERALD -> "Emerald"
                        AppCustomization.ACCENT_PLATINUM -> "Platinum"
                        else -> "Crimson"
                    }
                    CompactSettingsMenuRow(
                        title = "App Icon",
                        leadingIcon = Icons.Filled.Apps,
                        leadingTint = vc.accent,
                        trailingValue = selectedAppIconBackground.displayName,
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.AppearanceTheme
                        },
                        modifier = Modifier.testTag("settings_menu_app_icon")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Theme & Color",
                        leadingIcon = Icons.Filled.Palette,
                        leadingTint = vc.accent,
                        trailingValue = "${if (theme == "dark") "Dark" else "Light"} · $accentLabel",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.AppearanceTheme
                        },
                        modifier = Modifier.testTag("settings_menu_appearance_theme")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Glass & Zen",
                        leadingIcon = Icons.Filled.SelfImprovement,
                        leadingTint = vc.indigo,
                        trailingValue = if (customization.zenMode) "Zen" else customization.glassStyle.replaceFirstChar { it.uppercase() },
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.AppearanceTheme
                        },
                        modifier = Modifier.testTag("settings_menu_glass_zen")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    val hapticLabel = when (customization.effectiveHapticLevel()) {
                        AppCustomization.HAPTIC_SUBTLE -> "Subtle"
                        AppCustomization.HAPTIC_OFF -> "Off"
                        else -> "Crisp"
                    }
                    CompactSettingsMenuRow(
                        title = "Haptics",
                        leadingIcon = Icons.Filled.TouchApp,
                        leadingTint = vc.amber,
                        trailingValue = hapticLabel,
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.AppearanceTheme
                        },
                        modifier = Modifier.testTag("settings_menu_haptics")
                    )
                }

                // 5. DATA
                EditorialSectionHeader(
                    title = "Data",
                    accentColor = vc.rose
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    CompactSettingsMenuRow(
                        title = "Health Sync",
                        leadingIcon = Icons.Filled.MonitorHeart,
                        leadingTint = vc.rose,
                        trailingValue = if (customization.autoSyncWatchVitals) "Auto" else "Manual",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.HealthData
                        },
                        modifier = Modifier.testTag("settings_menu_health_data")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Backup",
                        leadingIcon = Icons.Filled.CloudDownload,
                        leadingTint = vc.blue,
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.HealthData
                        },
                        modifier = Modifier.testTag("settings_menu_json_backup")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    val hasUpdate = appUpdateInfo?.isUpdateAvailable == true
                    CompactSettingsMenuRow(
                        title = "Updates",
                        leadingIcon = Icons.Filled.SystemUpdate,
                        leadingTint = if (hasUpdate) vc.accent else vc.muted,
                        trailingValue = if (hasUpdate) {
                            "Update"
                        } else {
                            "v${BuildConfig.VERSION_NAME}"
                        },
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.HealthData
                        },
                        modifier = Modifier.testTag("settings_menu_updates_account")
                    )
                }
            }
        } else {
            // DEDICATED DRILL-DOWN SUBMENU WITH "< Settings" BACK HEADER
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_submenu_${submenu.name.lowercase()}"),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosLargeTitleHeader(
                    title = submenu.title,
                    backLabel = "Settings",
                    onBack = {
                        haptics.tap()
                        activeSubmenu = null
                    },
                    trailing = if (submenu == SettingsSubmenu.ProRewards && !proState.proActive) {
                        {
                            ProTrialPillBadge(
                                label = if (proState.trialUsed) "Pro" else "7d Trial",
                                onClick = {
                                    onOpenPaywall(if (proState.trialUsed) null else "7-Day Trial • ₹10")
                                },
                                modifier = Modifier.testTag("settings_pro_header_trial_pill")
                            )
                        }
                    } else {
                        null
                    }
                )

                when (submenu) {
                    SettingsSubmenu.ProfileIdentity -> ProfileIdentitySubmenuContent(
                        displayName = displayName,
                        accountSubtitle = accountSubtitle,
                        primaryGoal = primaryGoal,
                        stepTarget = stepTarget,
                        customization = customization,
                        isPro = isPro,
                        onLaunchGalleryPicker = launchGalleryPicker,
                        onRemoveProfilePhoto = onRemoveProfilePhoto,
                        onUpdateProfile = onUpdateProfile,
                        onUpdateCustomization = onUpdateCustomization
                    )

                    SettingsSubmenu.ProRewards -> ProAndRewardsSubmenuContent(
                        isPro = isPro,
                        proState = proState,
                        todoTasks = todoTasks,
                        todoXp = todoXp,
                        remainingSmartUsesToday = remainingSmartUsesToday,
                        dailySmartAllowanceToday = dailySmartAllowanceToday,
                        onOpenPaywall = onOpenPaywall,
                        onRestorePurchases = onRestorePurchases,
                        onOpenSmartLimitSheet = onOpenSmartLimitSheet
                    )

                    SettingsSubmenu.WorkspaceLayout -> WorkspaceLayoutSubmenuContent(
                        displayName = displayName,
                        customization = customization,
                        isPro = isPro,
                        stepLog = stepLog,
                        stepTarget = stepTarget,
                        todayKey = todayKey,
                        todaysCalories = todaysCalories,
                        calorieTarget = calorieTarget,
                        todaysProtein = todaysProtein,
                        todaysCarbs = todaysCarbs,
                        todaysFats = todaysFats,
                        wellnessLogs = wellnessLogs,
                        todoTasks = todoTasks,
                        todoXp = todoXp,
                        todoRemindersEnabled = todoRemindersEnabled,
                        onUpdateCustomization = onUpdateCustomization,
                        onOpenPaywall = onOpenPaywall,
                        runWithNotificationPermission = runWithNotificationPermission,
                        onSendTestThreeHourAlert = onSendTestThreeHourAlert,
                        onSendTestFoodAlert = onSendTestFoodAlert,
                        onSendTestStepAlert = onSendTestStepAlert,
                        onPinHydrationWidget = onPinHydrationWidget,
                        onPinPriorityWidget = onPinPriorityWidget,
                        onPinStepsWidget = onPinStepsWidget,
                        onPinFuelWidget = onPinFuelWidget,
                        onPinChecklistWidget = onPinChecklistWidget,
                        formatHourLabel = ::formatHourLabel
                    )

                    SettingsSubmenu.AppearanceTheme -> AppearanceThemeSubmenuContent(
                        theme = theme,
                        customization = customization,
                        isPro = isPro,
                        selectedAppIconBackground = selectedAppIconBackground,
                        matchAppIconToTheme = matchAppIconToTheme,
                        isRoyalGoldIconUnlocked = isRoyalGoldIconUnlocked,
                        tapasyaUnlocked = tapasyaUnlocked,
                        onSelectAppIconBackground = onSelectAppIconBackground,
                        onToggleMatchAppIconToTheme = onToggleMatchAppIconToTheme,
                        onThemeChange = onThemeChange,
                        onUpdateCustomization = onUpdateCustomization,
                        onOpenPaywall = onOpenPaywall
                    )

                    SettingsSubmenu.HealthData -> HealthDataSubmenuContent(
                        customization = customization,
                        appUpdateInfo = appUpdateInfo,
                        onOpenHealthConnect = onOpenHealthConnect,
                        onUpdateCustomization = onUpdateCustomization,
                        onDownloadUpdate = onDownloadUpdate,
                        onReplayTutorial = onReplayTutorial,
                        onExportData = onExportData,
                        onImportData = onImportData,
                        onSignOut = onSignOut,
                        onRequestClearAll = { showConfirmDeleteSheet = true },
                        onShowMessage = onShowMessage,
                        onDiscoverVersionEasterEgg = onDiscoverVersionEasterEgg
                    )
                }
            }
        }
    }

    if (showCalendarSheet) {
        val dayWorkouts = remember(workouts, selectedCalendarDateKey) {
            workouts.count { it.date == selectedCalendarDateKey }
        }
        val dayHabits = remember(habits, selectedCalendarDateKey) {
            habits.count { selectedCalendarDateKey in it.completions }
        }
        val dayMeals = remember(foodLogs, selectedCalendarDateKey) {
            foodLogs.count { it.date == selectedCalendarDateKey }
        }
        val dayWellness = remember(wellnessLogs, selectedCalendarDateKey) {
            wellnessLogs.firstOrNull { it.date == selectedCalendarDateKey }
        }

        IosBottomSheet(
            onDismissRequest = { showCalendarSheet = false },
            title = "Calendar"
        ) {
            InteractiveWeekCalendarPager(
                selectedDateKey = selectedCalendarDateKey,
                todayKey = todayKey,
                monthLabelForWeekOffset = monthLabelForWeekOffset,
                daysForWeekOffset = daysForWeekOffset,
                onSelectDate = { selectedCalendarDateKey = it }
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Habits" to "$dayHabits",
                    "Train" to "$dayWorkouts",
                    "Meals" to "$dayMeals",
                    "Sleep" to (dayWellness?.let { "${it.sleepHours}h" } ?: "—")
                ).forEach { (label, value) ->
                    LumaBentoCard(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 8.dp)
                    ) {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleMedium,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted
                        )
                    }
                }
            }
        }
    }

    if (showPrWallSheet) {
        IosBottomSheet(
            onDismissRequest = { showPrWallSheet = false },
            title = "PR Wall"
        ) {
            if (!isPro) {
                ProLockedFeatureCard(
                    title = "Personal Records",
                    subtitle = "Track Strength, Hypertrophy & Calisthenics PRs.",
                    icon = Icons.Filled.EmojiEvents,
                    ctaLabel = "Unlock Pro",
                    onUnlockClick = {
                        showPrWallSheet = false
                        onOpenPaywall("Personal Records Wall")
                    },
                    modifier = Modifier.testTag("settings_pr_wall_locked_card")
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "All" to "All",
                        TrainingDiscipline.STRENGTH to "Strength",
                        TrainingDiscipline.HYPERTROPHY to "Hypertrophy",
                        TrainingDiscipline.CALISTHENICS to "Cali"
                    ).forEach { (key, label) ->
                        val active = selectedTrophyFilter == key
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (active) vc.amber.copy(alpha = 0.18f) else vc.surfaceField)
                                .border(
                                    BorderStroke(1.dp, if (active) vc.amber else vc.border),
                                    RoundedCornerShape(999.dp)
                                )
                                .clickable {
                                    haptics.select()
                                    selectedTrophyFilter = key
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) vc.amber else vc.muted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                if (filteredTrophies.isEmpty()) {
                    MinimalEmptyStateCard(
                        icon = Icons.Filled.EmojiEvents,
                        title = "No PRs Yet",
                        subtitle = "Log workouts in Train.",
                        actionLabel = "Train",
                        onAction = {
                            showPrWallSheet = false
                            onNavigateToTrain()
                        },
                        actionTestTag = "settings_pr_wall_open_train_button"
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        filteredTrophies.take(6).chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { trophy ->
                                    PrTrophyCard(
                                        trophy = trophy,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowItems.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showConfirmDeleteSheet) {
        IosBottomSheet(
            onDismissRequest = { showConfirmDeleteSheet = false },
            title = "Clear Data?"
        ) {
            Text(
                text = "Deletes all local logs and goals on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = vc.foreground.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            PrimaryAccentButton(
                text = "Delete All",
                onClick = {
                    haptics.warning()
                    onClearAllData()
                    showConfirmDeleteSheet = false
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_confirm_delete_button")
            )
            Spacer(modifier = Modifier.height(10.dp))
            IosSecondaryButton(
                text = "Cancel",
                onClick = { showConfirmDeleteSheet = false },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun formatHourLabel(hour24: Int): String {
    val safe = hour24.coerceIn(0, 23)
    return when {
        safe == 0 -> "12 AM"
        safe < 12 -> "$safe AM"
        safe == 12 -> "12 PM"
        else -> "${safe - 12} PM"
    }
}

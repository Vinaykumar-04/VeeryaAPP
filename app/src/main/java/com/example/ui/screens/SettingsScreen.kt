package com.example.ui.screens

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.DashboardCustomize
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppCustomization
import com.example.data.AppIconBackground
import com.example.data.DateUtils
import com.example.data.FoodLog
import com.example.data.NutritionGoal
import com.example.data.ProEntitlementState
import com.example.data.StepLog
import com.example.data.TodoTask
import com.example.data.WarriorRewardRank
import com.example.data.WellnessLog
import com.example.firebase.UserProfile
import com.example.notifications.VeeryaNotificationManager
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ProTrialPillBadge
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.SectionHeading
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.update.AppUpdateInfo

@Composable
fun SettingsScreen(
    theme: String,
    customization: AppCustomization,
    stepLog: StepLog,
    foodLogs: List<FoodLog>,
    nutritionGoal: NutritionGoal?,
    wellnessLogs: List<WellnessLog> = emptyList(),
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
    onToggleDeveloperProPreview: (Boolean) -> Unit = {},
    onOpenSmartLimitSheet: () -> Unit = {},
    onOpenHealthConnect: () -> Unit = {},
    appUpdateInfo: AppUpdateInfo? = null,
    onDownloadUpdate: () -> Unit = {},
    selectedAppIconBackground: AppIconBackground = AppIconBackground.OBSIDIAN,
    matchAppIconToTheme: Boolean = false,
    isRoyalGoldIconUnlocked: Boolean = false,
    onSelectAppIconBackground: (AppIconBackground) -> Unit = {},
    onToggleMatchAppIconToTheme: (Boolean) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    backLabel: String = "Back",
    onBack: (() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val haptics = LocalVeeryaHaptics.current

    var activeSubmenu by remember { mutableStateOf<SettingsSubmenu?>(null) }
    var showConfirmDeleteSheet by remember { mutableStateOf(false) }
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

    val displayName = userProfile?.displayName?.ifBlank { "Veerya Member" } ?: "Veerya Member"
    val accountSubtitle = userProfile?.email?.ifBlank { null }
        ?: userPhoneNumber?.ifBlank { null }
        ?: "Account"
    val primaryGoal = userProfile?.primaryGoal?.ifBlank { "Discipline" } ?: "Discipline"
    val stepTarget = stepLog.target

    val todayKey = remember { DateUtils.localDateKey() }
    val todaysMeals = remember(foodLogs, todayKey) { foodLogs.filter { it.date == todayKey } }
    val todaysCalories = todaysMeals.sumOf { it.calories }
    val todaysProtein = todaysMeals.sumOf { it.protein }
    val todaysCarbs = todaysMeals.sumOf { it.carbs }
    val todaysFats = todaysMeals.sumOf { it.fats }
    val calorieTarget = nutritionGoal?.targetCalories ?: 2200
    val warriorRank = remember(todoXp) { WarriorRewardRank.rankForXp(todoXp) }

    AnimatedContent(
        targetState = activeSubmenu,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "settings_drilldown_content"
    ) { submenu ->
        if (submenu == null) {
            // ROOT MINIMALIST APPLE-STYLE GROUPED SETTINGS MENU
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

                // 1. PROFILE & IDENTITY
                EditorialSectionHeader(
                    title = "Profile & Identity",
                    kicker = "ACCOUNT",
                    accentColor = vc.accent
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    CompactSettingsMenuRow(
                        title = "Profile & Avatar",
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
                        title = "Workspace Title & Motto",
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

                // 2. VEERYA PRO & WARRIOR REWARDS
                EditorialSectionHeader(
                    title = "Pro & Rewards",
                    kicker = "MEMBERSHIP",
                    accentColor = vc.accent
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    CompactSettingsMenuRow(
                        title = "Veerya Pro",
                        leadingIcon = Icons.Filled.WorkspacePremium,
                        leadingTint = vc.accent,
                        trailingValue = when {
                            proState.isTrialActiveNow() -> "Trial · ${proState.trialDaysRemaining()}d left"
                            isPro -> "Active"
                            proState.trialUsed -> "Upgrade"
                            else -> "7-Day Trial"
                        },
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.ProRewards
                        },
                        modifier = Modifier.testTag("settings_menu_pro_rewards")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Warrior Rank & XP",
                        leadingIcon = Icons.Filled.EmojiEvents,
                        leadingTint = vc.amber,
                        trailingValue = "$warriorRank · $todoXp XP",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.ProRewards
                        },
                        modifier = Modifier.testTag("settings_menu_warrior_rewards")
                    )
                }

                // 3. WORKSPACE & LAYOUT
                EditorialSectionHeader(
                    title = "Workspace & Layout",
                    kicker = "PERSONALIZATION",
                    accentColor = vc.cyan
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    val visibleHomeCards = AppCustomization.DEFAULT_HOME_CARD_ORDER.count {
                        customization.isHomeCardVisible(it)
                    }
                    CompactSettingsMenuRow(
                        title = "Home Cards & Layout",
                        leadingIcon = Icons.Filled.DashboardCustomize,
                        leadingTint = vc.cyan,
                        trailingValue = "$visibleHomeCards/${AppCustomization.DEFAULT_HOME_CARD_ORDER.size} shown",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.WorkspaceLayout
                        },
                        modifier = Modifier.testTag("settings_menu_workspace_layout")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Widget Studio",
                        leadingIcon = Icons.Filled.Widgets,
                        leadingTint = vc.purple,
                        trailingValue = "5 Resizable",
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.WorkspaceLayout
                        },
                        modifier = Modifier.testTag("settings_menu_widget_studio")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Rhythm Notifications",
                        leadingIcon = Icons.Filled.Schedule,
                        leadingTint = vc.green,
                        trailingValue = if (customization.rhythmIntervalHours > 0) {
                            "Every ${customization.rhythmIntervalHours}h"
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

                // 4. APPEARANCE & THEME
                EditorialSectionHeader(
                    title = "Appearance & Theme",
                    kicker = "VISUAL OPTICS",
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
                        title = "App Icon Background",
                        leadingIcon = Icons.Filled.Apps,
                        leadingTint = vc.accent,
                        trailingValue = if (matchAppIconToTheme) {
                            "${selectedAppIconBackground.displayName} · Auto"
                        } else {
                            selectedAppIconBackground.displayName
                        },
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.AppearanceTheme
                        },
                        modifier = Modifier.testTag("settings_menu_app_icon")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Color Wheel, #HEX & Presets",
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
                        title = "Glass Optics & Zen Mode",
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
                        title = "Haptics & Tactile",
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

                // 5. HEALTH & DATA
                EditorialSectionHeader(
                    title = "Health & Data",
                    kicker = "SYNC & BACKUP",
                    accentColor = vc.rose
                )
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    CompactSettingsMenuRow(
                        title = "Health Connect Sync",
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
                        title = "JSON Backup (Export / Import)",
                        leadingIcon = Icons.Filled.CloudDownload,
                        leadingTint = vc.blue,
                        onClick = {
                            haptics.tap()
                            activeSubmenu = SettingsSubmenu.HealthData
                        },
                        modifier = Modifier.testTag("settings_menu_json_backup")
                    )
                    IosHairlineDivider(insetStart = 58.dp)
                    CompactSettingsMenuRow(
                        title = "Updates & Account",
                        leadingIcon = Icons.Filled.SystemUpdate,
                        leadingTint = vc.muted,
                        trailingValue = if (appUpdateInfo?.isUpdateAvailable == true) {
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
                                label = if (proState.trialUsed) "Unlock Pro" else "PRO • 7-Day Trial",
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
                        onToggleDeveloperProPreview = onToggleDeveloperProPreview,
                        onOpenSmartLimitSheet = onOpenSmartLimitSheet
                    )

                    SettingsSubmenu.WorkspaceLayout -> WorkspaceLayoutSubmenuContent(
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
                        onShowMessage = onShowMessage
                    )
                }
            }
        }
    }

    if (showConfirmDeleteSheet) {
        IosBottomSheet(
            onDismissRequest = { showConfirmDeleteSheet = false },
            title = "Clear All Data?"
        ) {
            Text(
                text = "This removes all habits, workouts, meals, steps, wellness logs, and goals stored locally on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = vc.foreground.copy(alpha = 0.65f)
            )
            Spacer(modifier = Modifier.height(16.dp))
            PrimaryAccentButton(
                text = "Delete Everything",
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

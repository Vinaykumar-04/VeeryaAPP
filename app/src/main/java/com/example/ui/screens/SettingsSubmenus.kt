package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material.icons.filled.ViewCompact
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.AppCustomization
import com.example.data.AppIconBackground
import com.example.data.ProEntitlementState
import com.example.data.QuoteScreenContext
import com.example.data.ScheduleWittyQuotes
import com.example.data.StepLog
import com.example.data.TodoTask
import com.example.data.UserScheduleContext
import com.example.data.WarriorRewardRank
import com.example.data.WellnessLog
import com.example.ui.components.rememberLiveClockSnapshot
import com.example.ui.components.rememberSevenTapTelemetryTrigger
import com.example.firebase.ProfileConstraints
import com.example.monetization.VeeryaRewardedAdManager
import com.example.ui.components.AppIconSwitcherCard
import com.example.ui.components.AppTelemetryBuildInfoSheet
import com.example.ui.components.BrandLogoCustomizerCard
import com.example.ui.components.CustomPreferencesStudioCard
import com.example.ui.components.GlassOpticsLabSection
import com.example.ui.components.GuestAccountLinkSheet
import com.example.ui.components.InteractiveColorWheelStudio
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosListRow
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProTrialPillBadge
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SectionHeading
import com.example.ui.components.StyledTextField
import com.example.ui.components.ThemePresetsAndSlotsSection
import com.example.ui.components.WidgetStudioCard
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.readableAccentText
import com.example.update.AppUpdateInfo
import com.google.firebase.auth.FirebaseAuth
import androidx.compose.material.icons.filled.Link
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

internal enum class SettingsSubmenu(val title: String) {
    ProfileIdentity("Profile & Identity"),
    ProRewards("Pro & Warrior Rewards"),
    WorkspaceLayout("Workspace & Layout"),
    AppearanceTheme("Appearance & Theme"),
    HealthData("Health & Data")
}

private data class AccentOptionItem(
    val key: String,
    val label: String,
    val swatch: Color,
    val checkTint: Color
)

private val submenuAccentOptions = listOf(
    AccentOptionItem(AppCustomization.ACCENT_CRIMSON, "Crimson", CrimsonAccent, Color.White),
    AccentOptionItem(AppCustomization.ACCENT_AMBER, "Amber", Color(0xFFF59E0B), Color.Black),
    AccentOptionItem(AppCustomization.ACCENT_CYAN, "Cyan", Color(0xFF06B6D4), Color.Black),
    AccentOptionItem(AppCustomization.ACCENT_EMERALD, "Emerald", Color(0xFF10B981), Color.Black),
    AccentOptionItem(AppCustomization.ACCENT_PLATINUM, "Platinum", Color(0xFFE4E4EC), Color.Black)
)

/**
 * Compact Apple-style grouped Settings row: single-line icon + label + optional
 * muted trailing value + subtle chevron, strictly 52dp minimum height.
 */
@Composable
internal fun CompactSettingsMenuRow(
    title: String,
    leadingIcon: ImageVector,
    leadingTint: Color,
    trailingValue: String? = null,
    titleColor: Color? = null,
    showChevron: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosIconTile(
            icon = leadingIcon,
            backgroundColor = leadingTint,
            size = 30.dp,
            iconSize = 16.dp
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium,
            color = titleColor ?: vc.foreground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingValue.isNullOrBlank()) {
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.bodySmall,
                color = vc.foreground.copy(alpha = 0.65f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = vc.muted.copy(alpha = 0.65f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProfileIdentitySubmenuContent(
    displayName: String,
    accountSubtitle: String,
    primaryGoal: String,
    stepTarget: Int,
    customization: AppCustomization,
    isPro: Boolean = false,
    onLaunchGalleryPicker: () -> Unit,
    onRemoveProfilePhoto: () -> Unit,
    onUpdateProfile: (displayName: String, primaryGoal: String, dailyStepTarget: Int) -> Unit,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    var editedName by remember(displayName) { mutableStateOf(displayName) }
    var editedGoal by remember(primaryGoal) { mutableStateOf(primaryGoal) }
    var editedStepTarget by remember(stepTarget) { mutableIntStateOf(stepTarget) }
    val stepPresets = listOf(6000, 8000, 10000, 12000, 15000)

    var titleDraft by remember(customization.customHomeTitle) { mutableStateOf(customization.customHomeTitle) }
    var mottoDraft by remember(customization.customHomeMotto) { mutableStateOf(customization.customHomeMotto) }

    LaunchedEffect(titleDraft, mottoDraft) {
        if (titleDraft != customization.customHomeTitle || mottoDraft != customization.customHomeMotto) {
            delay(350L)
            onUpdateCustomization { c ->
                c.copy(
                    customHomeTitle = titleDraft,
                    customHomeMotto = mottoDraft
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Avatar & Account Card
        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .testTag("settings_avatar_picker")
                        .clickable {
                            haptics.tap()
                            onLaunchGalleryPicker()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    ProfileAvatar(
                        photoPath = customization.profilePhotoPath,
                        displayName = editedName.ifBlank { displayName },
                        size = 60.dp,
                        isPro = isPro,
                        contentDescription = "Choose profile picture from gallery"
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(vc.accent)
                            .border(BorderStroke(1.5.dp, vc.background), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CameraAlt,
                            contentDescription = "Change photo",
                            tint = vc.onAccent,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = editedName.ifBlank { displayName },
                        style = MaterialTheme.typography.titleLarge,
                        color = vc.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = accountSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.foreground.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IosSecondaryButton(
                    text = "Choose Photo",
                    icon = Icons.Filled.PhotoLibrary,
                    onClick = {
                        haptics.tap()
                        onLaunchGalleryPicker()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_pick_photo_button")
                )
                if (customization.profilePhotoPath.isNotBlank()) {
                    IosSecondaryButton(
                        text = "Remove",
                        tintColor = vc.red,
                        onClick = {
                            haptics.warning()
                            onRemoveProfilePhoto()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_remove_photo_button")
                    )
                }
            }
        }

        // Profile Details & Daily Goals
        SectionHeading(title = "Identity & Focus")
        LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
            StyledTextField(
                value = editedName,
                onValueChange = {
                    if (it.length <= ProfileConstraints.MAX_DISPLAY_NAME_LEN) {
                        editedName = it
                    }
                },
                label = "Display Name",
                placeholder = "Your name",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_profile_name_input")
            )

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "PRIMARY FOCUS",
                style = MaterialTheme.typography.labelMedium,
                color = vc.foreground.copy(alpha = 0.65f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProfileConstraints.ALLOWED_GOALS.forEach { goal ->
                    SelectableChip(
                        label = goal,
                        selected = editedGoal == goal,
                        onClick = {
                            haptics.select()
                            editedGoal = goal
                        },
                        modifier = Modifier.testTag("settings_goal_${goal.lowercase().replace(" ", "_")}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "DAILY STEP TARGET",
                style = MaterialTheme.typography.labelMedium,
                color = vc.foreground.copy(alpha = 0.65f),
                modifier = Modifier.padding(bottom = 8.dp)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stepPresets.forEach { preset ->
                    SelectableChip(
                        label = numberFmt.format(preset),
                        selected = editedStepTarget == preset,
                        onClick = {
                            haptics.select()
                            editedStepTarget = preset
                        },
                        modifier = Modifier.testTag("settings_step_target_$preset")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            PrimaryAccentButton(
                text = "Save Profile",
                onClick = {
                    haptics.success()
                    onUpdateProfile(editedName, editedGoal, editedStepTarget)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_save_profile_button")
            )
        }

        // Workspace Header Title & Subtitle Motto
        SectionHeading(title = "Workspace Header")
        LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
            StyledTextField(
                value = titleDraft,
                onValueChange = { titleDraft = it.take(40) },
                label = "Workspace Title",
                placeholder = displayName.substringBefore(" ").ifBlank { "Veerya" },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_workspace_title_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            StyledTextField(
                value = mottoDraft,
                onValueChange = { mottoDraft = it.take(64) },
                label = "Subtitle Motto",
                placeholder = "Let's continue your Charya's",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_workspace_motto_input")
            )
        }
    }
}

@Composable
internal fun ProAndRewardsSubmenuContent(
    isPro: Boolean,
    proState: ProEntitlementState,
    todoTasks: List<TodoTask>,
    todoXp: Int,
    remainingSmartUsesToday: Int,
    dailySmartAllowanceToday: Int,
    onOpenPaywall: (String?) -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenSmartLimitSheet: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val haptics = LocalVeeryaHaptics.current

    val currentRank = remember(todoXp) { WarriorRewardRank.rankForXp(todoXp) }
    val nextThreshold = remember(todoXp) { WarriorRewardRank.nextThreshold(todoXp) }
    val completedCount = remember(todoTasks) { todoTasks.count { it.completed } }
    val rankLadder = remember {
        listOf(
            "Seeker" to 0,
            "Sadhaka" to 50,
            "Yoddha" to 175,
            "Maharathi" to 350,
            "Arjuna" to 600,
            "Veera" to 1000
        )
    }
    val currentTierFloor = remember(todoXp) {
        rankLadder.lastOrNull { todoXp >= it.second }?.second ?: 0
    }
    val progressToNext = remember(todoXp, nextThreshold, currentTierFloor) {
        if (nextThreshold == null) 1f
        else ((todoXp - currentTierFloor).toFloat() / (nextThreshold - currentTierFloor).coerceAtLeast(1).toFloat())
            .coerceIn(0f, 1f)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Veerya Pro Membership Card
        val isTrialActive = proState.isTrialActiveNow()
        val trialDaysLeft = proState.trialDaysRemaining()
        val isPaidOrTrialActive = proState.isProActiveNow()
        SectionHeading(title = "Membership", trailing = proState.displayTierLabel())
        LumaBentoCard(accentHighlight = true, contentPadding = PaddingValues(0.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isTrialActive -> "Veerya Pro Trial Active"
                                isPro -> "Veerya Pro Unlocked"
                                proState.trialUsed -> "Trial Ended"
                                else -> "Upgrade to Veerya Pro"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = when {
                                isTrialActive -> {
                                    val dayLabel = if (trialDaysLeft == 1) "day" else "days"
                                    "Pro Trial • $trialDaysLeft $dayLabel left · Upgrade anytime for ₹499/yr"
                                }
                                isPaidOrTrialActive ->
                                    if (proState.effectivePlan == ProEntitlementState.TIER_FOUNDER_LIFETIME) {
                                        "Founder Lifetime entitlement · Synced to your verified email"
                                    } else {
                                        "Active Veerya Pro entitlement · Synced to your account"
                                    }
                                proState.trialUsed ->
                                    "Unlock Veerya Pro (₹499/yr) for unlimited coaching, Watch sync & PR Wall"
                                else ->
                                    "Full Pro access for 7 days • One-time ₹10 pass, no auto-debit"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.foreground.copy(alpha = 0.65f)
                        )
                    }
                    when {
                        isTrialActive -> {
                            val dayLabel = if (trialDaysLeft == 1) "day" else "days"
                            ProBadgeChip(
                                text = "Pro Trial • $trialDaysLeft $dayLabel left",
                                modifier = Modifier.testTag("settings_membership_trial_active_pill")
                            )
                        }
                        isPaidOrTrialActive -> {
                            ProBadgeChip(text = "ACTIVE")
                        }
                        !proState.trialUsed -> {
                            ProTrialPillBadge(
                                onClick = { onOpenPaywall("7-Day Trial • ₹10") },
                                modifier = Modifier.testTag("settings_membership_pro_trial_pill")
                            )
                        }
                        else -> {
                            ProBadgeChip(text = "PRO")
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PrimaryAccentButton(
                        text = when {
                            isTrialActive -> "Upgrade Now (₹499/yr)"
                            isPaidOrTrialActive -> "View Plans"
                            proState.trialUsed -> "Unlock Pro (₹499/yr)"
                            else -> "Start 7-Day Trial • ₹10"
                        },
                        icon = Icons.Filled.WorkspacePremium,
                        onClick = {
                            haptics.select()
                            onOpenPaywall(null)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_open_paywall_button")
                    )
                    IosSecondaryButton(
                        text = "Restore",
                        icon = Icons.Filled.RestartAlt,
                        onClick = {
                            haptics.tap()
                            onRestorePurchases()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_restore_purchases_button")
                    )
                }
            }

            if (BuildConfig.PLAY_BILLING_ENABLED) {
                IosHairlineDivider(insetStart = 66.dp)
                IosListRow(
                    title = "Manage on Google Play",
                    subtitle = "View or cancel subscriptions in Play Store",
                    leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                    leadingTint = vc.blue,
                    showChevron = true,
                    modifier = Modifier.testTag("settings_manage_play_subscriptions"),
                    onClick = {
                        haptics.tap()
                        runCatching {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://play.google.com/store/account/subscriptions")
                            )
                            context.startActivity(intent)
                        }
                    }
                )
            }
        }

        // 2. Warrior Rank Progression (Seeker -> Veera) & XP Breakdown
        SectionHeading(title = "Warrior Rank & XP", trailing = "$todoXp XP")
        LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = currentRank,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = if (nextThreshold != null) {
                            "${nextThreshold - todoXp} XP to next rank"
                        } else {
                            "Highest Warrior Rank achieved"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.foreground.copy(alpha = 0.65f)
                    )
                }
                IosIconTile(
                    icon = Icons.Filled.EmojiEvents,
                    backgroundColor = vc.amber,
                    size = 40.dp,
                    iconSize = 20.dp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearAccentProgress(
                progressFraction = progressToNext,
                color = vc.accent,
                height = 7.dp
            )
            Spacer(modifier = Modifier.height(12.dp))

            // XP Breakdown Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                XpStatChip(
                    value = "+${WarriorRewardRank.XP_PER_TASK}",
                    label = "Per Task",
                    modifier = Modifier.weight(1f)
                )
                XpStatChip(
                    value = "+${WarriorRewardRank.XP_CLEAR_ALL_BONUS}",
                    label = "Clear Bonus",
                    modifier = Modifier.weight(1f)
                )
                XpStatChip(
                    value = "$completedCount",
                    label = "Completed",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            IosHairlineDivider()
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rankLadder.forEach { (rankName, threshold) ->
                    val unlocked = todoXp >= threshold
                    val isCurrent = rankName == currentRank
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isCurrent -> vc.accent
                                            unlocked -> vc.green
                                            else -> vc.muted.copy(alpha = 0.35f)
                                        }
                                    )
                            )
                            Text(
                                text = rankName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                color = if (unlocked) vc.foreground else vc.foreground.copy(alpha = 0.50f)
                            )
                        }
                        Text(
                            text = if (threshold == 0) "Start" else "$threshold XP",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCurrent) readableAccentText(vc.accent, vc.isDark) else vc.foreground.copy(alpha = 0.65f)
                        )
                    }
                }
            }
        }

        // 3. Daily Smart AI Quota
        SectionHeading(title = "Daily Smart Quota")
        LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    IosIconTile(
                        icon = Icons.Filled.AutoAwesome,
                        backgroundColor = vc.accent,
                        size = 36.dp,
                        iconSize = 18.dp
                    )
                    Column {
                        Text(
                            text = if (isPro) "Unlimited Smart Uses" else "$remainingSmartUsesToday / $dailySmartAllowanceToday Remaining Today",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground
                        )
                        Text(
                            text = when {
                                isPro -> "AI Split Generator & Meal Estimator unlocked"
                                VeeryaRewardedAdManager.ADS_ENABLED -> "Watch a short video to earn +2 bonus uses today"
                                else -> "Resets daily at midnight · Upgrade for unlimited AI"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.foreground.copy(alpha = 0.65f)
                        )
                    }
                }
            }

            if (!isPro) {
                Spacer(modifier = Modifier.height(12.dp))
                if (VeeryaRewardedAdManager.ADS_ENABLED) {
                    IosSecondaryButton(
                        text = "Earn +2 Bonus Uses (Video)",
                        icon = Icons.Filled.PlayCircle,
                        onClick = {
                            haptics.tap()
                            onOpenSmartLimitSheet()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_rewarded_ad_bonus_button")
                    )
                } else {
                    IosSecondaryButton(
                        text = "Upgrade to Veerya Pro",
                        icon = Icons.Filled.WorkspacePremium,
                        onClick = {
                            haptics.tap()
                            onOpenPaywall("Unlimited Smart Uses")
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_smart_quota_upgrade_button")
                    )
                }
            }
        }
    }
}

@Composable
private fun XpStatChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = vc.surfaceElevated,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = vc.foreground
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = vc.foreground.copy(alpha = 0.65f),
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun WorkspaceLayoutSubmenuContent(
    displayName: String,
    customization: AppCustomization,
    isPro: Boolean,
    stepLog: StepLog,
    stepTarget: Int,
    todayKey: String,
    todaysCalories: Int,
    calorieTarget: Int,
    todaysProtein: Int,
    todaysCarbs: Int,
    todaysFats: Int,
    wellnessLogs: List<WellnessLog>,
    todoTasks: List<TodoTask>,
    todoXp: Int,
    todoRemindersEnabled: Boolean,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onOpenPaywall: (String?) -> Unit,
    runWithNotificationPermission: (() -> Unit) -> Unit,
    onSendTestThreeHourAlert: () -> Unit,
    onSendTestFoodAlert: () -> Unit,
    onSendTestStepAlert: () -> Unit,
    onPinHydrationWidget: () -> Unit,
    onPinPriorityWidget: () -> Unit,
    onPinStepsWidget: () -> Unit,
    onPinFuelWidget: () -> Unit,
    onPinChecklistWidget: () -> Unit,
    formatHourLabel: (Int) -> String
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val todayWellnessForWidget = wellnessLogs.firstOrNull { it.date == todayKey }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 0. Quotes & Persona Studio (Voice Persona, Humor Level, Occasional Roasts & Live Preview)
        QuotesPersonaStudioCard(
            displayName = displayName,
            customization = customization,
            todayWellness = todayWellnessForWidget,
            onUpdateCustomization = onUpdateCustomization
        )

        // 1. Home Card Order, Visibility, Units & Biometrics
        CustomPreferencesStudioCard(
            customization = customization,
            isPro = isPro,
            onUpdateCustomization = onUpdateCustomization,
            onRequestPro = { onOpenPaywall("Watch Biometrics & Custom Studio") }
        )

        // 2. Weight Unit & Compact Density Quick Card
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FitnessCenter,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Weight Units",
                        style = MaterialTheme.typography.titleSmall,
                        color = vc.foreground
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                IosSegmentedControl(
                    options = listOf("kg", "lbs"),
                    selectedOption = customization.weightUnit,
                    onSelect = { unit ->
                        haptics.select()
                        onUpdateCustomization { it.copy(weightUnit = unit) }
                    },
                    testTagPrefix = "settings_weight_unit"
                )
            }
        }

        // 3. Interactive Custom Widget Studio
        WidgetStudioCard(
            customization = customization,
            stepLog = stepLog,
            stepTarget = stepTarget,
            todayKey = todayKey,
            todaysCalories = todaysCalories,
            calorieTarget = calorieTarget,
            todaysProtein = todaysProtein,
            todaysCarbs = todaysCarbs,
            todaysFats = todaysFats,
            todaysWaterLiters = todayWellnessForWidget?.effectiveWaterLiters ?: 0.0,
            waterTargetLiters = todayWellnessForWidget?.effectiveWaterTargetLiters ?: 3.0,
            todoTasks = todoTasks,
            todoXp = todoXp,
            todoRemindersEnabled = todoRemindersEnabled,
            onUpdateCustomization = onUpdateCustomization,
            onPinHydrationWidget = onPinHydrationWidget,
            onPinPriorityWidget = onPinPriorityWidget,
            onPinStepsWidget = onPinStepsWidget,
            onPinFuelWidget = onPinFuelWidget,
            onPinChecklistWidget = onPinChecklistWidget
        )

        // 4. Rhythm Notifications & Alerts
        SectionHeading(title = "Rhythm Notifications")
        LumaBentoCard(accentHighlight = true, contentPadding = PaddingValues(0.dp)) {
            val activeRhythmHours = customization.rhythmIntervalHours
            val rhythmSubtitle = if (activeRhythmHours > 0) {
                "Every ${activeRhythmHours}h · ${formatHourLabel(customization.quietHoursStartHour)} – ${formatHourLabel(customization.quietHoursEndHour)}"
            } else {
                "Off · Quiet hours respected when on"
            }
            IosListRow(
                title = "Rhythm Check-Ins",
                subtitle = rhythmSubtitle,
                leadingIcon = Icons.Filled.Schedule,
                leadingTint = vc.accent
            )
            Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                val selectedIntervalLabel = when (activeRhythmHours) {
                    3 -> "Every 3h"
                    4 -> "Every 4h"
                    else -> "Off"
                }
                IosSegmentedControl(
                    options = listOf("Off", "Every 3h", "Every 4h"),
                    selectedOption = selectedIntervalLabel,
                    onSelect = { label ->
                        haptics.select()
                        val hours = when (label) {
                            "Every 3h" -> 3
                            "Every 4h" -> 4
                            else -> 0
                        }
                        if (hours > 0) {
                            runWithNotificationPermission {
                                onUpdateCustomization {
                                    it.copy(
                                        rhythmIntervalHours = hours,
                                        everyThreeHourAlertsEnabled = true
                                    )
                                }
                            }
                        } else {
                            onUpdateCustomization {
                                it.copy(
                                    rhythmIntervalHours = 0,
                                    everyThreeHourAlertsEnabled = false
                                )
                            }
                        }
                    },
                    testTagPrefix = "settings_rhythm_interval"
                )
            }

            if (activeRhythmHours > 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Active Window (Quiet Hours outside)",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted
                    )
                    val startHours = listOf(6, 7, 8, 9, 10)
                    IosSegmentedControl(
                        options = startHours.map(formatHourLabel),
                        selectedOption = formatHourLabel(
                            startHours.minByOrNull { kotlin.math.abs(it - customization.quietHoursStartHour) } ?: 8
                        ),
                        onSelect = { label ->
                            haptics.select()
                            val hour = startHours.firstOrNull { formatHourLabel(it) == label } ?: 8
                            onUpdateCustomization { it.copy(quietHoursStartHour = hour) }
                        },
                        testTagPrefix = "settings_quiet_start"
                    )
                    val endHours = listOf(20, 21, 22, 23)
                    IosSegmentedControl(
                        options = endHours.map(formatHourLabel),
                        selectedOption = formatHourLabel(
                            endHours.minByOrNull { kotlin.math.abs(it - customization.quietHoursEndHour) } ?: 21
                        ),
                        onSelect = { label ->
                            haptics.select()
                            val hour = endHours.firstOrNull { formatHourLabel(it) == label } ?: 21
                            onUpdateCustomization { it.copy(quietHoursEndHour = hour) }
                        },
                        testTagPrefix = "settings_quiet_end"
                    )
                    Text(
                        text = "Rotates Hydration, Steps & Meals · silently skips items logged in the last 2h.",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.foreground.copy(alpha = 0.65f)
                    )
                }
            }

            IosHairlineDivider(insetStart = 66.dp)

            IosListRow(
                title = "Meal Alert",
                subtitle = formatHourLabel(customization.foodReminderHour),
                leadingIcon = Icons.Filled.Restaurant,
                leadingTint = vc.green,
                trailingContent = {
                    Switch(
                        checked = customization.foodRemindersEnabled,
                        onCheckedChange = { enable ->
                            haptics.select()
                            if (enable) {
                                runWithNotificationPermission {
                                    onUpdateCustomization { it.copy(foodRemindersEnabled = true) }
                                }
                            } else {
                                onUpdateCustomization { it.copy(foodRemindersEnabled = false) }
                            }
                        },
                        modifier = Modifier.testTag("settings_food_alerts_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = vc.surfaceField,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
            if (customization.foodRemindersEnabled) {
                Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    val foodHours = listOf(9, 13, 19)
                    IosSegmentedControl(
                        options = foodHours.map(formatHourLabel),
                        selectedOption = formatHourLabel(
                            foodHours.minByOrNull { kotlin.math.abs(it - customization.foodReminderHour) } ?: 13
                        ),
                        onSelect = { label ->
                            haptics.select()
                            val hour = foodHours.firstOrNull { formatHourLabel(it) == label } ?: 13
                            onUpdateCustomization { it.copy(foodReminderHour = hour) }
                        },
                        testTagPrefix = "settings_food_hour"
                    )
                }
            }

            IosHairlineDivider(insetStart = 66.dp)

            IosListRow(
                title = "Step Alert",
                subtitle = formatHourLabel(customization.stepReminderHour),
                leadingIcon = Icons.AutoMirrored.Filled.DirectionsWalk,
                leadingTint = vc.cyan,
                trailingContent = {
                    Switch(
                        checked = customization.stepAlertsEnabled,
                        onCheckedChange = { enable ->
                            haptics.select()
                            if (enable) {
                                runWithNotificationPermission {
                                    onUpdateCustomization { it.copy(stepAlertsEnabled = true) }
                                }
                            } else {
                                onUpdateCustomization { it.copy(stepAlertsEnabled = false) }
                            }
                        },
                        modifier = Modifier.testTag("settings_step_alerts_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = vc.surfaceField,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
            if (customization.stepAlertsEnabled) {
                Box(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    val stepHours = listOf(17, 19, 21)
                    IosSegmentedControl(
                        options = stepHours.map(formatHourLabel),
                        selectedOption = formatHourLabel(
                            stepHours.minByOrNull { kotlin.math.abs(it - customization.stepReminderHour) } ?: 19
                        ),
                        onSelect = { label ->
                            haptics.select()
                            val hour = stepHours.firstOrNull { formatHourLabel(it) == label } ?: 19
                            onUpdateCustomization { it.copy(stepReminderHour = hour) }
                        },
                        testTagPrefix = "settings_step_hour"
                    )
                }
            }

            IosHairlineDivider(insetStart = 16.dp)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IosSecondaryButton(
                    text = "Rhythm",
                    icon = Icons.Filled.NotificationsActive,
                    onClick = {
                        haptics.tap()
                        runWithNotificationPermission(onSendTestThreeHourAlert)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_test_3h_alert_button")
                )
                IosSecondaryButton(
                    text = "Meal",
                    icon = Icons.Filled.Restaurant,
                    onClick = {
                        haptics.tap()
                        runWithNotificationPermission(onSendTestFoodAlert)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_test_food_alert_button")
                )
                IosSecondaryButton(
                    text = "Steps",
                    icon = Icons.AutoMirrored.Filled.DirectionsWalk,
                    onClick = {
                        haptics.tap()
                        runWithNotificationPermission(onSendTestStepAlert)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_test_step_alert_button")
                )
            }
        }
    }
}

@Composable
internal fun AppearanceThemeSubmenuContent(
    theme: String,
    customization: AppCustomization,
    isPro: Boolean,
    selectedAppIconBackground: AppIconBackground = AppIconBackground.OBSIDIAN,
    matchAppIconToTheme: Boolean = false,
    isRoyalGoldIconUnlocked: Boolean = false,
    tapasyaUnlocked: Boolean = false,
    onSelectAppIconBackground: (AppIconBackground) -> Unit = {},
    onToggleMatchAppIconToTheme: (Boolean) -> Unit = {},
    onThemeChange: (String) -> Unit,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onOpenPaywall: (String?) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Dynamic App Icon Background Switcher
        SectionHeading(title = "Launcher Icon")
        AppIconSwitcherCard(
            selectedIcon = selectedAppIconBackground,
            matchThemeColor = matchAppIconToTheme,
            isRoyalGoldUnlocked = isRoyalGoldIconUnlocked,
            onSelectIcon = onSelectAppIconBackground,
            onToggleMatchThemeColor = onToggleMatchAppIconToTheme
        )

        // 2. Centered Brand Logo Studio
        SectionHeading(title = "Brand Logo")
        BrandLogoCustomizerCard(
            customization = customization,
            tapasyaUnlocked = tapasyaUnlocked,
            onUpdateCustomization = onUpdateCustomization
        )

        // 3. Presets, Dark/Light, Color Wheel & #HEX, Glass Optics, Corners
        SectionHeading(title = "Theme & Optics")
        LumaBentoCard(accentHighlight = true, contentPadding = PaddingValues(16.dp)) {
            ThemePresetsAndSlotsSection(
                theme = theme,
                customization = customization,
                onThemeChange = onThemeChange,
                onUpdateCustomization = onUpdateCustomization
            )

            Spacer(modifier = Modifier.height(14.dp))
            IosHairlineDivider()
            Spacer(modifier = Modifier.height(14.dp))

            IosSegmentedControl(
                options = listOf("Dark", "Light"),
                selectedOption = if (theme == "dark") "Dark" else "Light",
                onSelect = { selection ->
                    haptics.select()
                    onThemeChange(if (selection == "Dark") "dark" else "light")
                },
                testTagPrefix = "settings_theme"
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                submenuAccentOptions.forEach { option ->
                    val selected = customization.accentKey == option.key
                    val lockedAccent = !isPro && option.key != AppCustomization.ACCENT_CRIMSON
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(option.swatch)
                                .border(
                                    BorderStroke(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) vc.foreground else Color.White.copy(alpha = 0.25f)
                                    ),
                                    CircleShape
                                )
                                .testTag("settings_accent_${option.key}")
                                .clickable {
                                    haptics.select()
                                    if (lockedAccent) {
                                        onOpenPaywall("Custom Accent Themes")
                                    } else {
                                        onUpdateCustomization { it.copy(accentKey = option.key) }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "${option.label} accent selected",
                                    tint = option.checkTint,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else if (lockedAccent) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "${option.label} accent requires Veerya Pro",
                                    tint = option.checkTint.copy(alpha = 0.78f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) vc.foreground else vc.muted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            InteractiveColorWheelStudio(
                currentHex = customization.customAccentHex,
                isCustomActive = customization.accentKey == AppCustomization.ACCENT_CUSTOM,
                isPro = isPro,
                onSelectHex = { hex ->
                    onUpdateCustomization {
                        it.copy(
                            accentKey = AppCustomization.ACCENT_CUSTOM,
                            customAccentHex = hex
                        )
                    }
                },
                onRequestPro = { onOpenPaywall("Custom HEX Color Wheel") }
            )

            Spacer(modifier = Modifier.height(14.dp))

            val glassLabels = listOf("Minimal", "Glossy", "Crystal")
            val selectedGlassLabel = when (customization.glassStyle) {
                AppCustomization.GLASS_MINIMAL -> "Minimal"
                AppCustomization.GLASS_CRYSTAL -> "Crystal"
                else -> "Glossy"
            }
            IosSegmentedControl(
                options = glassLabels,
                selectedOption = selectedGlassLabel,
                onSelect = { label ->
                    haptics.select()
                    val key = when (label) {
                        "Minimal" -> AppCustomization.GLASS_MINIMAL
                        "Crystal" -> AppCustomization.GLASS_CRYSTAL
                        else -> AppCustomization.GLASS_LIQUID
                    }
                    if (!isPro && key != AppCustomization.GLASS_LIQUID) {
                        onOpenPaywall("Custom Glass Styles")
                    } else {
                        onUpdateCustomization {
                            when (key) {
                                AppCustomization.GLASS_MINIMAL -> it.copy(
                                    glassStyle = key,
                                    glassRefraction = 0.30f,
                                    glassDepth = 0.14f,
                                    glassDispersion = 0.10f,
                                    glassFrost = 0.0f
                                )
                                AppCustomization.GLASS_CRYSTAL -> it.copy(
                                    glassStyle = key,
                                    glassRefraction = 0.62f,
                                    glassDepth = 0.26f,
                                    glassDispersion = 0.24f,
                                    glassFrost = 0.0f
                                )
                                else -> it.copy(
                                    glassStyle = key,
                                    glassRefraction = 0.50f,
                                    glassDepth = 0.20f,
                                    glassDispersion = 0.19f,
                                    glassFrost = 0.0f
                                )
                            }
                        }
                    }
                },
                testTagPrefix = "settings_glass"
            )

            Spacer(modifier = Modifier.height(12.dp))
            GlassOpticsLabSection(
                customization = customization,
                isPro = isPro,
                onUpdateCustomization = onUpdateCustomization,
                onRequestPro = { onOpenPaywall("Glass Optics Studio") }
            )

            Spacer(modifier = Modifier.height(14.dp))
            val cornerLabels = listOf("Brutal", "Balanced", "Fluid")
            val selectedCornerLabel = when (customization.cornerStyle) {
                AppCustomization.CORNER_BRUTAL -> "Brutal"
                AppCustomization.CORNER_FLUID -> "Fluid"
                else -> "Balanced"
            }
            IosSegmentedControl(
                options = cornerLabels,
                selectedOption = selectedCornerLabel,
                onSelect = { label ->
                    haptics.select()
                    val key = when (label) {
                        "Brutal" -> AppCustomization.CORNER_BRUTAL
                        "Fluid" -> AppCustomization.CORNER_FLUID
                        else -> AppCustomization.CORNER_BALANCED
                    }
                    if (!isPro && key != AppCustomization.CORNER_BALANCED) {
                        onOpenPaywall("Custom Themes & Glass Styles")
                    } else {
                        onUpdateCustomization { it.copy(cornerStyle = key) }
                    }
                },
                testTagPrefix = "settings_corner"
            )
        }

        // 2. Zen Mode, Density, Haptics & Reset
        SectionHeading(title = "Zen Mode & Tactile")
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            IosListRow(
                title = "Zen Mode",
                subtitle = "Hide XP bars, rank badges & heavy glass",
                leadingIcon = Icons.Filled.SelfImprovement,
                leadingTint = vc.accent,
                trailingContent = {
                    Switch(
                        checked = customization.zenMode,
                        onCheckedChange = { enabled ->
                            haptics.select()
                            onUpdateCustomization { it.copy(zenMode = enabled) }
                        },
                        modifier = Modifier.testTag("settings_zen_mode_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = vc.surfaceField,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
            IosHairlineDivider(insetStart = 66.dp)
            IosListRow(
                title = "Compact Cards",
                leadingIcon = Icons.Filled.ViewCompact,
                leadingTint = vc.cyan,
                trailingContent = {
                    Switch(
                        checked = customization.compactDensity,
                        onCheckedChange = { enabled ->
                            haptics.select()
                            onUpdateCustomization { it.copy(compactDensity = enabled) }
                        },
                        modifier = Modifier.testTag("settings_compact_density_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = vc.surfaceField,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
            IosHairlineDivider(insetStart = 66.dp)
            IosListRow(
                title = "UI Sounds",
                leadingIcon = Icons.AutoMirrored.Filled.VolumeUp,
                leadingTint = vc.cyan,
                trailingContent = {
                    Switch(
                        checked = customization.soundsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateCustomization { it.copy(soundsEnabled = enabled) }
                            if (enabled) haptics.previewSoundOn()
                        },
                        modifier = Modifier.testTag("settings_sounds_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = vc.surfaceField,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
            IosHairlineDivider(insetStart = 66.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TouchApp,
                        contentDescription = null,
                        tint = vc.amber,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Haptic Feedback",
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        modifier = Modifier.weight(1f)
                    )
                    val activeHapticLabel = when (customization.effectiveHapticLevel()) {
                        AppCustomization.HAPTIC_SUBTLE -> "Subtle"
                        AppCustomization.HAPTIC_OFF -> "Off"
                        else -> "Crisp"
                    }
                    Text(
                        text = activeHapticLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.accent
                    )
                }
                val activeHapticOption = when (customization.effectiveHapticLevel()) {
                    AppCustomization.HAPTIC_SUBTLE -> "Subtle"
                    AppCustomization.HAPTIC_OFF -> "Off"
                    else -> "Crisp"
                }
                IosSegmentedControl(
                    options = listOf("Crisp", "Subtle", "Off"),
                    selectedOption = activeHapticOption,
                    onSelect = { label ->
                        val nextLevel = when (label) {
                            "Subtle" -> AppCustomization.HAPTIC_SUBTLE
                            "Off" -> AppCustomization.HAPTIC_OFF
                            else -> AppCustomization.HAPTIC_CRISP
                        }
                        onUpdateCustomization {
                            it.copy(
                                hapticLevel = nextLevel,
                                hapticsEnabled = nextLevel != AppCustomization.HAPTIC_OFF
                            )
                        }
                        haptics.previewHapticLevel(nextLevel)
                    },
                    testTagPrefix = "settings_haptic_level"
                )
            }

            IosHairlineDivider(insetStart = 66.dp)
            IosListRow(
                title = "Reset Theme to Default",
                leadingIcon = Icons.Filled.RestartAlt,
                leadingTint = vc.muted,
                showChevron = true,
                modifier = Modifier.testTag("settings_reset_customization_button"),
                onClick = {
                    haptics.tap()
                    onThemeChange("dark")
                    val defaults = AppCustomization()
                    onUpdateCustomization { current ->
                        current.copy(
                            accentKey = defaults.accentKey,
                            customAccentHex = defaults.customAccentHex,
                            themePresetKey = defaults.themePresetKey,
                            zenMode = defaults.zenMode,
                            glassStyle = defaults.glassStyle,
                            glassRefraction = defaults.glassRefraction,
                            glassDepth = defaults.glassDepth,
                            glassDispersion = defaults.glassDispersion,
                            glassFrost = defaults.glassFrost,
                            ambientGlowEnabled = defaults.ambientGlowEnabled,
                            minimalTextMode = defaults.minimalTextMode,
                            textScaleKey = defaults.textScaleKey,
                            cornerStyle = defaults.cornerStyle,
                            compactDensity = defaults.compactDensity,
                            widgetSurfaceStyle = defaults.widgetSurfaceStyle,
                            widgetAccentKey = defaults.widgetAccentKey,
                            widgetCustomHex = defaults.widgetCustomHex,
                            widgetOpacity = defaults.widgetOpacity
                        )
                    }
                }
            )
        }
    }
}

@Composable
internal fun HealthDataSubmenuContent(
    customization: AppCustomization,
    appUpdateInfo: AppUpdateInfo?,
    onOpenHealthConnect: () -> Unit,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onDownloadUpdate: () -> Unit,
    onReplayTutorial: () -> Unit,
    onExportData: () -> Unit,
    onImportData: () -> Unit,
    onSignOut: () -> Unit,
    onRequestClearAll: () -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val haptics = LocalVeeryaHaptics.current
    var showLinkGuestSheet by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var guestLinkedLocally by remember { mutableStateOf(false) }
    var showTelemetrySheet by remember { mutableStateOf(false) }
    val telemetryTrigger = rememberSevenTapTelemetryTrigger { showTelemetrySheet = true }
    val isAnonymousGuest = remember(guestLinkedLocally) {
        val user = FirebaseAuth.getInstance().currentUser
        user == null || user.isAnonymous
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 1. Health Connect Sync
        SectionHeading(title = "Health Connect")
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            CompactSettingsMenuRow(
                title = "Open Health Connect Sync",
                leadingIcon = Icons.Filled.MonitorHeart,
                leadingTint = vc.rose,
                trailingValue = "Wellness",
                onClick = {
                    haptics.tap()
                    onOpenHealthConnect()
                },
                modifier = Modifier.testTag("settings_health_connect_sync_row")
            )
            IosHairlineDivider(insetStart = 58.dp)
            IosListRow(
                title = "Auto-Sync Watch Vitals",
                subtitle = "Pull sleep, HRV & resting HR on launch",
                leadingIcon = Icons.Filled.MonitorHeart,
                leadingTint = vc.green,
                trailingContent = {
                    Switch(
                        checked = customization.autoSyncWatchVitals,
                        onCheckedChange = { enabled ->
                            haptics.select()
                            onUpdateCustomization { it.copy(autoSyncWatchVitals = enabled) }
                        },
                        modifier = Modifier.testTag("settings_auto_sync_watch_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = vc.surfaceField,
                            uncheckedBorderColor = Color.Transparent
                        )
                    )
                }
            )
        }

        // 2. JSON Backup
        SectionHeading(title = "JSON Backup")
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            CompactSettingsMenuRow(
                title = "Export JSON Backup",
                leadingIcon = Icons.Filled.Download,
                leadingTint = vc.blue,
                onClick = {
                    haptics.tap()
                    onExportData()
                },
                modifier = Modifier.testTag("settings_export_button")
            )
            IosHairlineDivider(insetStart = 58.dp)
            CompactSettingsMenuRow(
                title = "Import JSON Backup",
                leadingIcon = Icons.Filled.Upload,
                leadingTint = vc.green,
                onClick = {
                    haptics.tap()
                    onImportData()
                },
                modifier = Modifier.testTag("settings_import_button")
            )
        }

        // 3. App Updates, Guide & Account
        SectionHeading(title = "Updates & Account")
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            if (isAnonymousGuest) {
                CompactSettingsMenuRow(
                    title = "Link Account to Sync & Backup",
                    leadingIcon = Icons.Filled.Link,
                    leadingTint = vc.accent,
                    trailingValue = "Guest",
                    onClick = {
                        haptics.select()
                        showLinkGuestSheet = true
                    },
                    modifier = Modifier.testTag("settings_link_guest_account_row")
                )
                IosHairlineDivider(insetStart = 58.dp)
            }
            if (appUpdateInfo?.isUpdateAvailable == true) {
                CompactSettingsMenuRow(
                    title = "Download Update",
                    leadingIcon = Icons.Filled.SystemUpdate,
                    leadingTint = vc.accent,
                    trailingValue = "v${appUpdateInfo.latestVersionCode}",
                    onClick = {
                        haptics.tap()
                        onDownloadUpdate()
                    },
                    modifier = Modifier.testTag("settings_download_update_row")
                )
            } else {
                val versionTrailing = if (telemetryTrigger.tapsRemainingHint != null) {
                    "v${BuildConfig.VERSION_NAME} · ${telemetryTrigger.tapsRemainingHint}"
                } else {
                    "v${BuildConfig.VERSION_NAME} · Up to date"
                }
                CompactSettingsMenuRow(
                    title = "App Version",
                    leadingIcon = Icons.Filled.SystemUpdate,
                    leadingTint = if (telemetryTrigger.tapsRemainingHint != null) vc.accent else vc.muted,
                    trailingValue = versionTrailing,
                    showChevron = false,
                    onClick = telemetryTrigger.onTap,
                    modifier = Modifier.testTag("settings_app_version_row")
                )
            }
            IosHairlineDivider(insetStart = 58.dp)
            CompactSettingsMenuRow(
                title = "Interactive Guide",
                leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                leadingTint = vc.accent,
                onClick = {
                    haptics.tap()
                    onReplayTutorial()
                },
                modifier = Modifier.testTag("settings_replay_tutorial_button")
            )
            IosHairlineDivider(insetStart = 58.dp)
            CompactSettingsMenuRow(
                title = "Sign Out",
                leadingIcon = Icons.AutoMirrored.Filled.Logout,
                leadingTint = vc.red,
                titleColor = vc.red,
                showChevron = false,
                onClick = {
                    haptics.warning()
                    showSignOutConfirmDialog = true
                },
                modifier = Modifier.testTag("settings_sign_out_button")
            )
            IosHairlineDivider(insetStart = 58.dp)
            CompactSettingsMenuRow(
                title = "Clear All Data",
                leadingIcon = Icons.Filled.DeleteForever,
                leadingTint = vc.red,
                titleColor = vc.red,
                onClick = {
                    haptics.warning()
                    onRequestClearAll()
                },
                modifier = Modifier.testTag("settings_delete_all_button")
            )
        }

        // 4. Legal & Support
        SectionHeading(title = "Legal & Support")
        LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
            IosListRow(
                title = "Feedback & Improvements",
                subtitle = "Submit feature requests, UI suggestions, or bug reports",
                leadingIcon = Icons.Filled.Feedback,
                leadingTint = vc.accent,
                showChevron = true,
                onClick = {
                    haptics.tap()
                    runCatching {
                        uriHandler.openUri("https://forms.gle/eA3EPi9m7nYz1gbm8")
                    }.onFailure {
                        onShowMessage("Unable to open Feedback form. Please check your browser.")
                    }
                },
                modifier = Modifier.testTag("settings_feedback_improvements_row")
            )
            IosHairlineDivider(insetStart = 66.dp)
            CompactSettingsMenuRow(
                title = "Privacy Policy",
                leadingIcon = Icons.Filled.Lock,
                leadingTint = vc.blue,
                onClick = {
                    haptics.tap()
                    runCatching {
                        uriHandler.openUri("https://vinaykumar-04.github.io/VeeryaAPP/privacy")
                    }.onFailure { onShowMessage("Unable to open Privacy Policy link.") }
                },
                modifier = Modifier.testTag("settings_privacy_policy_row")
            )
            IosHairlineDivider(insetStart = 58.dp)
            CompactSettingsMenuRow(
                title = "Terms of Service",
                leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                leadingTint = vc.cyan,
                onClick = {
                    haptics.tap()
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://vinaykumar-04.github.io/VeeryaAPP/terms"))
                        )
                    }.onFailure { onShowMessage("Unable to open Terms of Service link.") }
                },
                modifier = Modifier.testTag("settings_terms_of_service_row")
            )
            IosHairlineDivider(insetStart = 58.dp)
            CompactSettingsMenuRow(
                title = "Contact Support",
                leadingIcon = Icons.AutoMirrored.Filled.OpenInNew,
                leadingTint = vc.accent,
                trailingValue = "Email",
                onClick = {
                    haptics.tap()
                    runCatching {
                        val intent = Intent(
                            Intent.ACTION_SENDTO,
                            Uri.parse("mailto:vinayvadla2580@gmail.com?subject=${Uri.encode("Veerya Charya Support (v${BuildConfig.VERSION_NAME})")}")
                        )
                        context.startActivity(intent)
                    }.onFailure { onShowMessage("Email vinayvadla2580@gmail.com for support.") }
                },
                modifier = Modifier.testTag("settings_contact_support_row")
            )
        }
    }

    if (showLinkGuestSheet) {
        GuestAccountLinkSheet(
            onLinkedSuccess = { message ->
                showLinkGuestSheet = false
                guestLinkedLocally = !guestLinkedLocally
                onShowMessage(message)
            },
            onDismiss = { showLinkGuestSheet = false }
        )
    }

    if (showTelemetrySheet) {
        AppTelemetryBuildInfoSheet(
            customization = customization,
            onDismiss = { showTelemetrySheet = false }
        )
    }

    if (showSignOutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmDialog = false },
            containerColor = vc.surfaceElevated,
            titleContentColor = vc.foreground,
            textContentColor = vc.muted,
            title = {
                Text(
                    text = "Sign Out?",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Your cloud-synced workouts, routines, and logs remain safe on your account. You can sign back in anytime.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignOutConfirmDialog = false
                        haptics.warning()
                        onSignOut()
                    },
                    modifier = Modifier.testTag("settings_confirm_sign_out_button")
                ) {
                    Text(
                        text = "Sign Out",
                        color = vc.dangerText,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics.tap()
                        showSignOutConfirmDialog = false
                    },
                    modifier = Modifier.testTag("settings_cancel_sign_out_button")
                ) {
                    Text(
                        text = "Cancel",
                        color = vc.foreground
                    )
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuotesPersonaStudioCard(
    displayName: String,
    customization: AppCustomization,
    todayWellness: WellnessLog?,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val clock = rememberLiveClockSnapshot()
    var sampleOffset by remember(
        customization.quoteTone,
        customization.humorLevel,
        customization.quoteRoastEnabled
    ) { mutableIntStateOf(0) }

    val personaOptions = remember {
        listOf(
            AppCustomization.QUOTE_TONE_GURU to "Guru Wisdom",
            AppCustomization.QUOTE_TONE_PROFESSIONAL to "Professional",
            AppCustomization.QUOTE_TONE_POLITE to "Polite",
            AppCustomization.QUOTE_TONE_FRIENDLY to "Friendly",
            AppCustomization.QUOTE_TONE_WITTY to "Witty",
            AppCustomization.QUOTE_TONE_PERSONAL to "Personal",
            AppCustomization.QUOTE_TONE_ROAST to "Roast Mode"
        )
    }

    val humorOptions = remember {
        listOf(
            AppCustomization.HUMOR_LEVEL_BASIC to "Basic",
            AppCustomization.HUMOR_LEVEL_BALANCED to "Balanced",
            AppCustomization.HUMOR_LEVEL_ADVANCED to "Advanced"
        )
    }

    val scheduleContext = remember(customization, todayWellness, displayName) {
        UserScheduleContext.from(customization, todayWellness, displayName)
    }
    val previewQuote = remember(clock, scheduleContext, sampleOffset) {
        ScheduleWittyQuotes.quoteFor(
            context = QuoteScreenContext.HOME,
            hourOfDay = clock.hourOfDay,
            minuteOfDay = clock.minuteOfDay,
            dateKey = clock.dateKey,
            schedule = scheduleContext,
            cycleOffset = sampleOffset
        )
    }
    val isRoastPersona = customization.quoteTone == AppCustomization.QUOTE_TONE_ROAST

    LumaBentoCard(
        contentPadding = PaddingValues(0.dp),
        modifier = Modifier.testTag("settings_quotes_studio_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Master Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = vc.accent,
                    modifier = Modifier.size(19.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Quotes & Persona Studio",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = "Customize daily schedule commentary, tone & humor",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
                Switch(
                    checked = customization.quotesEnabled,
                    onCheckedChange = { enabled ->
                        haptics.select()
                        onUpdateCustomization { it.copy(quotesEnabled = enabled) }
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = vc.accent,
                        uncheckedThumbColor = vc.muted,
                        uncheckedTrackColor = vc.surfaceField
                    ),
                    modifier = Modifier.testTag("settings_quotes_enabled_switch")
                )
            }

            if (customization.quotesEnabled) {
                // 1. Voice Persona Selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "VOICE PERSONA",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.muted
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        personaOptions.forEach { (toneKey, label) ->
                            val selected = customization.quoteTone == toneKey
                            val chipAccent = if (toneKey == AppCustomization.QUOTE_TONE_ROAST) vc.amber else vc.accent
                            Surface(
                                onClick = {
                                    haptics.select()
                                    onUpdateCustomization { it.copy(quoteTone = toneKey) }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) chipAccent else vc.surfaceField,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) chipAccent else vc.border
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("settings_quote_tone_$toneKey")
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else vc.foreground,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = ScheduleWittyQuotes.personaDescription(customization.quoteTone),
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }

                // 2. Humor / Intensity Tier (Basic -> Balanced -> Advanced)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val levelHeading = when (customization.quoteTone) {
                        AppCustomization.QUOTE_TONE_GURU -> "DISCIPLINE LEVEL (WISDOM → ORDERS)"
                        AppCustomization.QUOTE_TONE_PROFESSIONAL -> "INTENSITY (CALM → EXECUTIVE)"
                        AppCustomization.QUOTE_TONE_ROAST -> "ROAST LEVEL (MILD → PEAK)"
                        else -> "HUMOR LEVEL (BASIC → ADVANCED)"
                    }
                    Text(
                        text = levelHeading,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.muted
                    )
                    IosSegmentedControl(
                        options = humorOptions.map { it.second },
                        selectedOption = ScheduleWittyQuotes.humorLevelLabel(customization.humorLevel),
                        onSelect = { label ->
                            val chosenKey = humorOptions.firstOrNull { it.second == label }?.first
                                ?: AppCustomization.HUMOR_LEVEL_BALANCED
                            haptics.select()
                            onUpdateCustomization { it.copy(humorLevel = chosenKey) }
                        },
                        testTagPrefix = "settings_quote_humor_level"
                    )
                }

                // 3. Occasional Roasts Mix-In Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(vc.surfaceField)
                        .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Occasional Roasts",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = vc.foreground
                        )
                        Text(
                            text = if (isRoastPersona) {
                                "Always active while Roast Mode persona is selected."
                            } else {
                                "Mix in playful accountability roasts at your chosen level."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                    Switch(
                        checked = isRoastPersona || customization.quoteRoastEnabled,
                        enabled = !isRoastPersona,
                        onCheckedChange = { enabled ->
                            haptics.select()
                            onUpdateCustomization { it.copy(quoteRoastEnabled = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = vc.amber,
                            uncheckedThumbColor = vc.muted,
                            uncheckedTrackColor = vc.surfaceElevated
                        ),
                        modifier = Modifier.testTag("settings_quote_roast_switch")
                    )
                }

                // 4. Live Quote Preview Strip
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(vc.surfaceElevated)
                        .border(
                            BorderStroke(
                                1.dp,
                                if (previewQuote.isRoast) vc.amber.copy(alpha = 0.45f) else vc.accent.copy(alpha = 0.35f)
                            ),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 11.dp)
                        .testTag("settings_quote_live_preview"),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE PREVIEW · ${previewQuote.scheduleBadge}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (previewQuote.isRoast) vc.amber else vc.accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            onClick = {
                                haptics.tap()
                                sampleOffset += 1
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = vc.surfaceField,
                            border = BorderStroke(1.dp, vc.border),
                            modifier = Modifier.testTag("settings_quote_next_sample")
                        ) {
                            Text(
                                text = "Next Sample",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = vc.foreground,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Text(
                        text = "\"${previewQuote.text}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = vc.foreground
                    )
                }
            }
        }
    }
}




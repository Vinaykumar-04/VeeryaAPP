package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Feedback
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MonitorWeight
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.AppCustomization
import com.example.data.ModuleName
import com.example.data.PrTrophyItem
import com.example.data.QuoteScreenContext
import com.example.data.TrainingDiscipline
import com.example.data.TrainingIntelligence
import com.example.firebase.UserProfile
import com.example.ui.components.AppTelemetryBuildInfoSheet
import com.example.ui.components.BodyMetricsQuestionsSheet
import com.example.ui.components.BrandLogoCustomizerSheet
import com.example.ui.components.IosBottomSheet
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosListRow
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.MinimalEmptyStateCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.ProLockedFeatureCard
import com.example.ui.components.ProTrialPillBadge
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.ScheduleQuoteWhisper
import com.example.ui.components.SectionHeading
import com.example.ui.components.VeeryaCenteredBrandLogo
import com.example.ui.components.formatCompactBodyChip
import com.example.ui.components.rememberSevenTapTelemetryTrigger
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.VeeryaTheme
import com.example.viewmodel.VeeryaUiState
import java.text.NumberFormat
import java.util.Locale

@Composable
fun ProfileHubScreen(
    uiState: VeeryaUiState,
    onNavigate: (ModuleName) -> Unit,
    onBack: () -> Unit,
    onToggleTheme: () -> Unit,
    onReplayTutorial: () -> Unit,
    onReplayBrandReveal: () -> Unit,
    onSignOut: () -> Unit,
    onOpenPaywall: (String?) -> Unit = {},
    onUpdateBodyWeightKg: (Double) -> Unit = {},
    onUpdateBodyMetrics: (gender: String, ageYears: Int, heightCm: Double, weightKg: Double) -> Unit = { _, _, _, w -> onUpdateBodyWeightKg(w) },
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit = {},
    onDiscoverVersionEasterEgg: () -> Unit = {}
) {
    val vc = VeeryaTheme.colors
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val haptics = LocalVeeryaHaptics.current
    var showBodyWeightSheet by remember { mutableStateOf(false) }
    var showPrWallSheet by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var showLogoCustomizerSheet by remember { mutableStateOf(false) }
    var showTelemetrySheet by remember { mutableStateOf(false) }
    val telemetryTrigger = rememberSevenTapTelemetryTrigger {
        showTelemetrySheet = true
        onDiscoverVersionEasterEgg()
    }
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val profile: UserProfile? = uiState.userProfile
    val displayName = profile?.displayName?.ifBlank { "Veerya Member" } ?: "Veerya Member"
    val subtitle = profile?.email?.ifBlank { null }
        ?: uiState.userPhoneNumber?.ifBlank { null }
        ?: profile?.primaryGoal
        ?: stringResource(R.string.profile_subtitle)

    val allTrophies = remember(uiState.workouts, uiState.customization.weightUnit) {
        TrainingIntelligence.buildTrophyWall(uiState.workouts, uiState.customization.weightUnit)
    }
    var selectedTrophyFilter by remember { mutableStateOf("All") }
    val filteredTrophies = remember(allTrophies, selectedTrophyFilter) {
        if (selectedTrophyFilter == "All") {
            allTrophies
        } else {
            allTrophies.filter { it.discipline.equals(selectedTrophyFilter, ignoreCase = true) }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IosLargeTitleHeader(
            title = "Profile",
            backLabel = "Home",
            onBack = {
                haptics.tap()
                onBack()
            },
            trailing = {
                when {
                    uiState.isTrialActive -> {
                        val days = uiState.trialDaysRemaining
                        ProBadgeChip(
                            text = "PRO TRIAL · ${days}D LEFT",
                            modifier = Modifier.testTag("profile_header_trial_active_pill")
                        )
                    }
                    !uiState.isProEffective && !uiState.trialUsed -> {
                        ProTrialPillBadge(
                            onClick = { onOpenPaywall("7-Day Trial • ₹10") },
                            modifier = Modifier.testTag("profile_header_pro_trial_pill")
                        )
                    }
                    !uiState.isProEffective && uiState.trialUsed -> {
                        ProTrialPillBadge(
                            label = "Unlock Pro",
                            onClick = { onOpenPaywall(null) },
                            modifier = Modifier.testTag("profile_header_unlock_pro_pill")
                        )
                    }
                    !vc.zenMode -> {
                        PillBadge(
                            text = uiState.trainingProfile.discipline,
                            accentColor = vc.accent
                        )
                    }
                }
            }
        )

        // IDENTITY CARD
        LumaBentoCard(
            accentHighlight = true,
            onClick = {
                haptics.tap()
                onNavigate(ModuleName.Settings)
            },
            contentPadding = PaddingValues(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                var telemetryTapCount by remember { mutableIntStateOf(0) }
                var lastTelemetryTapMs by remember { mutableLongStateOf(0L) }
                var showTelemetrySheet by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    ) {
                        val now = System.currentTimeMillis()
                        if (now - lastTelemetryTapMs > 1800L) {
                            telemetryTapCount = 1
                        } else {
                            telemetryTapCount += 1
                        }
                        lastTelemetryTapMs = now
                        if (telemetryTapCount >= 7) {
                            telemetryTapCount = 0
                            haptics.success()
                            showTelemetrySheet = true
                        }
                    }
                    .testTag("profile_telemetry_tap_target")
                ) {
                    ProfileAvatar(
                        photoPath = uiState.customization.profilePhotoPath,
                        displayName = displayName,
                        size = 56.dp,
                        isPro = uiState.isProEffective,
                        showProCrest = uiState.isProEffective,
                        contentDescription = if (uiState.isProEffective) "Your Pro Pass profile picture" else "Your profile picture"
                    )
                }

                if (showTelemetrySheet) {
                    com.example.ui.components.AppTelemetrySheet(
                        weightUnit = uiState.customization.weightUnit,
                        themeMode = uiState.theme,
                        quoteTone = uiState.customization.quoteTone,
                        onDismiss = { showTelemetrySheet = false }
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = vc.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (telemetryTapCount in 4..6) "${7 - telemetryTapCount} more taps for telemetry" else subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!vc.zenMode) {
                    PillBadge(
                        text = profile?.primaryGoal ?: "Discipline",
                        accentColor = vc.accent
                    )
                }
            }
        }

        ScheduleQuoteWhisper(
            context = QuoteScreenContext.PROFILE,
            customization = uiState.customization,
            todayWellness = uiState.wellnessLogs.firstOrNull(),
            isPro = uiState.isProEffective
        )

        // VEERYA PRO MEMBERSHIP BANNER
        LumaBentoCard(
            accentHighlight = true,
            onClick = {
                haptics.select()
                if (uiState.isProEffective) {
                    onNavigate(ModuleName.Settings)
                } else {
                    onOpenPaywall(null)
                }
            },
            contentPadding = PaddingValues(16.dp),
            modifier = Modifier.testTag("profile_veerya_pro_card")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                IosIconTile(
                    icon = Icons.Filled.WorkspacePremium,
                    backgroundColor = CrimsonAccent,
                    size = 42.dp,
                    iconSize = 21.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            uiState.isTrialActive -> "Pro Trial"
                            uiState.isProEffective -> "Veerya Pro"
                            else -> "Veerya Pro"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = when {
                            uiState.isTrialActive -> "${uiState.trialDaysRemaining}d left"
                            uiState.isProEffective -> uiState.proState.displayTierLabel()
                            uiState.trialUsed -> "₹499/yr"
                            else -> "7-day trial · ₹10"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
                ProBadgeChip(
                    text = when {
                        uiState.isTrialActive -> "${uiState.trialDaysRemaining}D"
                        uiState.isProEffective -> "ACTIVE"
                        else -> "PRO"
                    }
                )
            }
        }

        // WORKSPACE PREFERENCES (including minimized PR Wall & Body Profile menu buttons)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionHeading(title = "Menu")
            LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                val bodySummary = remember(
                    uiState.customization.gender,
                    uiState.customization.ageYears,
                    uiState.customization.heightCm,
                    uiState.customization.bodyWeightKg,
                    uiState.customization.weightUnit
                ) {
                    formatCompactBodyChip(
                        uiState.customization.gender,
                        uiState.customization.ageYears,
                        uiState.customization.heightCm,
                        uiState.customization.bodyWeightKg,
                        uiState.customization.weightUnit
                    )
                }
                IosListRow(
                    title = "PR Wall",
                    leadingIcon = Icons.Filled.EmojiEvents,
                    leadingTint = vc.amber,
                    trailingText = if (uiState.isProEffective) "${allTrophies.size}" else "PRO",
                    showChevron = true,
                    modifier = Modifier.testTag("profile_pr_wall_menu_button"),
                    onClick = {
                        haptics.tap()
                        showPrWallSheet = true
                    }
                )
                IosHairlineDivider(insetStart = 68.dp)
                IosListRow(
                    title = "Body Profile",
                    leadingIcon = Icons.Filled.MonitorWeight,
                    leadingTint = vc.accent,
                    trailingText = bodySummary,
                    showChevron = true,
                    modifier = Modifier.testTag("profile_body_weight_row"),
                    onClick = {
                        haptics.tap()
                        showBodyWeightSheet = true
                    }
                )
                IosHairlineDivider(insetStart = 68.dp)
                IosListRow(
                    title = "Settings",
                    leadingIcon = Icons.Filled.Settings,
                    leadingTint = vc.muted,
                    showChevron = true,
                    modifier = Modifier.testTag("more_nav_settings"),
                    onClick = {
                        haptics.tap()
                        onNavigate(ModuleName.Settings)
                    }
                )
                IosHairlineDivider(insetStart = 68.dp)
                IosListRow(
                    title = "Dark Mode",
                    leadingIcon = if (uiState.theme == "dark") Icons.Filled.DarkMode else Icons.Filled.LightMode,
                    leadingTint = vc.amber,
                    trailingContent = {
                        Switch(
                            checked = uiState.theme == "dark",
                            onCheckedChange = {
                                haptics.select()
                                onToggleTheme()
                            },
                            modifier = Modifier.testTag("more_dark_mode_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = vc.onMedia,
                                checkedTrackColor = vc.accent,
                                uncheckedThumbColor = vc.onMedia,
                                uncheckedTrackColor = vc.surfaceField,
                                uncheckedBorderColor = Color.Transparent
                            )
                        )
                    }
                )
                IosHairlineDivider(insetStart = 68.dp)
                IosListRow(
                    title = "Guide",
                    leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
                    leadingTint = vc.accent,
                    showChevron = true,
                    modifier = Modifier.testTag("more_replay_tutorial"),
                    onClick = {
                        haptics.tap()
                        onReplayTutorial()
                    }
                )
                IosHairlineDivider(insetStart = 68.dp)
                IosListRow(
                    title = "Feedback & Improvements",
                    subtitle = "Submit feature requests or bug reports",
                    leadingIcon = Icons.Filled.Feedback,
                    leadingTint = vc.accent,
                    showChevron = true,
                    modifier = Modifier.testTag("profile_feedback_improvements_row"),
                    onClick = {
                        haptics.tap()
                        runCatching {
                            uriHandler.openUri("https://forms.gle/eA3EPi9m7nYz1gbm8")
                        }.onFailure {
                            Toast.makeText(
                                context,
                                "Unable to open Feedback form. Please check your browser.",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
                IosHairlineDivider(insetStart = 68.dp)
                IosListRow(
                    title = "Sign Out",
                    leadingIcon = Icons.AutoMirrored.Filled.Logout,
                    leadingTint = vc.red,
                    titleColor = vc.red,
                    modifier = Modifier.testTag("more_sign_out_button"),
                    onClick = {
                        haptics.warning()
                        showSignOutConfirmDialog = true
                    }
                )
            }
        }

        // VEERYA CHARYA CENTERED BRAND SHOWCASE (Auto-matched to Tapasya Gold / Custom HSV theme)
        val profileLogoPalette = com.example.ui.components.resolveBrandLogoPalette(
            customization = uiState.customization,
            themeAccent = vc.accent,
            tapasyaUnlocked = uiState.tapasyaUnlocked,
            isDarkSurface = true
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(vc.mediaScrim)
                .border(
                    BorderStroke(1.dp, profileLogoPalette.rimColor.copy(alpha = 0.32f)),
                    RoundedCornerShape(22.dp)
                )
                .clickable {
                    haptics.select()
                    onReplayBrandReveal()
                }
                .testTag("explore_brand_main_banner")
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            VeeryaCenteredBrandLogo(
                customization = uiState.customization,
                tapasyaUnlocked = uiState.tapasyaUnlocked,
                size = 104.dp,
                forceDarkSurface = true,
                contentDescription = "Veerya Charya brand emblem — tap to replay reveal"
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = profileLogoPalette.primaryGlowColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, profileLogoPalette.rimColor.copy(alpha = 0.36f)),
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(profileLogoPalette.primaryGlowColor)
                    )
                    Text(
                        text = profileLogoPalette.activeSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.onMedia.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Surface(
                onClick = {
                    haptics.tap()
                    showLogoCustomizerSheet = true
                },
                shape = RoundedCornerShape(999.dp),
                color = vc.onMedia.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.16f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .minimumInteractiveComponentSize()
                    .testTag("profile_customize_logo_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Palette,
                        contentDescription = "Customize brand logo",
                        tint = vc.onMedia.copy(alpha = 0.88f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Customize",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.onMedia.copy(alpha = 0.90f)
                    )
                }
            }
        }

        // Whisper-quiet version monogram label (7 quick taps opens App Telemetry sheet)
        val versionMonogramText = if (telemetryTrigger.tapsRemainingHint != null) {
            "VC · v${BuildConfig.VERSION_NAME} · ${telemetryTrigger.tapsRemainingHint}"
        } else {
            "VC · v${BuildConfig.VERSION_NAME}"
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = telemetryTrigger.onTap)
                .padding(vertical = 8.dp)
                .testTag("profile_version_monogram_label"),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = versionMonogramText,
                style = MaterialTheme.typography.labelSmall,
                color = if (telemetryTrigger.tapsRemainingHint != null) {
                    vc.accent
                } else {
                    vc.muted.copy(alpha = 0.62f)
                }
            )
        }
    }

    if (showTelemetrySheet) {
        AppTelemetryBuildInfoSheet(
            customization = uiState.customization,
            onDismiss = { showTelemetrySheet = false }
        )
    }

    if (showLogoCustomizerSheet) {
        BrandLogoCustomizerSheet(
            customization = uiState.customization,
            tapasyaUnlocked = uiState.tapasyaUnlocked,
            onUpdateCustomization = onUpdateCustomization,
            onDismiss = { showLogoCustomizerSheet = false }
        )
    }

    if (showBodyWeightSheet) {
        BodyMetricsQuestionsSheet(
            currentGender = uiState.customization.gender,
            currentAgeYears = uiState.customization.ageYears,
            currentHeightCm = uiState.customization.heightCm,
            currentWeightKg = uiState.customization.bodyWeightKg,
            weightUnit = uiState.customization.weightUnit,
            onDismiss = { showBodyWeightSheet = false },
            onSaveBodyMetrics = onUpdateBodyMetrics
        )
    }

    if (showPrWallSheet) {
        IosBottomSheet(
            onDismissRequest = { showPrWallSheet = false },
            title = "PR Wall"
        ) {
            if (!uiState.isProEffective) {
                ProLockedFeatureCard(
                    title = "Personal Records",
                    subtitle = "Track Strength, Hypertrophy & Calisthenics PRs.",
                    icon = Icons.Filled.EmojiEvents,
                    ctaLabel = "Unlock Pro",
                    onUnlockClick = {
                        showPrWallSheet = false
                        onOpenPaywall("Personal Records Wall")
                    },
                    modifier = Modifier.testTag("profile_pr_wall_locked_card")
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filterOptions = listOf(
                        "All" to "All",
                        TrainingDiscipline.STRENGTH to "Strength",
                        TrainingDiscipline.HYPERTROPHY to "Hypertrophy",
                        TrainingDiscipline.CALISTHENICS to "Cali"
                    )
                    filterOptions.forEach { (key, label) ->
                        val active = selectedTrophyFilter == key
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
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
                                .testTag("pr_wall_filter_${label.lowercase()}")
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
                            onNavigate(ModuleName.Train)
                        },
                        actionTestTag = "pr_wall_open_train_button"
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
                    text = "Cloud progress stays saved.",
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
                    modifier = Modifier.testTag("profile_confirm_sign_out_button")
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
                    modifier = Modifier.testTag("profile_cancel_sign_out_button")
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

@Composable
internal fun PrTrophyCard(
    trophy: PrTrophyItem,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val modeTint = when (trophy.discipline) {
        TrainingDiscipline.CALISTHENICS -> vc.cyan
        TrainingDiscipline.STRENGTH -> vc.accent
        else -> vc.amber
    }

    LumaBentoCard(
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.EmojiEvents,
                contentDescription = "Personal Record Trophy",
                tint = vc.amber,
                modifier = Modifier.size(18.dp)
            )
            PillBadge(
                text = when (trophy.discipline) {
                    TrainingDiscipline.STRENGTH -> "Strength"
                    TrainingDiscipline.CALISTHENICS -> "Cali"
                    else -> "Hypertrophy"
                },
                accentColor = modeTint
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = trophy.exerciseName,
            style = MaterialTheme.typography.titleSmall,
            color = vc.foreground,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = trophy.primaryMetric,
            style = MaterialTheme.typography.titleLarge,
            color = vc.foreground,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = trophy.secondaryMetric,
            style = MaterialTheme.typography.bodySmall,
            color = vc.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = trophy.achievedDate,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted
        )
    }
}

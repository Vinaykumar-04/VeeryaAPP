package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.example.data.AppConstants
import com.example.data.AppCustomization
import com.example.data.TrainingIntelligence
import com.example.data.WellnessLog
import com.example.data.WorkoutLog
import com.example.health.HealthConnectAvailability
import com.example.health.HealthConnectSleepManager
import com.example.health.HealthConnectSleepResult
import com.example.health.HealthConnectVitalsManager
import com.example.health.HealthConnectVitalsResult
import com.example.health.SyncedWatchVitals
import com.example.ui.components.AnimatedWaterPourButton
import com.example.ui.components.BreathingRecoveryCard
import com.example.ui.components.BreathingRecoveryDialog
import com.example.ui.components.DailyReadinessCard
import com.example.ui.components.HydrationWaveTank
import com.example.ui.components.IosHairlineDivider
import com.example.ui.components.IosIconTile
import com.example.ui.components.IosLargeTitleHeader
import com.example.ui.components.IosSegmentedControl
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaBentoCard
import com.example.ui.components.ManualBedtimePickerDialog
import com.example.ui.components.ManualVitalsSheetDialog
import com.example.ui.components.MinimalEmptyStateCard
import com.example.ui.components.MorningRecoveryCheckInCard
import com.example.ui.components.PillBadge
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.IosSecondaryButton
import com.example.ui.components.ProBadgeChip
import com.example.ui.components.EditorialSectionHeader
import com.example.ui.components.SectionHeading
import com.example.ui.components.StyledTextField
import com.example.ui.components.VagalPulseCheckCard
import com.example.ui.components.VitalsOverviewCard
import com.example.ui.components.VitalsSevenDaySparklineCard
import com.example.ui.components.rememberActiveDateKey
import com.example.ui.components.rememberDebouncedAction
import com.example.ui.components.sanitizeBoundedDigits
import com.example.ui.components.sanitizeSingleDecimalInput
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WellnessScreen(
    logs: List<WellnessLog>,
    workouts: List<WorkoutLog>,
    onSaveLog: (
        sleepHours: Double,
        waterLiters: Double,
        waterTargetLiters: Double,
        mood: String,
        notes: String,
        bedtimeMinutes: Int?,
        wakeTimeMinutes: Int?,
        sleepSource: String
    ) -> Unit,
    onLogWaterPour: (deltaLiters: Double, targetLiters: Double?) -> Unit,
    onUpdateWaterTarget: (targetLiters: Double) -> Unit,
    onApplySyncedSleep: (durationHours: Double, bedtimeMinutes: Int, wakeTimeMinutes: Int, sourceLabel: String) -> Unit,
    onApplySyncedWatchVitals: (SyncedWatchVitals) -> Unit = {},
    onSaveManualWatchVitals: (hr: Int?, rhr: Int?, spo2: Double?, hrv: Double?, resp: Double?) -> Unit = { _, _, _, _, _ -> },
    onSaveMorningCheckIn: (energy: Int?, soreness: Int?, stress: Int?) -> Unit = { _, _, _ -> },
    onLogVagalPulseCheck: (restingHrBpm: Int?, recoveryFeel: String) -> Unit = { _, _ -> },
    onShowStatus: (String) -> Unit,
    customization: AppCustomization = AppCustomization(),
    isPro: Boolean = false,
    onOpenPaywall: (String?) -> Unit = {},
    backLabel: String = "Back",
    onBack: (() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val today = rememberActiveDateKey()
    val existingToday = logs.firstOrNull { it.date == today }

    val readiness = remember(
        existingToday,
        workouts,
        customization.sleepTargetHours,
        customization.restingHrBaselineBpm
    ) {
        TrainingIntelligence.computeDailyReadiness(
            todayWellness = existingToday,
            workouts = workouts,
            sleepTargetHours = customization.sleepTargetHours,
            restingHrBaselineBpm = customization.restingHrBaselineBpm
        )
    }

    val sevenDayTrends = remember(
        logs,
        workouts,
        customization.sleepTargetHours,
        customization.restingHrBaselineBpm
    ) {
        TrainingIntelligence.buildSevenDayBiometricTrends(
            logs = logs,
            workouts = workouts,
            sleepTargetHours = customization.sleepTargetHours,
            restingHrBaselineBpm = customization.restingHrBaselineBpm
        )
    }

    // Hydration state
    val currentWaterLiters = existingToday?.effectiveWaterLiters ?: 0.0
    val currentWaterTarget = existingToday?.effectiveWaterTargetLiters
        ?: customization.dailyWaterTargetLiters.coerceIn(0.5, 10.0)
    var selectedPourMl by remember(customization.defaultWaterPourMl) {
        mutableIntStateOf(customization.defaultWaterPourMl)
    }
    var showCustomPourInput by remember { mutableStateOf(false) }
    var customPourMlText by remember { mutableStateOf("350") }
    var customPourError by remember { mutableStateOf<String?>(null) }
    var showCustomGoalInput by remember { mutableStateOf(false) }
    var customGoalText by remember(currentWaterTarget) {
        mutableStateOf(String.format(Locale.US, "%.1f", currentWaterTarget))
    }
    var customGoalError by remember { mutableStateOf<String?>(null) }
    var pourPulseKey by remember { mutableIntStateOf(0) }
    val pourUndoStack = remember(today) { mutableStateListOf<Double>() }

    // Sleep & Watch Vitals state
    var sleepHours by remember(existingToday?.sleepHours) { mutableDoubleStateOf(existingToday?.sleepHours ?: 7.5) }
    var bedtimeMinutes by remember(existingToday?.bedtimeMinutes) { mutableStateOf(existingToday?.bedtimeMinutes) }
    var wakeMinutes by remember(existingToday?.wakeTimeMinutes) { mutableStateOf(existingToday?.wakeTimeMinutes) }
    var sleepSource by remember(existingToday?.sleepSource) { mutableStateOf(existingToday?.sleepSource ?: "Manual") }
    var showBedtimeDialog by remember { mutableStateOf(false) }
    var showManualVitalsDialog by remember { mutableStateOf(false) }
    var showBreathingDialog by remember { mutableStateOf(false) }
    var isSyncingSleep by remember { mutableStateOf(false) }
    var isSyncingVitals by remember { mutableStateOf(false) }

    // Mood & notes
    var mood by remember(existingToday?.mood) { mutableStateOf(existingToday?.mood ?: "Good") }
    var notes by remember(existingToday?.notes) { mutableStateOf(existingToday?.notes ?: "") }
    var savedFeedback by remember { mutableStateOf(false) }

    LaunchedEffect(savedFeedback) {
        if (savedFeedback) {
            delay(2500)
            savedFeedback = false
        }
    }

    fun performSleepSync() {
        scope.launch {
            isSyncingSleep = true
            when (val res = HealthConnectSleepManager.readLatestNightSleep(context)) {
                is HealthConnectSleepResult.Success -> {
                    haptics.milestone()
                    sleepHours = res.session.durationHours
                    bedtimeMinutes = res.session.bedtimeMinutes
                    wakeMinutes = res.session.wakeTimeMinutes
                    sleepSource = res.session.sourceLabel
                    onApplySyncedSleep(
                        res.session.durationHours,
                        res.session.bedtimeMinutes,
                        res.session.wakeTimeMinutes,
                        res.session.sourceLabel
                    )
                }
                is HealthConnectSleepResult.NoRecentSleep -> {
                    haptics.tap()
                    onShowStatus("No sleep session found in Health Connect (last 36h). Log manually with Bedtime Picker.")
                }
                is HealthConnectSleepResult.Unavailable -> {
                    haptics.tap()
                    if (res.availability == HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE) {
                        runCatching {
                            context.startActivity(HealthConnectSleepManager.openInstallHealthConnectIntent())
                        }.onFailure {
                            onShowStatus("Install Health Connect from Play Store or use Bedtime Picker.")
                        }
                    } else {
                        onShowStatus("Health Connect unavailable on this device — use Bedtime Picker below.")
                    }
                }
                is HealthConnectSleepResult.PermissionRequired -> {
                    onShowStatus("Grant Health Connect sleep access to import watch & Google Fit sleep.")
                }
                is HealthConnectSleepResult.Error -> {
                    haptics.warning()
                    onShowStatus(res.message)
                }
            }
            isSyncingSleep = false
        }
    }

    val healthPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.containsAll(HealthConnectSleepManager.REQUIRED_PERMISSIONS)) {
            performSleepSync()
        } else {
            haptics.warning()
            onShowStatus("Sleep permission declined — you can log sleep manually anytime.")
        }
    }

    fun triggerHealthConnectSync() {
        haptics.tap()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            onShowStatus("Health Connect requires Android 8.0+. Use Bedtime Picker.")
            return
        }
        val availability = HealthConnectSleepManager.checkAvailability(context)
        when (availability) {
            HealthConnectAvailability.UNSUPPORTED -> {
                onShowStatus("Health Connect isn't available on this device — use Bedtime Picker.")
            }
            HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE -> {
                runCatching {
                    context.startActivity(HealthConnectSleepManager.openInstallHealthConnectIntent())
                }.onFailure {
                    onShowStatus("Install Health Connect from Play Store or log sleep manually.")
                }
            }
            HealthConnectAvailability.AVAILABLE -> {
                scope.launch {
                    val hasPerm = HealthConnectSleepManager.hasSleepPermission(context)
                    if (hasPerm) {
                        performSleepSync()
                    } else {
                        runCatching {
                            healthPermissionLauncher.launch(HealthConnectSleepManager.REQUIRED_PERMISSIONS)
                        }.onFailure {
                            onShowStatus("Unable to open Health Connect permissions — use Bedtime Picker.")
                        }
                    }
                }
            }
        }
    }

    fun performFullVitalsSync(silentIfEmpty: Boolean = false) {
        scope.launch {
            isSyncingVitals = true
            when (val res = HealthConnectVitalsManager.readLatestWatchVitals(context)) {
                is HealthConnectVitalsResult.Success -> {
                    haptics.milestone()
                    res.vitals.sleepHours?.let { sleepHours = it }
                    res.vitals.bedtimeMinutes?.let { bedtimeMinutes = it }
                    res.vitals.wakeTimeMinutes?.let { wakeMinutes = it }
                    if (res.vitals.sleepHours != null) sleepSource = res.vitals.sourceLabel
                    onApplySyncedWatchVitals(res.vitals)
                }
                is HealthConnectVitalsResult.NoRecentData -> {
                    if (!silentIfEmpty) {
                        haptics.tap()
                        onShowStatus("No watch data (36h) · Tap Edit")
                    }
                }
                is HealthConnectVitalsResult.Unavailable -> {
                    if (!silentIfEmpty) {
                        haptics.tap()
                        if (res.availability == HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE) {
                            runCatching {
                                context.startActivity(HealthConnectSleepManager.openInstallHealthConnectIntent())
                            }.onFailure {
                                onShowStatus("Install Health Connect")
                            }
                        } else {
                            onShowStatus("Health Connect unavailable")
                        }
                    }
                }
                is HealthConnectVitalsResult.PermissionRequired -> {
                    if (!silentIfEmpty) onShowStatus("Grant Watch Vitals access")
                }
                is HealthConnectVitalsResult.Error -> {
                    if (!silentIfEmpty) {
                        haptics.warning()
                        onShowStatus(res.message)
                    }
                }
            }
            isSyncingVitals = false
        }
    }

    val vitalsPermissionLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        if (granted.intersect(HealthConnectVitalsManager.ALL_PRO_VITALS_PERMISSIONS).isNotEmpty()) {
            performFullVitalsSync(silentIfEmpty = false)
        } else {
            haptics.warning()
            onShowStatus("Permission declined · Tap Edit")
        }
    }

    fun triggerFullWatchVitalsSync() {
        haptics.tap()
        if (!isPro) {
            onOpenPaywall("Smartwatch Vitals")
            return
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            onShowStatus("Requires Android 8.0+")
            return
        }
        when (HealthConnectSleepManager.checkAvailability(context)) {
            HealthConnectAvailability.UNSUPPORTED -> onShowStatus("Health Connect unavailable")
            HealthConnectAvailability.NEEDS_INSTALL_OR_UPDATE -> {
                runCatching {
                    context.startActivity(HealthConnectSleepManager.openInstallHealthConnectIntent())
                }.onFailure {
                    onShowStatus("Install Health Connect")
                }
            }
            HealthConnectAvailability.AVAILABLE -> {
                scope.launch {
                    val granted = HealthConnectVitalsManager.getGrantedVitalsPermissions(context)
                    if (granted.containsAll(HealthConnectVitalsManager.ALL_PRO_VITALS_PERMISSIONS)) {
                        performFullVitalsSync(silentIfEmpty = false)
                    } else {
                        runCatching {
                            vitalsPermissionLauncher.launch(HealthConnectVitalsManager.ALL_PRO_VITALS_PERMISSIONS)
                        }.onFailure {
                            if (granted.isNotEmpty()) {
                                performFullVitalsSync(silentIfEmpty = false)
                            } else {
                                onShowStatus("Open Health Connect settings")
                            }
                        }
                    }
                }
            }
        }
    }

    // Silent foreground auto-sync when Pro & permissions already granted
    LaunchedEffect(isPro, customization.autoSyncWatchVitals) {
        if (isPro && customization.autoSyncWatchVitals && HealthConnectVitalsManager.hasAnyVitalsPermission(context)) {
            performFullVitalsSync(silentIfEmpty = true)
        }
    }

    val parsedCustomPourMl = customPourMlText.toIntOrNull()
    val effectivePourMl = if (showCustomPourInput) {
        parsedCustomPourMl ?: 0
    } else {
        selectedPourMl
    }
    val pourLabel = when {
        showCustomPourInput && (parsedCustomPourMl == null || parsedCustomPourMl !in 50..2000) -> "Custom ml"
        effectivePourMl >= 1000 -> String.format(Locale.US, "%.2f L", effectivePourMl / 1000.0)
        else -> "$effectivePourMl ml"
    }

    val sleepDisplay = if (sleepHours % 1.0 == 0.0) sleepHours.toInt().toString() else String.format(Locale.US, "%.1f", sleepHours)
    val sleepWindowLabel = if (bedtimeMinutes != null && wakeMinutes != null) {
        "${TrainingIntelligence.formatMinutesOfDay(bedtimeMinutes!!, customization.use24HourClock)} → ${TrainingIntelligence.formatMinutesOfDay(wakeMinutes!!, customization.use24HourClock)}"
    } else {
        "Goal ${String.format(Locale.US, "%.1fh", customization.sleepTargetHours)}"
    }

    if (showManualVitalsDialog) {
        ManualVitalsSheetDialog(
            initialLog = existingToday,
            onSave = onSaveManualWatchVitals,
            onDismiss = { showManualVitalsDialog = false }
        )
    }

    if (showBreathingDialog) {
        BreathingRecoveryDialog(
            onDismiss = { showBreathingDialog = false }
        )
    }

    if (showBedtimeDialog) {
        ManualBedtimePickerDialog(
            initialBedtimeMinutes = bedtimeMinutes ?: (23 * 60),
            initialWakeMinutes = wakeMinutes ?: (6 * 60 + 45),
            onDismiss = { showBedtimeDialog = false },
            onConfirm = { bed, wake, hours ->
                bedtimeMinutes = bed
                wakeMinutes = wake
                sleepHours = hours
                sleepSource = "Manual"
                showBedtimeDialog = false
                onSaveLog(
                    hours,
                    currentWaterLiters,
                    currentWaterTarget,
                    mood,
                    notes,
                    bed,
                    wake,
                    "Manual"
                )
                onShowStatus("Saved ${hours}h sleep window.")
            }
        )
    }

    var selectedWellnessTab by remember { mutableStateOf("Vitals") }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        IosLargeTitleHeader(
            title = "Wellness",
            backLabel = backLabel,
            onBack = onBack?.let { back ->
                {
                    haptics.tap()
                    back()
                }
            },
            trailing = {
                PillBadge(text = mood, accentColor = vc.rose)
            }
        )

        com.example.ui.components.ScheduleQuoteWhisper(
            context = com.example.data.QuoteScreenContext.WELLNESS,
            customization = customization,
            todayWellness = existingToday,
            isPro = isPro
        )

        IosSegmentedControl(
            options = listOf("Vitals", "Care"),
            selectedOption = selectedWellnessTab,
            onSelect = { chosen ->
                haptics.select()
                selectedWellnessTab = chosen
            },
            testTagPrefix = "wellness_top_tab"
        )

        AnimatedContent(
            targetState = selectedWellnessTab,
            transitionSpec = {
                val forward = targetState == "Care"
                if (forward) {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } +
                        fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { -it / 5 } +
                            fadeOut(tween(150)))
                } else {
                    (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 4 } +
                        fadeIn(tween(200))) togetherWith
                        (slideOutHorizontally(tween(200, easing = FastOutSlowInEasing)) { it / 4 } +
                            fadeOut(tween(150)))
                }
            },
            label = "wellness_tab_slide"
        ) { activeTab ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
        if (activeTab == "Vitals") {
            EditorialSectionHeader(
                title = "Vitals",
                accentColor = vc.accent,
                trailing = "${readiness.score}%"
            )
            // 1. LIVE READINESS SCORE (Phone-only & Smartwatch ready)
            DailyReadinessCard(
                readiness = readiness,
                modifier = Modifier.testTag("wellness_readiness_card")
            )

            // 2. 60-SECOND GUIDED VAGAL / HRV RECOVERY & PULSE CHECK (+15 XP)
            VagalPulseCheckCard(
                todayLog = existingToday,
                todayKey = today,
                onCompleteCheckIn = onLogVagalPulseCheck
            )

            // 3. 3-TAP MORNING RECOVERY CHECK-IN (Energy · Muscle Soreness · Stress)
            MorningRecoveryCheckInCard(
                energy = existingToday?.morningEnergy,
                soreness = existingToday?.muscleSoreness,
                stress = existingToday?.stressLevel,
                onSelect = onSaveMorningCheckIn
            )

            // 4. BIOMETRIC VITALS OVERVIEW (Health Connect Watch Sync + Phone-Only Manual Fallback)
            VitalsOverviewCard(
                todayLog = existingToday,
                sleepHours = sleepHours,
                isPro = isPro,
                isSyncing = isSyncingVitals,
                onSyncWatch = { triggerFullWatchVitalsSync() },
                onOpenManualEdit = { showManualVitalsDialog = true },
                onOpenBedtimePicker = { showBedtimeDialog = true }
            )

            // 5. 7-DAY VITALS SPARKLINE TREND
            VitalsSevenDaySparklineCard(
                trends = sevenDayTrends
            )

            // 6. FULL-SCREEN HAPTIC BREATHING RECOVERY DIALOG
            BreathingRecoveryCard(
                onOpenBreathing = { showBreathingDialog = true }
            )
        } else {
        // DAILY CARE TAB: Hydration, Sleep Recovery, Mood & Reflection, Recent Check-Ins
        // 1. ANIMATED HYDRATION CARD
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialSectionHeader(
                title = "Hydration",
                accentColor = vc.cyan,
                trailing = "${TrainingIntelligence.formatHydration(currentWaterLiters, customization.hydrationUnit)} / ${TrainingIntelligence.formatHydration(currentWaterTarget, customization.hydrationUnit)}"
            )
            LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
                HydrationWaveTank(
                    currentLiters = currentWaterLiters,
                    targetLiters = currentWaterTarget,
                    pourPulseKey = pourPulseKey
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Goal preset pills: 3.0L Standard, 4.0L Athlete, Custom
                Text(
                    text = "DAILY TARGET (LITRES)",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val goalPresets = listOf(3.0 to "3.0 L", 4.0 to "4.0 L")
                    goalPresets.forEach { (liters, label) ->
                        val active = !showCustomGoalInput && kotlin.math.abs(currentWaterTarget - liters) < 0.05
                        WaterPillOption(
                            label = label,
                            selected = active,
                            onClick = {
                                haptics.select()
                                showCustomGoalInput = false
                                onUpdateWaterTarget(liters)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("water_goal_${liters.toInt()}l")
                        )
                    }
                    WaterPillOption(
                        label = "Custom",
                        selected = showCustomGoalInput,
                        onClick = {
                            haptics.select()
                            showCustomGoalInput = !showCustomGoalInput
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("water_goal_custom")
                    )
                }

                if (showCustomGoalInput) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StyledTextField(
                            value = customGoalText,
                            onValueChange = {
                                customGoalText = sanitizeSingleDecimalInput(it, maxWholeDigits = 2, maxFractionDigits = 2)
                                customGoalError = null
                            },
                            label = "Target Litres (0.5 – 10.0)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("water_custom_goal_input")
                        )
                        IosSecondaryButton(
                            text = "Set",
                            onClick = rememberDebouncedAction(350L) {
                                val parsed = customGoalText.toDoubleOrNull()
                                if (parsed == null || parsed !in 0.5..10.0) {
                                    customGoalError = "Enter a daily target between 0.5 and 10.0 L."
                                    haptics.warning()
                                    return@rememberDebouncedAction
                                }
                                customGoalError = null
                                haptics.success()
                                onUpdateWaterTarget(parsed)
                                showCustomGoalInput = false
                            },
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("water_custom_goal_set_button")
                        )
                    }
                    customGoalError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.dangerText,
                            modifier = Modifier.testTag("water_custom_goal_error")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Pour size selector: 250 ml, 500 ml, Custom
                Text(
                    text = "POUR AMOUNT",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WaterPillOption(
                        label = "250 ml",
                        selected = !showCustomPourInput && selectedPourMl == 250,
                        onClick = {
                            haptics.select()
                            showCustomPourInput = false
                            customPourError = null
                            selectedPourMl = 250
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("water_pour_250ml")
                    )
                    WaterPillOption(
                        label = "500 ml",
                        selected = !showCustomPourInput && selectedPourMl == 500,
                        onClick = {
                            haptics.select()
                            showCustomPourInput = false
                            customPourError = null
                            selectedPourMl = 500
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("water_pour_500ml")
                    )
                    WaterPillOption(
                        label = "Custom",
                        selected = showCustomPourInput,
                        onClick = {
                            haptics.select()
                            showCustomPourInput = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("water_pour_custom")
                    )
                }

                if (showCustomPourInput) {
                    Spacer(modifier = Modifier.height(10.dp))
                    StyledTextField(
                        value = customPourMlText,
                        onValueChange = {
                            customPourMlText = sanitizeBoundedDigits(it, maxDigits = 4)
                            customPourError = null
                        },
                        label = "Custom Pour (50 – 2000 ml)",
                        placeholder = "e.g., 350 or 750",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("water_custom_pour_input")
                    )
                    customPourError?.let { err ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.dangerText,
                            modifier = Modifier.testTag("water_custom_pour_error")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val debouncedWaterPour = rememberDebouncedAction(350L) {
                    if (showCustomPourInput) {
                        val customVal = customPourMlText.toIntOrNull()
                        if (customVal == null || customVal !in 50..2000) {
                            customPourError = "Enter a pour amount between 50 and 2000 ml."
                            haptics.warning()
                            return@rememberDebouncedAction
                        }
                        customPourError = null
                    }
                    val delta = effectivePourMl / 1000.0
                    val beforeGoal = currentWaterLiters < currentWaterTarget
                    val hitsGoal = beforeGoal && (currentWaterLiters + delta) >= currentWaterTarget
                    if (hitsGoal) {
                        haptics.milestone()
                    } else {
                        haptics.success()
                    }
                    pourUndoStack.add(delta)
                    if (pourUndoStack.size > 40) {
                        pourUndoStack.removeAt(0)
                    }
                    pourPulseKey += 1
                    onLogWaterPour(delta, currentWaterTarget)
                }

                val debouncedUndoWater = rememberDebouncedAction(300L) {
                    if (currentWaterLiters <= 0.0) return@rememberDebouncedAction
                    haptics.tap()
                    val undoDelta = if (pourUndoStack.isNotEmpty()) {
                        pourUndoStack.removeAt(pourUndoStack.lastIndex)
                    } else {
                        0.25.coerceAtMost(currentWaterLiters)
                    }
                    onLogWaterPour(-undoDelta, currentWaterTarget)
                }

                // Smooth animated water pour CTA + quick undo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AnimatedWaterPourButton(
                        pourLabel = pourLabel,
                        onPour = debouncedWaterPour,
                        modifier = Modifier.weight(1f)
                    )

                    if (currentWaterLiters > 0.0) {
                        Box(
                            modifier = Modifier
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(vc.surfaceField)
                                .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
                                .clickable(onClick = debouncedUndoWater)
                                .testTag("wellness_undo_water_button")
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo last water pour",
                                tint = vc.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. REAL-WORLD SLEEP CARD (Health Connect + Manual Bedtime Picker)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialSectionHeader(
                title = "Sleep Recovery",
                kicker = "REST ARCHITECTURE",
                accentColor = vc.indigo,
                trailing = sleepSource
            )
            LumaBentoCard(contentPadding = PaddingValues(18.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IosIconTile(
                            icon = Icons.Filled.Bedtime,
                            backgroundColor = vc.indigo,
                            size = 42.dp,
                            iconSize = 20.dp
                        )
                        Column {
                            Text(
                                text = "${sleepDisplay}h",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground
                            )
                            Text(
                                text = sleepWindowLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                        }
                    }
                    PillBadge(text = sleepSource, accentColor = vc.indigo)
                }

                Spacer(modifier = Modifier.height(12.dp))
                LinearAccentProgress(
                    progressFraction = (sleepHours / customization.sleepTargetHours.coerceAtLeast(1.0))
                        .toFloat()
                        .coerceIn(0f, 1f),
                    color = vc.indigo,
                    height = 7.dp
                )

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(vc.indigo.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, vc.indigo.copy(alpha = 0.55f)), RoundedCornerShape(14.dp))
                            .clickable(enabled = !isSyncingSleep) {
                                if (isPro) {
                                    triggerHealthConnectSync()
                                } else {
                                    haptics.select()
                                    onOpenPaywall("Watch & Google Fit Sleep Sync")
                                }
                            }
                            .testTag("wellness_sync_health_connect_button")
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isSyncingSleep) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = vc.indigo
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Filled.Watch,
                                    contentDescription = null,
                                    tint = vc.indigo,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = if (isSyncingSleep) "Syncing…" else "Sync Watch",
                                style = MaterialTheme.typography.labelLarge,
                                color = vc.indigo
                            )
                            if (!isPro) {
                                ProBadgeChip(text = "PRO")
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(vc.surfaceField)
                            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                            .clickable {
                                haptics.tap()
                                showBedtimeDialog = true
                            }
                            .testTag("wellness_bedtime_picker_button")
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Sync,
                                contentDescription = null,
                                tint = vc.foreground,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Bedtime Picker",
                                style = MaterialTheme.typography.labelLarge,
                                color = vc.foreground
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Quick Adjust", style = MaterialTheme.typography.labelMedium, color = vc.muted)
                    Text("${sleepDisplay}h", style = MaterialTheme.typography.labelLarge, color = vc.indigo)
                }
                Slider(
                    value = sleepHours.toFloat().coerceIn(3f, 12f),
                    onValueChange = { raw ->
                        val snapped = ((raw * 2f).roundToInt() / 2.0).coerceIn(3.0, 12.0)
                        if (snapped != sleepHours) {
                            sleepHours = snapped
                            sleepSource = "Manual"
                            haptics.sliderStep(((snapped - 3.0) / 9.0).toFloat())
                        }
                    },
                    valueRange = 3f..12f,
                    steps = 17,
                    colors = SliderDefaults.colors(
                        thumbColor = vc.indigo,
                        activeTrackColor = vc.indigo,
                        inactiveTrackColor = vc.surfaceField
                    )
                )
            }
        }

        // 4. MOOD & REFLECTION CHECK-IN
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialSectionHeader(
                title = "Mood",
                accentColor = vc.accent,
                trailing = today
            )
            LumaBentoCard(contentPadding = PaddingValues(18.dp)) {
                Text(
                    text = "MOOD",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                Spacer(modifier = Modifier.height(8.dp))
                IosSegmentedControl(
                    options = AppConstants.MOOD_OPTIONS,
                    selectedOption = mood,
                    onSelect = {
                        haptics.select()
                        mood = it
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))
                StyledTextField(
                    value = notes,
                    onValueChange = { notes = it.take(300) },
                    label = "Notes",
                    placeholder = "Energy, recovery...",
                    singleLine = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 84.dp)
                        .testTag("wellness_notes_input")
                )

                val debouncedSaveCheckIn = rememberDebouncedAction(350L) {
                    haptics.success()
                    onSaveLog(
                        sleepHours,
                        currentWaterLiters,
                        currentWaterTarget,
                        mood,
                        notes.trim(),
                        bedtimeMinutes,
                        wakeMinutes,
                        sleepSource
                    )
                    savedFeedback = true
                }

                Spacer(modifier = Modifier.height(14.dp))
                PrimaryAccentButton(
                    text = if (savedFeedback) "Saved ✓" else "Save",
                    onClick = debouncedSaveCheckIn,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wellness_save_button")
                )
            }
        }

        // 5. RECENT HISTORY
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            EditorialSectionHeader(
                title = "History",
                accentColor = vc.accent,
                trailing = "${logs.size}d"
            )
            if (logs.isEmpty()) {
                MinimalEmptyStateCard(
                    icon = Icons.Filled.Bedtime,
                    title = "No Logs",
                    subtitle = "Save today's check-in.",
                    actionLabel = "Save",
                    onAction = rememberDebouncedAction(350L) {
                        haptics.success()
                        onSaveLog(
                            sleepHours,
                            currentWaterLiters,
                            currentWaterTarget,
                            mood,
                            notes.trim(),
                            bedtimeMinutes,
                            wakeMinutes,
                            sleepSource
                        )
                        savedFeedback = true
                    },
                    actionTestTag = "wellness_empty_checkin_button"
                )
            } else {
                LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                    logs.take(10).forEachIndexed { index, log ->
                        val litersText = String.format(Locale.US, "%.2f L", log.effectiveWaterLiters)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = log.date,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = vc.foreground
                                )
                                PillBadge(text = log.mood, accentColor = vc.rose)
                            }
                            Text(
                                text = "Sleep ${log.sleepHours}h (${log.sleepSource}) · Water $litersText / ${String.format(Locale.US, "%.1f", log.effectiveWaterTargetLiters)} L",
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                            if (log.notes.isNotBlank()) {
                                Text(
                                    text = "\"${log.notes}\"",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontStyle = FontStyle.Italic,
                                    color = vc.foreground.copy(alpha = 0.85f)
                                )
                            }
                        }
                        if (index < logs.take(10).lastIndex) {
                            IosHairlineDivider(insetStart = 16.dp)
                        }
                    }
                }
            }
        }
        }
            }
        }
    }
}

@Composable
private fun WaterPillOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) vc.cyan.copy(alpha = 0.18f) else vc.surfaceField)
            .border(
                BorderStroke(1.dp, if (selected) vc.cyan else vc.border),
                RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) vc.cyan else vc.muted
        )
    }
}

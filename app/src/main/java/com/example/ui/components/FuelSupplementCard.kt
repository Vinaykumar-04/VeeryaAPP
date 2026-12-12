package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SupplementCategory
import com.example.data.SupplementItem
import com.example.data.SupplementLog
import com.example.data.SupplementTiming
import com.example.notifications.VeeryaNotificationManager
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID

/**
 * Daily Supplement Stack tracker card inside the Fuel screen.
 * Supports Whey Protein, Creatine Monohydrate, Electrolytes, and custom supplements
 * with 1-tap check-in, consecutive daily streaks, and optional Fuel/Hydration auto-sync.
 */
@Composable
fun FuelSupplementStackCard(
    supplements: List<SupplementItem>,
    supplementLogs: List<SupplementLog>,
    todayDateKey: String,
    onToggleTaken: (String) -> Unit,
    onAddSupplement: (SupplementItem) -> Unit,
    onDeleteSupplement: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onUpdateReminder: (supplementId: String, enabled: Boolean, hour: Int, minute: Int) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    var showAddSheet by remember { mutableStateOf(false) }
    var reminderEditSupplementId by remember { mutableStateOf<String?>(null) }

    val takenTodayIds = remember(supplementLogs, todayDateKey) {
        supplementLogs
            .filter { it.date == todayDateKey }
            .map { it.supplementId }
            .toSet()
    }
    val takenCount = supplements.count { it.id in takenTodayIds }
    val totalCount = supplements.size
    val progress = if (totalCount > 0) (takenCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val allTaken = totalCount > 0 && takenCount == totalCount

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fuel_supplement_stack_section"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Supplement Stack",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = vc.foreground
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (allTaken) vc.green.copy(alpha = 0.18f)
                            else vc.accentSoft
                        )
                        .border(
                            BorderStroke(
                                1.dp,
                                if (allTaken) vc.green.copy(alpha = 0.6f)
                                else vc.accent.copy(alpha = 0.45f)
                            ),
                            RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (allTaken) "ALL TAKEN" else "$takenCount/$totalCount TODAY",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (allTaken) vc.green else vc.accent,
                        modifier = Modifier.testTag("fuel_supplement_progress_badge")
                    )
                }
            }

            Surface(
                onClick = {
                    haptics.tap()
                    showAddSheet = true
                },
                shape = RoundedCornerShape(999.dp),
                color = vc.accentSoft,
                border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("fuel_add_supplement_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = "Add supplement",
                        tint = vc.accent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Add",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent
                    )
                }
            }
        }

        if (supplements.isEmpty()) {
            LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "No supplements in your stack",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = "Track Whey Protein, Creatine, and Electrolytes daily right alongside your meals.",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        IosSecondaryButton(
                            text = "Restore Essentials",
                            icon = Icons.Filled.Refresh,
                            onClick = {
                                haptics.select()
                                onRestoreDefaults()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fuel_restore_supplements_button")
                        )
                        PrimaryAccentButton(
                            text = "Custom",
                            icon = Icons.Filled.Add,
                            onClick = {
                                haptics.tap()
                                showAddSheet = true
                            },
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }
            }
        } else {
            LumaBentoCard(contentPadding = PaddingValues(0.dp)) {
                // Top stack progress bar
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    LinearAccentProgress(
                        progressFraction = progress,
                        color = if (allTaken) vc.green else vc.accent,
                        height = 6.dp
                    )
                }

                IosHairlineDivider(insetStart = 0.dp)

                supplements.forEachIndexed { index, item ->
                    key(item.id) {
                        val isTaken = item.id in takenTodayIds
                        val streakDays = remember(supplementLogs, item.id, todayDateKey) {
                            computeSupplementStreak(supplementLogs, item.id, todayDateKey)
                        }
                        val tickMotion = rememberTactileTickMotion(
                            checked = isTaken,
                            dimmedAlpha = 0.72f,
                            label = "supp_tick_${item.id}"
                        )
                        val accentColor = supplementAccentColor(item.category, vc.accent, vc.cyan, vc.green, vc.amber, vc.purple)
                        val categoryIcon = supplementCategoryIcon(item.category)

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    scaleX = tickMotion.rowScale
                                    scaleY = tickMotion.rowScale
                                }
                                .clickable {
                                    triggerTactileTickHaptic(
                                        haptics = haptics,
                                        platformHaptics = platformHaptics,
                                        nowChecked = !isTaken
                                    )
                                    onToggleTaken(item.id)
                                }
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("fuel_supp_row_${item.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(accentColor.copy(alpha = 0.14f))
                                    .border(
                                        BorderStroke(1.dp, accentColor.copy(alpha = 0.42f)),
                                        RoundedCornerShape(12.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = categoryIcon,
                                    contentDescription = item.category,
                                    tint = accentColor,
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer { alpha = tickMotion.contentAlpha },
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = vc.foreground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (streakDays >= 2) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(vc.green.copy(alpha = 0.16f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "${streakDays}d",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = vc.green
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = item.dosageLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = vc.muted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(vc.surfaceField)
                                            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(6.dp))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = item.timing.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = vc.muted
                                        )
                                    }

                                    if (item.autoSyncMacros && item.proteinGrams > 0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(vc.amber.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "+${item.proteinGrams}g P sync",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = vc.amber
                                            )
                                        }
                                    } else if (item.autoSyncMacros && item.hydrationLiters > 0.0) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(vc.cyan.copy(alpha = 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "+${String.format(Locale.US, "%.1f", item.hydrationLiters)}L sync",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = vc.cyan
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    onClick = {
                                        haptics.tap()
                                        reminderEditSupplementId = item.id
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (item.reminderEnabled) accentColor.copy(alpha = 0.14f) else vc.surfaceField,
                                    border = BorderStroke(
                                        1.dp,
                                        if (item.reminderEnabled) accentColor.copy(alpha = 0.5f) else vc.border
                                    ),
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .testTag("fuel_supplement_reminder_${item.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.reminderEnabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                                            contentDescription = if (item.reminderEnabled) {
                                                "Daily reminder active for ${item.name}"
                                            } else {
                                                "Set daily reminder for ${item.name}"
                                            },
                                            tint = if (item.reminderEnabled) accentColor else vc.muted,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (item.reminderEnabled) {
                                                "Daily · ${formatReminderTime12h(item.reminderHour, item.reminderMinute)}"
                                            } else {
                                                "Set daily reminder"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            fontWeight = if (item.reminderEnabled) FontWeight.Bold else FontWeight.Medium,
                                            color = if (item.reminderEnabled) accentColor else vc.muted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    haptics.tap()
                                    onDeleteSupplement(item.id)
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("fuel_supp_delete_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove ${item.name}",
                                    tint = vc.muted.copy(alpha = 0.72f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            TactileTickBadge(
                                checked = isTaken,
                                motion = tickMotion,
                                checkedContainerColor = vc.green,
                                uncheckedContainerColor = vc.surfaceField,
                                checkedBorderColor = vc.green,
                                uncheckedBorderColor = accentColor.copy(alpha = 0.55f),
                                checkedIconTint = vc.onAccent,
                                showCheckWhenUnchecked = true,
                                uncheckedIconTint = accentColor,
                                badgeSize = 34.dp,
                                haloContainerSize = 44.dp,
                                iconSize = 16.dp,
                                borderWidth = 1.dp,
                                contentDescription = if (isTaken) "${item.name} taken today" else "Mark ${item.name} taken",
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable {
                                        triggerTactileTickHaptic(
                                            haptics = haptics,
                                            platformHaptics = platformHaptics,
                                            nowChecked = !isTaken
                                        )
                                        onToggleTaken(item.id)
                                    }
                                    .testTag("fuel_supp_check_${item.id}")
                            )
                        }

                        if (index < supplements.lastIndex) {
                            IosHairlineDivider(insetStart = 66.dp)
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        AddSupplementSheet(
            onDismiss = { showAddSheet = false },
            onSave = { item ->
                onAddSupplement(item)
                showAddSheet = false
            }
        )
    }

    val reminderTarget = reminderEditSupplementId?.let { id ->
        supplements.firstOrNull { it.id == id }
    }
    if (reminderTarget != null) {
        SupplementReminderSheet(
            item = reminderTarget,
            onDismiss = { reminderEditSupplementId = null },
            onSaveReminder = { enabled, hour, minute ->
                onUpdateReminder(reminderTarget.id, enabled, hour, minute)
                reminderEditSupplementId = null
            }
        )
    }
}

@Composable
private fun SupplementReminderSheet(
    item: SupplementItem,
    onDismiss: () -> Unit,
    onSaveReminder: (enabled: Boolean, hour: Int, minute: Int) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current

    var enabled by remember(item.id) { mutableStateOf(item.reminderEnabled) }
    var hour by remember(item.id) { mutableIntStateOf(item.reminderHour.coerceIn(0, 23)) }
    var minute by remember(item.id) { mutableIntStateOf(item.reminderMinute.coerceIn(0, 59)) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            enabled = true
        } else {
            permissionDeniedNote = true
            enabled = false
        }
    }

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "${item.name} Reminder",
        subtitle = "Daily alert if not yet taken today"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(vc.surfaceField)
                .border(
                    BorderStroke(1.dp, if (enabled) vc.accent.copy(alpha = 0.55f) else vc.border),
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (enabled) Icons.Filled.NotificationsActive else Icons.Filled.NotificationsNone,
                    contentDescription = null,
                    tint = if (enabled) vc.accent else vc.muted,
                    modifier = Modifier.size(20.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Daily Supplement Alert",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.foreground
                    )
                    Text(
                        text = if (enabled) {
                            "Scheduled daily at ${formatReminderTime12h(hour, minute)}"
                        } else {
                            "Turn on to stay consistent every day"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
            }
            Switch(
                checked = enabled,
                onCheckedChange = { wantEnable ->
                    haptics.select()
                    if (!wantEnable) {
                        enabled = false
                        permissionDeniedNote = false
                    } else if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !VeeryaNotificationManager.hasNotificationPermission(context)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        enabled = true
                        permissionDeniedNote = false
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = vc.accent
                ),
                modifier = Modifier.testTag("supp_reminder_toggle_${item.id}")
            )
        }

        if (permissionDeniedNote) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Notification permission is required to send daily supplement reminders. Enable it in Android Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = vc.amber
            )
        }

        if (enabled) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "REMINDER TIME",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
            Spacer(modifier = Modifier.height(8.dp))
            ReminderTimePickerControls(
                hour = hour,
                minute = minute,
                onTimeChange = { h, m ->
                    hour = h
                    minute = m
                },
                testTagPrefix = "supp_reminder"
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Skips silently if you already checked off ${item.name} today, and includes a quick Mark Taken action right in the notification.",
                style = MaterialTheme.typography.bodySmall,
                color = vc.muted
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryAccentButton(
            text = if (enabled) "Save Daily Reminder" else "Turn Off Reminder",
            icon = Icons.Filled.Check,
            onClick = {
                haptics.success()
                onSaveReminder(enabled, hour, minute)
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("supp_reminder_save_button")
        )
    }
}

@Composable
private fun AddSupplementSheet(
    onDismiss: () -> Unit,
    onSave: (SupplementItem) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current

    var name by remember { mutableStateOf("") }
    var dosage by remember { mutableStateOf("1 scoop") }
    var category by remember { mutableStateOf(SupplementCategory.PROTEIN) }
    var timing by remember { mutableStateOf(SupplementTiming.POST_WORKOUT) }
    var autoSync by remember { mutableStateOf(true) }
    var proteinText by remember { mutableStateOf("24") }
    var caloriesText by remember { mutableStateOf("120") }
    var hydrationText by remember { mutableStateOf("0.5") }
    var reminderEnabled by remember { mutableStateOf(false) }
    var reminderHour by remember { mutableIntStateOf(19) }
    var reminderMinute by remember { mutableIntStateOf(0) }
    var reminderPermissionDenied by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            reminderPermissionDenied = false
            reminderEnabled = true
        } else {
            reminderPermissionDenied = true
            reminderEnabled = false
        }
    }

    val isElectrolyteMode = category == SupplementCategory.ELECTROLYTES
    val isMacroMode = category == SupplementCategory.PROTEIN || category == SupplementCategory.CUSTOM

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Add Supplement",
        subtitle = "Track daily dosage, timing & Fuel sync"
    ) {
        StyledTextField(
            value = name,
            onValueChange = { name = it },
            label = "Supplement Name (e.g., Whey Isolate, Creatine, Omega-3)",
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_supp_name_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        StyledTextField(
            value = dosage,
            onValueChange = { dosage = it },
            label = "Dosage (e.g., 1 scoop, 5g, 1 packet)",
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_supp_dosage_input")
        )

        Spacer(modifier = Modifier.height(12.dp))
        Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SupplementCategory.ALL.forEach { cat ->
                val chosen = category == cat
                Surface(
                    onClick = {
                        haptics.select()
                        category = cat
                        when (cat) {
                            SupplementCategory.PROTEIN -> {
                                dosage = "1 scoop · 24g protein"
                                timing = SupplementTiming.POST_WORKOUT
                                proteinText = "24"
                                caloriesText = "120"
                                autoSync = true
                                reminderHour = 19
                                reminderMinute = 0
                            }
                            SupplementCategory.CREATINE -> {
                                dosage = "5g · Daily saturation"
                                timing = SupplementTiming.ANYTIME
                                proteinText = "0"
                                caloriesText = "0"
                                autoSync = false
                                reminderHour = 9
                                reminderMinute = 0
                            }
                            SupplementCategory.ELECTROLYTES -> {
                                dosage = "1 packet · +0.5L"
                                timing = SupplementTiming.PRE_WORKOUT
                                hydrationText = "0.5"
                                autoSync = true
                                reminderHour = 17
                                reminderMinute = 0
                            }
                            SupplementCategory.PRE_WORKOUT -> {
                                dosage = "1 scoop"
                                timing = SupplementTiming.PRE_WORKOUT
                                autoSync = false
                                reminderHour = 17
                                reminderMinute = 30
                            }
                            else -> {
                                dosage = "1 serving"
                                autoSync = false
                                reminderHour = 8
                                reminderMinute = 30
                            }
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = cat,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                        color = if (chosen) vc.accent else vc.muted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("TIMING", style = MaterialTheme.typography.labelSmall, color = vc.muted)
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SupplementTiming.ALL.forEach { slot ->
                val chosen = timing == slot
                Surface(
                    onClick = {
                        haptics.select()
                        timing = slot
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = if (chosen) vc.accentSoft else vc.surfaceField,
                    border = BorderStroke(1.dp, if (chosen) vc.accent else vc.border),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = slot,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (chosen) FontWeight.Bold else FontWeight.Medium,
                        color = if (chosen) vc.accent else vc.muted,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        if (isMacroMode || isElectrolyteMode) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(vc.surfaceField)
                    .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isElectrolyteMode) "Auto-add to Hydration" else "Auto-log to Fuel Macros",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.foreground
                    )
                    Text(
                        text = if (isElectrolyteMode) "Adds water volume when checked off" else "Counts protein & calories in today's Fuel",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
                Switch(
                    checked = autoSync,
                    onCheckedChange = {
                        haptics.select()
                        autoSync = it
                    },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = vc.accent
                    )
                )
            }

            if (autoSync) {
                Spacer(modifier = Modifier.height(10.dp))
                if (isElectrolyteMode) {
                    StyledTextField(
                        value = hydrationText,
                        onValueChange = { hydrationText = sanitizeDecimalInput(it) },
                        label = "Hydration Volume (Liters, e.g., 0.5)",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StyledTextField(
                            value = proteinText,
                            onValueChange = { proteinText = sanitizeIntInput(it, maxDigits = 3) },
                            label = "Protein (g)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        StyledTextField(
                            value = caloriesText,
                            onValueChange = { caloriesText = sanitizeIntInput(it, maxDigits = 4) },
                            label = "Calories (kcal)",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(vc.surfaceField)
                .border(
                    BorderStroke(1.dp, if (reminderEnabled) vc.accent.copy(alpha = 0.55f) else vc.border),
                    RoundedCornerShape(14.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Daily Reminder Alert",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.foreground
                )
                Text(
                    text = if (reminderEnabled) {
                        "Notifies daily at ${formatReminderTime12h(reminderHour, reminderMinute)} if untaken"
                    } else {
                        "Optional nudge so you never miss a dose"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
            Switch(
                checked = reminderEnabled,
                onCheckedChange = { wantEnable ->
                    haptics.select()
                    if (!wantEnable) {
                        reminderEnabled = false
                        reminderPermissionDenied = false
                    } else if (
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !VeeryaNotificationManager.hasNotificationPermission(context)
                    ) {
                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        reminderEnabled = true
                        reminderPermissionDenied = false
                    }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = vc.accent
                ),
                modifier = Modifier.testTag("add_supp_reminder_toggle")
            )
        }

        if (reminderPermissionDenied) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Enable notification permission in Android Settings to schedule daily alerts.",
                style = MaterialTheme.typography.bodySmall,
                color = vc.amber
            )
        }

        if (reminderEnabled) {
            Spacer(modifier = Modifier.height(10.dp))
            ReminderTimePickerControls(
                hour = reminderHour,
                minute = reminderMinute,
                onTimeChange = { h, m ->
                    reminderHour = h
                    reminderMinute = m
                },
                testTagPrefix = "add_supp_reminder"
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        PrimaryAccentButton(
            text = "Add to Stack",
            icon = Icons.Filled.Check,
            enabled = name.isNotBlank(),
            onClick = {
                haptics.success()
                val protein = if (isMacroMode && autoSync) proteinText.toIntOrNull() ?: 0 else 0
                val calories = if (isMacroMode && autoSync) caloriesText.toIntOrNull() ?: 0 else 0
                val water = if (isElectrolyteMode && autoSync) hydrationText.toDoubleOrNull() ?: 0.0 else 0.0
                onSave(
                    SupplementItem(
                        id = "supp_${UUID.randomUUID()}",
                        name = name.trim(),
                        dosageLabel = dosage.trim().ifBlank { "1 serving" },
                        category = category,
                        timing = timing,
                        calories = calories,
                        proteinGrams = protein,
                        hydrationLiters = water,
                        autoSyncMacros = autoSync && (protein > 0 || calories > 0 || water > 0.0),
                        reminderEnabled = reminderEnabled,
                        reminderHour = reminderHour,
                        reminderMinute = reminderMinute
                    )
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_supp_save_button")
        )
    }
}

private fun supplementCategoryIcon(category: String): ImageVector = when (category) {
    SupplementCategory.PROTEIN -> Icons.Filled.FitnessCenter
    SupplementCategory.CREATINE -> Icons.Filled.Bolt
    SupplementCategory.ELECTROLYTES -> Icons.Filled.WaterDrop
    SupplementCategory.PRE_WORKOUT -> Icons.Filled.LocalFireDepartment
    SupplementCategory.VITAMIN -> Icons.Filled.Eco
    else -> Icons.Filled.Bolt
}

private fun supplementAccentColor(
    category: String,
    accent: Color,
    cyan: Color,
    green: Color,
    amber: Color,
    purple: Color
): Color = when (category) {
    SupplementCategory.PROTEIN -> accent
    SupplementCategory.CREATINE -> green
    SupplementCategory.ELECTROLYTES -> cyan
    SupplementCategory.PRE_WORKOUT -> amber
    SupplementCategory.VITAMIN -> purple
    else -> accent
}

private fun computeSupplementStreak(
    logs: List<SupplementLog>,
    supplementId: String,
    todayDateKey: String
): Int {
    val takenDates = logs
        .asSequence()
        .filter { it.supplementId == supplementId }
        .map { it.date }
        .toSet()
    if (takenDates.isEmpty()) return 0

    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val parsedToday = try {
        fmt.parse(todayDateKey)
    } catch (_: Exception) {
        null
    }
    if (parsedToday != null) {
        cal.time = parsedToday
    }

    // If not yet taken today, allow streak anchored on yesterday so user sees ongoing streak
    var cursorKey = fmt.format(cal.time)
    if (cursorKey !in takenDates) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
        cursorKey = fmt.format(cal.time)
        if (cursorKey !in takenDates) return 0
    }

    var streak = 0
    while (cursorKey in takenDates && streak < 365) {
        streak++
        cal.add(Calendar.DAY_OF_YEAR, -1)
        cursorKey = fmt.format(cal.time)
    }
    return streak
}

package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
 * Tap-to-Expand Daily Supplement Stack inside the Fuel screen with full user customization.
 * - Collapsed by default into a compact progress pill/card so Fuel stays crisp and uncluttered.
 * - Tap header to expand smoothly into the interactive stack with:
 *   - 1-tap check-in & streak badges
 *   - Full customization: add custom supplements, edit ANY supplement's name/dosage/category/
 *     custom timing/all macros (calories, protein, carbs, fats)/hydration/daily reminder,
 *     reorder stack items up/down, delete items, or restore essentials.
 * - Strictly bound to VeeryaTheme.colors (zero hardcoded hex colors).
 */
@Composable
fun FuelSupplementStackCard(
    supplements: List<SupplementItem>,
    supplementLogs: List<SupplementLog>,
    todayDateKey: String,
    onToggleTaken: (String) -> Unit,
    onAddSupplement: (SupplementItem) -> Unit,
    onUpdateSupplement: (SupplementItem) -> Unit = {},
    onMoveSupplement: (supplementId: String, direction: Int) -> Unit = { _, _ -> },
    onDeleteSupplement: (String) -> Unit,
    onRestoreDefaults: () -> Unit,
    onUpdateReminder: (supplementId: String, enabled: Boolean, hour: Int, minute: Int) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current

    // Collapsed by default -> tap to expand cleanly
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    var isCustomizeMode by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }
    var editingSupplement by remember { mutableStateOf<SupplementItem?>(null) }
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

    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "supplement_expand_chevron"
    )

    LumaBentoCard(
        contentPadding = PaddingValues(0.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("fuel_supplement_stack_section")
    ) {
        // ═══ TAP-TO-EXPAND COMPACT HEADER ═══
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable {
                    haptics.select()
                    isExpanded = !isExpanded
                    if (!isExpanded) isCustomizeMode = false
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
                .testTag("fuel_supplement_expand_header"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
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
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (allTaken) vc.green.copy(alpha = 0.16f) else vc.accentSoft)
                            .border(
                                BorderStroke(
                                    1.dp,
                                    if (allTaken) vc.green.copy(alpha = 0.55f) else vc.accent.copy(alpha = 0.45f)
                                ),
                                RoundedCornerShape(11.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Supplement stack",
                            tint = if (allTaken) vc.green else vc.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "Supplement Stack",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                totalCount == 0 -> "No items yet · Tap to customize"
                                isExpanded -> "Tap items to check off or customize"
                                allTaken -> "All $totalCount taken today · Tap to manage"
                                else -> "$takenCount of $totalCount taken · Tap to expand"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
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
                            text = if (allTaken) "DONE" else "$takenCount/$totalCount",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (allTaken) vc.green else vc.accent,
                            modifier = Modifier.testTag("fuel_supplement_progress_badge")
                        )
                    }

                    Icon(
                        imageVector = Icons.Filled.KeyboardArrowDown,
                        contentDescription = if (isExpanded) "Collapse supplement stack" else "Expand supplement stack",
                        tint = vc.muted,
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(chevronRotation)
                    )
                }
            }

            if (totalCount > 0) {
                LinearAccentProgress(
                    progressFraction = progress,
                    color = if (allTaken) vc.green else vc.accent,
                    height = 5.dp
                )
            }
        }

        // ═══ EXPANDABLE BODY + FULL CUSTOMIZATION ═══
        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(tween(240)) + fadeIn(tween(180)),
            exit = shrinkVertically(tween(200)) + fadeOut(tween(140))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                IosHairlineDivider(insetStart = 0.dp)

                // Expanded Action Toolbar: Add Custom + Customize Mode
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            showAddSheet = true
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = vc.accentSoft,
                        border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .testTag("fuel_add_supplement_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add custom supplement",
                                tint = vc.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.size(5.dp))
                            Text(
                                text = "Add Custom",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = vc.accent
                            )
                        }
                    }

                    if (supplements.isNotEmpty()) {
                        Surface(
                            onClick = {
                                haptics.select()
                                isCustomizeMode = !isCustomizeMode
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (isCustomizeMode) vc.accent else vc.surfaceField,
                            border = BorderStroke(
                                1.dp,
                                if (isCustomizeMode) vc.accent else vc.border
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .testTag("fuel_customize_supplements_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = if (isCustomizeMode) Icons.Filled.Check else Icons.Filled.Tune,
                                    contentDescription = if (isCustomizeMode) "Done customizing" else "Customize supplement stack",
                                    tint = if (isCustomizeMode) vc.onAccent else vc.foreground,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.size(5.dp))
                                Text(
                                    text = if (isCustomizeMode) "Done Editing" else "Customize",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCustomizeMode) vc.onAccent else vc.foreground
                                )
                            }
                        }
                    }
                }

                IosHairlineDivider(insetStart = 0.dp)

                if (supplements.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Your stack is empty",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.foreground
                        )
                        Text(
                            text = "Build a 100% custom stack with dosages, timing, macro/water sync & reminders—or load essentials.",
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
                                text = "Add New",
                                icon = Icons.Filled.Add,
                                onClick = {
                                    haptics.tap()
                                    showAddSheet = true
                                },
                                modifier = Modifier.weight(0.75f)
                            )
                        }
                    }
                } else {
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
                            val accentColor = supplementAccentColor(
                                item.category,
                                vc.accent,
                                vc.cyan,
                                vc.green,
                                vc.amber,
                                vc.purple
                            )
                            val categoryIcon = supplementCategoryIcon(item.category)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        scaleX = tickMotion.rowScale
                                        scaleY = tickMotion.rowScale
                                    }
                                    .clickable {
                                        if (isCustomizeMode) {
                                            haptics.tap()
                                            editingSupplement = item
                                        } else {
                                            triggerTactileTickHaptic(
                                                haptics = haptics,
                                                platformHaptics = platformHaptics,
                                                nowChecked = !isTaken
                                            )
                                            onToggleTaken(item.id)
                                        }
                                    }
                                    .padding(horizontal = 14.dp, vertical = 11.dp)
                                    .testTag("fuel_supp_row_${item.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                        .graphicsLayer {
                                            alpha = if (isCustomizeMode) 1f else tickMotion.contentAlpha
                                        },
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
                                                text = item.timing.uppercase(Locale.US),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = vc.muted
                                            )
                                        }

                                        if (item.autoSyncMacros && (item.proteinGrams > 0 || item.calories > 0 || item.carbsGrams > 0 || item.fatsGrams > 0)) {
                                            val macroBadge = buildString {
                                                if (item.proteinGrams > 0) append("+${item.proteinGrams}g P")
                                                if (item.carbsGrams > 0) {
                                                    if (isNotEmpty()) append(" · ")
                                                    append("+${item.carbsGrams}g C")
                                                }
                                                if (isEmpty() && item.calories > 0) append("+${item.calories} kcal")
                                            }
                                            if (macroBadge.isNotEmpty()) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(vc.amber.copy(alpha = 0.14f))
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "$macroBadge sync",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontSize = 9.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = vc.amber
                                                    )
                                                }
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

                                if (isCustomizeMode) {
                                    // Full customization controls: Reorder Up/Down + Edit + Delete
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = {
                                                haptics.select()
                                                onMoveSupplement(item.id, -1)
                                            },
                                            enabled = index > 0,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("fuel_supp_move_up_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.KeyboardArrowUp,
                                                contentDescription = "Move ${item.name} up",
                                                tint = if (index > 0) vc.foreground else vc.muted.copy(alpha = 0.35f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                haptics.select()
                                                onMoveSupplement(item.id, 1)
                                            },
                                            enabled = index < supplements.lastIndex,
                                            modifier = Modifier
                                                .size(34.dp)
                                                .testTag("fuel_supp_move_down_${item.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.KeyboardArrowDown,
                                                contentDescription = "Move ${item.name} down",
                                                tint = if (index < supplements.lastIndex) vc.foreground else vc.muted.copy(alpha = 0.35f),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            editingSupplement = item
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("fuel_supp_edit_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit ${item.name}",
                                            tint = vc.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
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
                                            tint = vc.dangerText,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else {
                                    // Clean normal mode: quick Edit button + 1-tap Taken check
                                    IconButton(
                                        onClick = {
                                            haptics.tap()
                                            editingSupplement = item
                                        },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("fuel_supp_edit_${item.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Edit,
                                            contentDescription = "Edit ${item.name}",
                                            tint = vc.muted.copy(alpha = 0.78f),
                                            modifier = Modifier.size(17.dp)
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
                            }

                            if (index < supplements.lastIndex) {
                                IosHairlineDivider(insetStart = 66.dp)
                            }
                        }
                    }

                    // Customize mode footer with Restore Essentials option
                    AnimatedVisibility(visible = isCustomizeMode) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            IosHairlineDivider(insetStart = 0.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IosSecondaryButton(
                                    text = "Restore Essentials",
                                    icon = Icons.Filled.Refresh,
                                    onClick = {
                                        haptics.select()
                                        onRestoreDefaults()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("fuel_restore_supplements_button")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSheet) {
        SupplementEditorSheet(
            existingItem = null,
            onDismiss = { showAddSheet = false },
            onSave = { item ->
                onAddSupplement(item)
                showAddSheet = false
            }
        )
    }

    val editTarget = editingSupplement
    if (editTarget != null) {
        SupplementEditorSheet(
            existingItem = editTarget,
            onDismiss = { editingSupplement = null },
            onSave = { updated ->
                onUpdateSupplement(updated)
                editingSupplement = null
            },
            onDelete = {
                onDeleteSupplement(editTarget.id)
                editingSupplement = null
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
                    checkedThumbColor = vc.onAccent,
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

/**
 * Full-customization Supplement Editor Bottom Sheet used for both Adding and Editing supplements.
 * Supports custom name, dosage, category, preset or custom timing, full Fuel macro + Hydration
 * auto-sync (calories, protein, carbs, fats, water liters), daily reminder schedule, and deletion.
 */
@Composable
private fun SupplementEditorSheet(
    existingItem: SupplementItem?,
    onDismiss: () -> Unit,
    onSave: (SupplementItem) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val context = LocalContext.current
    val isEditing = existingItem != null

    val initialIsCustomTiming = existingItem != null && existingItem.timing !in SupplementTiming.ALL

    var name by remember(existingItem?.id) { mutableStateOf(existingItem?.name.orEmpty()) }
    var dosage by remember(existingItem?.id) { mutableStateOf(existingItem?.dosageLabel ?: "1 scoop") }
    var category by remember(existingItem?.id) { mutableStateOf(existingItem?.category ?: SupplementCategory.PROTEIN) }
    var useCustomTiming by remember(existingItem?.id) { mutableStateOf(initialIsCustomTiming) }
    var timing by remember(existingItem?.id) {
        mutableStateOf(
            if (initialIsCustomTiming) SupplementTiming.ANYTIME
            else existingItem?.timing ?: SupplementTiming.POST_WORKOUT
        )
    }
    var customTimingText by remember(existingItem?.id) {
        mutableStateOf(if (initialIsCustomTiming) existingItem?.timing.orEmpty() else "")
    }
    var autoSync by remember(existingItem?.id) { mutableStateOf(existingItem?.autoSyncMacros ?: true) }
    var proteinText by remember(existingItem?.id) {
        mutableStateOf((existingItem?.proteinGrams ?: 24).toString())
    }
    var carbsText by remember(existingItem?.id) {
        mutableStateOf((existingItem?.carbsGrams ?: 0).toString())
    }
    var fatsText by remember(existingItem?.id) {
        mutableStateOf((existingItem?.fatsGrams ?: 0).toString())
    }
    var caloriesText by remember(existingItem?.id) {
        mutableStateOf((existingItem?.calories ?: 120).toString())
    }
    var hydrationText by remember(existingItem?.id) {
        val liters = existingItem?.hydrationLiters ?: 0.0
        mutableStateOf(if (liters > 0.0) String.format(Locale.US, "%.2f", liters).trimEnd('0').trimEnd('.') else "0")
    }
    var reminderEnabled by remember(existingItem?.id) { mutableStateOf(existingItem?.reminderEnabled ?: false) }
    var reminderHour by remember(existingItem?.id) { mutableIntStateOf(existingItem?.reminderHour ?: 19) }
    var reminderMinute by remember(existingItem?.id) { mutableIntStateOf(existingItem?.reminderMinute ?: 0) }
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

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = if (isEditing) "Customize Supplement" else "Add Custom Supplement",
        subtitle = "Configure dosage, timing, Fuel macro/hydration sync & daily reminder"
    ) {
        StyledTextField(
            value = name,
            onValueChange = { name = it },
            label = "Supplement Name (e.g., Whey Isolate, Creatine, Ashwagandha)",
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_supp_name_input")
        )
        Spacer(modifier = Modifier.height(10.dp))
        StyledTextField(
            value = dosage,
            onValueChange = { dosage = it },
            label = "Dosage / Serving (e.g., 1 scoop, 5g, 2 caps)",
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
                        // Only auto-prefill helpful defaults when creating a brand new supplement
                        if (!isEditing) {
                            when (cat) {
                                SupplementCategory.PROTEIN -> {
                                    dosage = "1 scoop · 24g protein"
                                    timing = SupplementTiming.POST_WORKOUT
                                    useCustomTiming = false
                                    proteinText = "24"
                                    carbsText = "3"
                                    fatsText = "1"
                                    caloriesText = "120"
                                    hydrationText = "0"
                                    autoSync = true
                                    reminderHour = 19
                                    reminderMinute = 0
                                }
                                SupplementCategory.CREATINE -> {
                                    dosage = "5g · Daily saturation"
                                    timing = SupplementTiming.ANYTIME
                                    useCustomTiming = false
                                    proteinText = "0"
                                    carbsText = "0"
                                    fatsText = "0"
                                    caloriesText = "0"
                                    hydrationText = "0"
                                    autoSync = false
                                    reminderHour = 9
                                    reminderMinute = 0
                                }
                                SupplementCategory.ELECTROLYTES -> {
                                    dosage = "1 packet · +0.5L"
                                    timing = SupplementTiming.PRE_WORKOUT
                                    useCustomTiming = false
                                    proteinText = "0"
                                    carbsText = "0"
                                    fatsText = "0"
                                    caloriesText = "0"
                                    hydrationText = "0.5"
                                    autoSync = true
                                    reminderHour = 17
                                    reminderMinute = 0
                                }
                                SupplementCategory.PRE_WORKOUT -> {
                                    dosage = "1 scoop"
                                    timing = SupplementTiming.PRE_WORKOUT
                                    useCustomTiming = false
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
                val chosen = !useCustomTiming && timing == slot
                Surface(
                    onClick = {
                        haptics.select()
                        useCustomTiming = false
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

            Surface(
                onClick = {
                    haptics.select()
                    useCustomTiming = true
                },
                shape = RoundedCornerShape(999.dp),
                color = if (useCustomTiming) vc.accentSoft else vc.surfaceField,
                border = BorderStroke(1.dp, if (useCustomTiming) vc.accent else vc.border),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("supp_custom_timing_chip")
            ) {
                Text(
                    text = "Custom…",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (useCustomTiming) FontWeight.Bold else FontWeight.Medium,
                    color = if (useCustomTiming) vc.accent else vc.muted,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        if (useCustomTiming) {
            Spacer(modifier = Modifier.height(8.dp))
            StyledTextField(
                value = customTimingText,
                onValueChange = { customTimingText = it },
                label = "Custom Timing (e.g., With Lunch, Before Bed)",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("supp_custom_timing_input")
            )
        }

        // Full Fuel Macro & Hydration Auto-Sync available for EVERY supplement
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(vc.surfaceField)
                .border(BorderStroke(1.dp, if (autoSync) vc.accent.copy(alpha = 0.45f) else vc.border), RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Auto-sync Fuel Macros & Hydration",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.foreground
                )
                Text(
                    text = "Adds nutrition & water automatically when checked off",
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
                    checkedThumbColor = vc.onAccent,
                    checkedTrackColor = vc.accent
                ),
                modifier = Modifier.testTag("supp_autosync_toggle")
            )
        }

        if (autoSync) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StyledTextField(
                    value = caloriesText,
                    onValueChange = { caloriesText = sanitizeIntInput(it, maxDigits = 4) },
                    label = "Calories (kcal)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                StyledTextField(
                    value = proteinText,
                    onValueChange = { proteinText = sanitizeIntInput(it, maxDigits = 3) },
                    label = "Protein (g)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StyledTextField(
                    value = carbsText,
                    onValueChange = { carbsText = sanitizeIntInput(it, maxDigits = 3) },
                    label = "Carbs (g)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                StyledTextField(
                    value = fatsText,
                    onValueChange = { fatsText = sanitizeIntInput(it, maxDigits = 3) },
                    label = "Fats (g)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                StyledTextField(
                    value = hydrationText,
                    onValueChange = { hydrationText = sanitizeDecimalInput(it) },
                    label = "Water (L)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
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
                    checkedThumbColor = vc.onAccent,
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
            text = if (isEditing) "Save Changes" else "Add to Stack",
            icon = Icons.Filled.Check,
            enabled = name.isNotBlank(),
            onClick = {
                haptics.success()
                val protein = if (autoSync) proteinText.toIntOrNull() ?: 0 else 0
                val carbs = if (autoSync) carbsText.toIntOrNull() ?: 0 else 0
                val fats = if (autoSync) fatsText.toIntOrNull() ?: 0 else 0
                val calories = if (autoSync) caloriesText.toIntOrNull() ?: 0 else 0
                val water = if (autoSync) hydrationText.toDoubleOrNull() ?: 0.0 else 0.0
                val resolvedTiming = if (useCustomTiming) {
                    customTimingText.trim().ifBlank { SupplementTiming.ANYTIME }
                } else {
                    timing
                }
                onSave(
                    SupplementItem(
                        id = existingItem?.id ?: "supp_${UUID.randomUUID()}",
                        name = name.trim(),
                        dosageLabel = dosage.trim().ifBlank { "1 serving" },
                        category = category,
                        timing = resolvedTiming,
                        calories = calories,
                        proteinGrams = protein,
                        carbsGrams = carbs,
                        fatsGrams = fats,
                        hydrationLiters = water,
                        autoSyncMacros = autoSync && (protein > 0 || carbs > 0 || fats > 0 || calories > 0 || water > 0.0),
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

        if (isEditing && onDelete != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                onClick = {
                    haptics.tap()
                    onDelete()
                },
                shape = RoundedCornerShape(14.dp),
                color = vc.dangerBg,
                border = BorderStroke(1.dp, vc.dangerBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("edit_supp_delete_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete supplement",
                        tint = vc.dangerText,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = "Remove from Stack",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = vc.dangerText
                    )
                }
            }
        }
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

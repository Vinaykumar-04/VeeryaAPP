package com.example.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization
import com.example.data.StepLog
import com.example.data.TodoTask
import com.example.data.WarriorRewardRank
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.ObsidianForeground
import com.example.ui.theme.StudioPalette
import com.example.ui.theme.SwatchAmber
import com.example.ui.theme.SwatchCyan
import com.example.ui.theme.SwatchEmerald
import com.example.ui.theme.SwatchPlatinum
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.contrastOnAccent
import com.example.ui.theme.parseHexColorOrNull
import com.example.widget.VeeryaWidgetStore
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private data class WidgetAccentSwatch(
    val key: String,
    val label: String,
    val color: Color?
)

private val widgetAccentSwatches = listOf(
    WidgetAccentSwatch(AppCustomization.WIDGET_ACCENT_MATCH_APP, "App", null),
    WidgetAccentSwatch(AppCustomization.ACCENT_CRIMSON, "Red", CrimsonAccent),
    WidgetAccentSwatch(AppCustomization.ACCENT_AMBER, "Gold", SwatchAmber),
    WidgetAccentSwatch(AppCustomization.ACCENT_CYAN, "Cyan", SwatchCyan),
    WidgetAccentSwatch(AppCustomization.ACCENT_EMERALD, "Green", SwatchEmerald),
    WidgetAccentSwatch(AppCustomization.ACCENT_PLATINUM, "Silver", SwatchPlatinum),
    WidgetAccentSwatch(AppCustomization.ACCENT_CUSTOM, "HEX", null)
)

@Composable
fun WidgetStudioCard(
    customization: AppCustomization,
    stepLog: StepLog,
    stepTarget: Int,
    todayKey: String,
    todaysCalories: Int,
    calorieTarget: Int,
    todaysProtein: Int,
    todaysCarbs: Int,
    todaysFats: Int,
    todaysWaterLiters: Double = 0.0,
    waterTargetLiters: Double = 3.0,
    todoTasks: List<TodoTask>,
    todoXp: Int,
    todoRemindersEnabled: Boolean,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onPinHydrationWidget: () -> Unit = {},
    onPinPriorityWidget: () -> Unit = {},
    onPinStepsWidget: () -> Unit,
    onPinFuelWidget: () -> Unit,
    onPinChecklistWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }

    var selectedTab by remember { mutableStateOf("Priority") }
    var hexDraft by remember(customization.widgetCustomHex) {
        mutableStateOf(customization.widgetCustomHex)
    }

    val effectiveAccentColor = remember(
        customization.widgetAccentKey,
        customization.widgetCustomHex,
        vc.accent
    ) {
        when (customization.widgetAccentKey) {
            AppCustomization.WIDGET_ACCENT_MATCH_APP -> vc.accent
            AppCustomization.ACCENT_AMBER -> SwatchAmber
            AppCustomization.ACCENT_CYAN -> SwatchCyan
            AppCustomization.ACCENT_EMERALD -> SwatchEmerald
            AppCustomization.ACCENT_PLATINUM -> SwatchPlatinum
            AppCustomization.ACCENT_CUSTOM -> parseHexColorOrNull(customization.widgetCustomHex) ?: CrimsonAccent
            else -> CrimsonAccent
        }
    }
    val effectiveOnAccent = remember(effectiveAccentColor) { contrastOnAccent(effectiveAccentColor) }

    val previewOpacity = customization.widgetOpacity.coerceIn(0.45f, 1.0f)
    val effectiveSurfaceStyle = if (customization.zenMode) {
        AppCustomization.WIDGET_SURFACE_MINIMAL
    } else {
        customization.widgetSurfaceStyle
    }
    val previewSurfaceBg = when (effectiveSurfaceStyle) {
        AppCustomization.WIDGET_SURFACE_OBSIDIAN -> Brush.verticalGradient(
            listOf(StudioPalette.StageObsidian.copy(alpha = previewOpacity), StudioPalette.StageObsidian.copy(alpha = previewOpacity))
        )
        AppCustomization.WIDGET_SURFACE_CRIMSON -> Brush.linearGradient(
            listOf(StudioPalette.StageCrimsonWidget.copy(alpha = previewOpacity), StudioPalette.StageObsidian.copy(alpha = previewOpacity))
        )
        AppCustomization.WIDGET_SURFACE_MINIMAL -> Brush.verticalGradient(
            listOf(
                StudioPalette.StageCard.copy(alpha = (previewOpacity * 0.60f).coerceIn(0.28f, 0.78f)),
                StudioPalette.StageDeep.copy(alpha = (previewOpacity * 0.66f).coerceIn(0.30f, 0.82f))
            )
        )
        else -> Brush.linearGradient(
            listOf(StudioPalette.StageSlatePanel.copy(alpha = previewOpacity), StudioPalette.StageDeep.copy(alpha = previewOpacity))
        )
    }
    val previewBorderColor = when (effectiveSurfaceStyle) {
        AppCustomization.WIDGET_SURFACE_OBSIDIAN -> ObsidianForeground.copy(alpha = 0.14f)
        AppCustomization.WIDGET_SURFACE_CRIMSON -> effectiveAccentColor.copy(alpha = 0.72f)
        AppCustomization.WIDGET_SURFACE_MINIMAL -> ObsidianForeground.copy(alpha = 0.22f)
        else -> ObsidianForeground.copy(alpha = 0.22f)
    }

    val pendingTodos = remember(todoTasks) { todoTasks.filter { !it.completed } }
    val rank = remember(todoXp) { WarriorRewardRank.rankForXp(todoXp) }
    val waterFormatted = remember(todaysWaterLiters) { String.format(Locale.US, "%.2f", todaysWaterLiters) }
    val waterTargetFormatted = remember(waterTargetLiters) { String.format(Locale.US, "%.1f", waterTargetLiters) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionHeading(
            title = "Widget Studio",
            trailing = "5 Resizable"
        )
        LumaBentoCard(
            accentHighlight = true,
            contentPadding = PaddingValues(18.dp),
            modifier = Modifier.testTag("settings_widget_studio_card")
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
                    Icon(
                        imageVector = Icons.Filled.Widgets,
                        contentDescription = null,
                        tint = vc.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Home Widgets",
                        style = MaterialTheme.typography.titleLarge,
                        color = vc.foreground
                    )
                }
                PillBadge(
                    text = if (customization.zenMode) "Zen Sync" else "Live Sync",
                    accentColor = effectiveAccentColor
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            val studioTabs = listOf("Priority", "Hydration", "Steps", "Fuel", "Checklist")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                studioTabs.forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        onClick = {
                            haptics.select()
                            selectedTab = tab
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) effectiveAccentColor else vc.surfaceField,
                        border = BorderStroke(
                            1.dp,
                            if (selected) Color.Transparent else vc.border
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("widget_studio_tab_${tab.lowercase()}")
                    ) {
                        Text(
                            text = tab,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) effectiveOnAccent else vc.foreground,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Live Interactive Widget Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(previewSurfaceBg)
                    .border(BorderStroke(1.2.dp, previewBorderColor), RoundedCornerShape(22.dp))
                    .padding(16.dp)
                    .testTag("widget_live_preview")
            ) {
                when (selectedTab) {
                    "Priority" -> {
                        val waterPct = ((todaysWaterLiters / waterTargetLiters.coerceAtLeast(0.5)) * 100.0)
                            .roundToInt().coerceIn(0, 100)
                        val stepsPct = ((stepLog.steps.toFloat() / stepTarget.coerceAtLeast(1).toFloat()) * 100f)
                            .toInt().coerceIn(0, 100)
                        val fuelPct = ((todaysCalories.toFloat() / calorieTarget.coerceAtLeast(1).toFloat()) * 100f)
                            .toInt().coerceIn(0, 100)
                        val orderedRows = when (customization.widgetTopPriority) {
                            AppCustomization.WIDGET_PRIORITY_STEPS -> listOf(
                                Triple("STEPS", "${numberFmt.format(stepLog.steps)} / ${numberFmt.format(stepTarget)} ($stepsPct%)", "+500"),
                                Triple("WATER", "${waterFormatted}L / ${waterTargetFormatted}L ($waterPct%)", "+250ml"),
                                Triple("FUEL", "${numberFmt.format(todaysCalories)} / ${numberFmt.format(calorieTarget)} kcal", "+ Meal")
                            )
                            AppCustomization.WIDGET_PRIORITY_FUEL -> listOf(
                                Triple("FUEL", "${numberFmt.format(todaysCalories)} / ${numberFmt.format(calorieTarget)} kcal ($fuelPct%)", "+ Meal"),
                                Triple("WATER", "${waterFormatted}L / ${waterTargetFormatted}L ($waterPct%)", "+250ml"),
                                Triple("STEPS", "${numberFmt.format(stepLog.steps)} / ${numberFmt.format(stepTarget)}", "+500")
                            )
                            else -> listOf(
                                Triple("WATER", "${waterFormatted}L / ${waterTargetFormatted}L ($waterPct%)", "+250ml"),
                                Triple("STEPS", "${numberFmt.format(stepLog.steps)} / ${numberFmt.format(stepTarget)} ($stepsPct%)", "+500"),
                                Triple("FUEL", "${numberFmt.format(todaysCalories)} / ${numberFmt.format(calorieTarget)} kcal", "+ Meal")
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = VeeryaWidgetStore.formatWidgetHeader(customization.widgetCustomLabel, "DAILY PRIORITY"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioPalette.TextMutedSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "2x1 · 4x1 · 4x2",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioPalette.TextMutedZinc
                                )
                            }
                            orderedRows.forEachIndexed { idx, (label, metric, actionLabel) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (idx == 0) effectiveAccentColor else StudioPalette.TextMutedSoft,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = metric,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ObsidianForeground,
                                            fontWeight = if (idx == 0) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (customization.widgetShowQuickActions) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (idx == 0) effectiveAccentColor else ObsidianForeground.copy(alpha = 0.12f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = actionLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (idx == 0) effectiveOnAccent else ObsidianForeground,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    "Hydration" -> {
                        val waterPct = ((todaysWaterLiters / waterTargetLiters.coerceAtLeast(0.5)) * 100.0)
                            .roundToInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = VeeryaWidgetStore.formatWidgetHeader(customization.widgetCustomLabel, "HYDRATION"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioPalette.TextMutedSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                PillBadge(text = "$waterPct%", accentColor = effectiveAccentColor)
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${waterFormatted}L",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ObsidianForeground,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "/ ${waterTargetFormatted}L",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioPalette.TextMutedSoft,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            if (customization.widgetShowProgressBar) {
                                LinearAccentProgress(
                                    progressFraction = (todaysWaterLiters / waterTargetLiters.coerceAtLeast(0.5)).toFloat(),
                                    color = effectiveAccentColor,
                                    height = 6.dp
                                )
                            }
                            if (customization.widgetShowQuickActions) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(effectiveAccentColor)
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("+250ml", style = MaterialTheme.typography.labelSmall, color = effectiveOnAccent, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(ObsidianForeground.copy(alpha = 0.12f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Open", style = MaterialTheme.typography.labelSmall, color = ObsidianForeground, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    "Steps" -> {
                        val pct = ((stepLog.steps.toFloat() / stepTarget.coerceAtLeast(1).toFloat()) * 100f)
                            .toInt().coerceIn(0, 100)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = VeeryaWidgetStore.formatWidgetHeader(customization.widgetCustomLabel, "STEPS"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioPalette.TextMutedSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                PillBadge(text = "$pct%", accentColor = effectiveAccentColor)
                            }
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = numberFmt.format(stepLog.steps),
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ObsidianForeground,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "/ ${numberFmt.format(stepTarget)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioPalette.TextMutedSoft,
                                    modifier = Modifier.padding(bottom = 3.dp)
                                )
                            }
                            if (customization.widgetShowProgressBar) {
                                LinearAccentProgress(
                                    progressFraction = stepLog.steps.toFloat() / stepTarget.coerceAtLeast(1).toFloat(),
                                    color = effectiveAccentColor,
                                    height = 6.dp
                                )
                            }
                            if (customization.widgetShowQuickActions) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(ObsidianForeground.copy(alpha = 0.12f))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("+500", style = MaterialTheme.typography.labelSmall, color = ObsidianForeground, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(effectiveAccentColor)
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Open", style = MaterialTheme.typography.labelSmall, color = effectiveOnAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    "Fuel" -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = VeeryaWidgetStore.formatWidgetHeader(customization.widgetCustomLabel, "FUEL & STEPS"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioPalette.TextMutedSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(todayKey, style = MaterialTheme.typography.labelSmall, color = StudioPalette.TextMutedZinc)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "${numberFmt.format(todaysCalories)} kcal",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ObsidianForeground,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "/ ${numberFmt.format(calorieTarget)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioPalette.TextMutedSoft
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = numberFmt.format(stepLog.steps),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = ObsidianForeground,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "steps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioPalette.TextMutedSoft
                                    )
                                }
                            }
                            if (customization.widgetShowMacros) {
                                Text(
                                    text = "P ${todaysProtein}g · C ${todaysCarbs}g · F ${todaysFats}g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioPalette.StageZincLight
                                )
                            }
                            if (customization.widgetShowQuickActions) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(effectiveAccentColor)
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("+ Meal", style = MaterialTheme.typography.labelSmall, color = effectiveOnAccent, fontWeight = FontWeight.Bold)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(ObsidianForeground.copy(alpha = 0.12f))
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("Steps", style = MaterialTheme.typography.labelSmall, color = ObsidianForeground, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        // Checklist & XP Widget Live Preview
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = VeeryaWidgetStore.formatWidgetHeader(customization.widgetCustomLabel, "CHECKLIST"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StudioPalette.TextMutedSoft,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (customization.widgetShowRankBadge) {
                                    PillBadge(text = "$rank · $todoXp XP", accentColor = effectiveAccentColor)
                                }
                            }

                            if (pendingTodos.isEmpty()) {
                                Text(
                                    text = "All tasks complete · Tap + Task to add",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = StudioPalette.TextMutedSoft
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    pendingTodos.take(3).forEach { task ->
                                        Text(
                                            text = "○  ${task.title}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ObsidianForeground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (todoRemindersEnabled) "Tap to done · 2h alerts" else "Tap to earn +25 XP",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StudioPalette.TextMutedSoft
                                )
                                if (customization.widgetShowQuickActions) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(effectiveAccentColor)
                                            .padding(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("+ Task", style = MaterialTheme.typography.labelSmall, color = effectiveOnAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 0. Top Priority Metric (drives Compact & Large Priority Hub ordering)
            Text("Priority Widget Focus", style = MaterialTheme.typography.labelMedium, color = vc.muted)
            Spacer(modifier = Modifier.height(6.dp))
            val priorityLabels = listOf("Hydration", "Steps", "Fuel")
            val selectedPriorityLabel = when (customization.widgetTopPriority) {
                AppCustomization.WIDGET_PRIORITY_STEPS -> "Steps"
                AppCustomization.WIDGET_PRIORITY_FUEL -> "Fuel"
                else -> "Hydration"
            }
            IosSegmentedControl(
                options = priorityLabels,
                selectedOption = selectedPriorityLabel,
                onSelect = { label ->
                    haptics.select()
                    val key = when (label) {
                        "Steps" -> AppCustomization.WIDGET_PRIORITY_STEPS
                        "Fuel" -> AppCustomization.WIDGET_PRIORITY_FUEL
                        else -> AppCustomization.WIDGET_PRIORITY_HYDRATION
                    }
                    onUpdateCustomization { it.copy(widgetTopPriority = key) }
                },
                testTagPrefix = "widget_priority_focus"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 1. Surface Style Selector (4 styles)
            Text("Surface", style = MaterialTheme.typography.labelMedium, color = vc.muted)
            Spacer(modifier = Modifier.height(6.dp))
            val surfaceLabels = listOf("Glass", "Obsidian", "Crimson", "Clear")
            val selectedSurfaceLabel = when (customization.widgetSurfaceStyle) {
                AppCustomization.WIDGET_SURFACE_OBSIDIAN -> "Obsidian"
                AppCustomization.WIDGET_SURFACE_CRIMSON -> "Crimson"
                AppCustomization.WIDGET_SURFACE_MINIMAL -> "Clear"
                else -> "Glass"
            }
            IosSegmentedControl(
                options = surfaceLabels,
                selectedOption = selectedSurfaceLabel,
                onSelect = { label ->
                    haptics.select()
                    val key = when (label) {
                        "Obsidian" -> AppCustomization.WIDGET_SURFACE_OBSIDIAN
                        "Crimson" -> AppCustomization.WIDGET_SURFACE_CRIMSON
                        "Clear" -> AppCustomization.WIDGET_SURFACE_MINIMAL
                        else -> AppCustomization.WIDGET_SURFACE_GLASS
                    }
                    onUpdateCustomization { it.copy(widgetSurfaceStyle = key) }
                },
                testTagPrefix = "widget_surface"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2. Widget Accent Color Swatches + Custom HEX
            Text("Widget Accent", style = MaterialTheme.typography.labelMedium, color = vc.muted)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                widgetAccentSwatches.forEach { swatch ->
                    val isSelected = customization.widgetAccentKey == swatch.key
                    val swatchFill = when (swatch.key) {
                        AppCustomization.WIDGET_ACCENT_MATCH_APP -> vc.accent
                        AppCustomization.ACCENT_CUSTOM -> parseHexColorOrNull(customization.widgetCustomHex) ?: vc.accent
                        else -> swatch.color ?: vc.accent
                    }
                    val checkTint = contrastOnAccent(swatchFill)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchFill)
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) ObsidianForeground else vc.border,
                                    shape = CircleShape
                                )
                                .clickable {
                                    haptics.select()
                                    onUpdateCustomization { it.copy(widgetAccentKey = swatch.key) }
                                }
                                .testTag("widget_accent_${swatch.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = swatch.label,
                                    tint = checkTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = swatch.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) vc.foreground else vc.muted
                        )
                    }
                }
            }

            if (customization.widgetAccentKey == AppCustomization.ACCENT_CUSTOM) {
                Spacer(modifier = Modifier.height(10.dp))
                StyledTextField(
                    value = hexDraft,
                    onValueChange = { raw ->
                        hexDraft = raw.take(7)
                        AppCustomization.normalizeHexOrNull(raw)?.let { normalized ->
                            onUpdateCustomization { it.copy(widgetCustomHex = normalized) }
                        }
                    },
                    label = "Widget HEX Color",
                    placeholder = "#E81C25",
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("widget_custom_hex_input")
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Background Opacity Slider
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Surface Opacity", style = MaterialTheme.typography.titleSmall, color = vc.foreground)
                Text(
                    text = "${(previewOpacity * 100f).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = effectiveAccentColor
                )
            }
            Slider(
                value = previewOpacity,
                onValueChange = { value ->
                    onUpdateCustomization { it.copy(widgetOpacity = value.coerceIn(0.45f, 1.0f)) }
                },
                valueRange = 0.45f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = effectiveAccentColor,
                    activeTrackColor = effectiveAccentColor,
                    inactiveTrackColor = vc.surfaceField
                ),
                modifier = Modifier.testTag("widget_opacity_slider")
            )

            // 4. Optional Custom Header Tag
            StyledTextField(
                value = customization.widgetCustomLabel,
                onValueChange = { raw ->
                    onUpdateCustomization { it.copy(widgetCustomLabel = raw.take(16)) }
                },
                label = "Custom Header Tag",
                placeholder = "e.g. YODDHA, DAILY (optional)",
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("widget_custom_label_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Modular Visibility Switches
            WidgetToggleRow(
                label = "Progress Bar",
                checked = customization.widgetShowProgressBar,
                accentColor = effectiveAccentColor,
                onAccentColor = effectiveOnAccent,
                testTag = "widget_toggle_progress",
                onCheckedChange = { enabled ->
                    haptics.select()
                    onUpdateCustomization { it.copy(widgetShowProgressBar = enabled) }
                }
            )
            WidgetToggleRow(
                label = "Macros",
                checked = customization.widgetShowMacros,
                accentColor = effectiveAccentColor,
                onAccentColor = effectiveOnAccent,
                testTag = "widget_toggle_macros",
                onCheckedChange = { enabled ->
                    haptics.select()
                    onUpdateCustomization { it.copy(widgetShowMacros = enabled) }
                }
            )
            WidgetToggleRow(
                label = "Rank & XP Badge",
                checked = customization.widgetShowRankBadge,
                accentColor = effectiveAccentColor,
                onAccentColor = effectiveOnAccent,
                testTag = "widget_toggle_rank",
                onCheckedChange = { enabled ->
                    haptics.select()
                    onUpdateCustomization { it.copy(widgetShowRankBadge = enabled) }
                }
            )
            WidgetToggleRow(
                label = "Quick Actions",
                checked = customization.widgetShowQuickActions,
                accentColor = effectiveAccentColor,
                onAccentColor = effectiveOnAccent,
                testTag = "widget_toggle_actions",
                onCheckedChange = { enabled ->
                    haptics.select()
                    onUpdateCustomization { it.copy(widgetShowQuickActions = enabled) }
                }
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 6. Primary Pin Button + Quick Pin Rows for all 5 Resizable Widgets
            PrimaryAccentButton(
                text = when (selectedTab) {
                    "Priority" -> "Pin Priority Hub Widget"
                    "Hydration" -> "Pin Hydration Widget"
                    "Steps" -> "Pin Steps Widget"
                    "Fuel" -> "Pin Fuel & Steps Widget"
                    else -> "Pin Checklist Widget"
                },
                icon = Icons.AutoMirrored.Filled.AddToHomeScreen,
                onClick = {
                    haptics.success()
                    when (selectedTab) {
                        "Priority" -> onPinPriorityWidget()
                        "Hydration" -> onPinHydrationWidget()
                        "Steps" -> onPinStepsWidget()
                        "Fuel" -> onPinFuelWidget()
                        else -> onPinChecklistWidget()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("settings_pin_selected_widget_button")
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickPinWidgetPill(
                    label = "Priority",
                    onClick = {
                        haptics.tap()
                        onPinPriorityWidget()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_pin_priority_widget_button")
                )
                QuickPinWidgetPill(
                    label = "Hydration",
                    onClick = {
                        haptics.tap()
                        onPinHydrationWidget()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_pin_hydration_widget_button")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickPinWidgetPill(
                    label = "Steps",
                    onClick = {
                        haptics.tap()
                        onPinStepsWidget()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_pin_steps_widget_button")
                )
                QuickPinWidgetPill(
                    label = "Fuel",
                    onClick = {
                        haptics.tap()
                        onPinFuelWidget()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_pin_fuel_widget_button")
                )
                QuickPinWidgetPill(
                    label = "Checklist",
                    onClick = {
                        haptics.tap()
                        onPinChecklistWidget()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_pin_checklist_widget_button")
                )
            }
        }
    }
}

@Composable
private fun WidgetToggleRow(
    label: String,
    checked: Boolean,
    accentColor: Color,
    onAccentColor: Color,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = vc.foreground)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = onAccentColor,
                checkedTrackColor = accentColor,
                uncheckedThumbColor = ObsidianForeground,
                uncheckedTrackColor = vc.surfaceField,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun QuickPinWidgetPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = vc.glassTop,
        border = BorderStroke(1.dp, vc.border),
        modifier = modifier.minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.AddToHomeScreen,
                contentDescription = "Pin $label widget",
                tint = vc.accent,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = vc.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

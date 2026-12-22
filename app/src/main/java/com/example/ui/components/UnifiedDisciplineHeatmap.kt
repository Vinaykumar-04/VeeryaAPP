package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DailyDisciplineDay
import com.example.domain.UnifiedHeatmapAggregator
import com.example.ui.theme.VeeryaTheme

/**
 * Unified 3-in-1 Contribution Heatmap across Train + Fuel + Charya.
 * - 0%       -> Muted empty tile
 * - 1-33%    -> 30% alpha of active accentColor
 * - 34-67%   -> 65% alpha of active accentColor
 * - 100%     -> Full-saturation accentColor + crisp radial outer glow
 *
 * Tap any tile to reveal a Theme-Reactive Day Breakdown VeeryaDataTable.
 */
@Composable
fun UnifiedDisciplineHeatmap(
    days: List<DailyDisciplineDay>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    title: String = "UNIFIED 3-IN-1 DISCIPLINE",
    testTag: String = "unified_discipline_heatmap"
) {
    val vc = VeeryaTheme.colors
    val cardBg = if (vc.isDark) com.example.ui.theme.StudioPalette.StageSurface else vc.surfaceGlass
    val hairline = vc.hairline
    val emptyTileColor = if (vc.isDark) com.example.ui.theme.StudioPalette.StageSlateEmpty else com.example.ui.theme.StudioPalette.StageLightBottom
    val accentGlow = remember(vc.accent, vc.onMedia) { lerp(vc.accent, vc.onMedia, 0.34f) }

    val visibleDays = remember(days, compact) {
        if (compact) days.takeLast(84) else days // 12 weeks compact on Home, 17 weeks (~4 months) full on Charya
    }
    val weeks = remember(visibleDays) { visibleDays.chunked(7) }
    val streak = remember(days) { UnifiedHeatmapAggregator.activeDisciplineStreak(days) }
    val fullGlowCount = remember(visibleDays) { visibleDays.count { it.isFullGlow } }

    var selectedDay by remember(visibleDays) { mutableStateOf<DailyDisciplineDay?>(null) }
    val scrollState = rememberScrollState()

    LaunchedEffect(weeks.size) {
        // Auto-scroll to the most recent week on the right edge
        scrollState.scrollTo(scrollState.maxValue)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .background(cardBg)
            .border(1.dp, hairline, RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        // Header row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = vc.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Train · Fuel · Charya",
                    color = vc.foreground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                HeatmapStatBadge(
                    label = "STREAK",
                    value = "${streak}d",
                    accent = vc.accent,
                    isDark = vc.isDark
                )
                HeatmapStatBadge(
                    label = "100% DAYS",
                    value = "$fullGlowCount",
                    accent = vc.accent,
                    isDark = vc.isDark
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Scrollable 7-row contribution matrix
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            weeks.forEach { weekDays ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    weekDays.forEach { day ->
                        val isSelected = selectedDay?.dateKey == day.dateKey
                        HeatmapTile(
                            day = day,
                            isSelected = isSelected,
                            emptyColor = emptyTileColor,
                            accent = vc.accent,
                            accentGlow = accentGlow,
                            isDark = vc.isDark,
                            tileSizeDp = if (compact) 14 else 16,
                            onClick = {
                                selectedDay = if (isSelected) null else day
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Legend & Tap Hint
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (selectedDay != null) "Tap tile again to close" else "Tap any day for 3-pillar breakdown",
                color = vc.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("0%", color = vc.muted, fontSize = 9.5.sp)
                LegendDot(emptyTileColor)
                LegendDot(vc.accent.copy(alpha = 0.30f))
                LegendDot(vc.accent.copy(alpha = 0.65f))
                LegendDot(vc.accent, glow = true)
                Text("100%", color = vc.accent, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Theme-Reactive Day Breakdown Table when a tile is tapped
        AnimatedVisibility(
            visible = selectedDay != null,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            selectedDay?.let { day ->
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${day.displayDate}${if (day.isToday) " · TODAY" else ""}${if (day.isRestDay) " · REST DAY" else ""}",
                            color = vc.foreground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${day.completionPercent}% DISCIPLINE",
                            color = if (day.isFullGlow) vc.accent else vc.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    VeeryaDataTable(
                        columns = listOf(
                            VeeryaTableColumn("Pillar", weight = 1.0f),
                            VeeryaTableColumn("Logged", weight = 1.55f),
                            VeeryaTableColumn("Status", weight = 0.85f, alignment = TextAlign.End)
                        ),
                        rows = listOf(
                            VeeryaTableRowData(
                                id = "train",
                                isHighlighted = day.trainDone,
                                cells = listOf(
                                    VeeryaTableCell("Train", isPrimary = true),
                                    VeeryaTableCell(
                                        text = when {
                                            day.trainDone -> "${day.workoutSets} sets · ${day.caloriesBurnedLabel}"
                                            day.isRestDay -> "Scheduled Recovery"
                                            else -> "No workout logged"
                                        }
                                    ),
                                    VeeryaTableCell(
                                        text = "",
                                        badgeText = when {
                                            day.trainDone -> "DONE"
                                            day.isRestDay -> "REST"
                                            else -> "MISS"
                                        },
                                        badgeIsAccent = day.trainDone
                                    )
                                )
                            ),
                            VeeryaTableRowData(
                                id = "fuel",
                                isHighlighted = day.fuelDone,
                                cells = listOf(
                                    VeeryaTableCell("Fuel", isPrimary = true),
                                    VeeryaTableCell(
                                        text = "${day.proteinGrams}g / ${day.proteinTargetGrams}g P",
                                        subtext = "${day.caloriesConsumed} / ${day.calorieTarget} kcal"
                                    ),
                                    VeeryaTableCell(
                                        text = "",
                                        badgeText = if (day.fuelDone) "HIT" else "OPEN",
                                        badgeIsAccent = day.fuelDone
                                    )
                                )
                            ),
                            VeeryaTableRowData(
                                id = "charya",
                                isHighlighted = day.charyaDone,
                                cells = listOf(
                                    VeeryaTableCell("Charya", isPrimary = true),
                                    VeeryaTableCell(
                                        text = "${day.habitsDone} / ${day.habitsScheduled} habits"
                                    ),
                                    VeeryaTableCell(
                                        text = "",
                                        badgeText = if (day.charyaDone) "DONE" else "OPEN",
                                        badgeIsAccent = day.charyaDone
                                    )
                                )
                            )
                        ),
                        testTag = "heatmap_day_breakdown_table"
                    )
                }
            }
        }
    }
}

@Composable
private fun HeatmapTile(
    day: DailyDisciplineDay,
    isSelected: Boolean,
    emptyColor: Color,
    accent: Color,
    accentGlow: Color,
    isDark: Boolean,
    tileSizeDp: Int,
    onClick: () -> Unit
) {
    val fillColor = when {
        day.completionFraction <= 0.01f -> emptyColor
        day.completionFraction <= 0.34f -> accent.copy(alpha = 0.30f)
        day.completionFraction < 0.99f -> accent.copy(alpha = 0.65f)
        else -> accent
    }

    Box(
        modifier = Modifier
            .size((tileSizeDp + 2).dp)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size((tileSizeDp + 2).dp)) {
            val inset = 1.dp.toPx()
            val w = size.width - inset * 2f
            val h = size.height - inset * 2f
            val radius = CornerRadius(3.5.dp.toPx(), 3.5.dp.toPx())

            // Full 100% discipline outer radial glow
            if (day.isFullGlow) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = if (isDark) 0.52f else 0.38f),
                            accent.copy(alpha = 0f)
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.78f
                    ),
                    radius = size.maxDimension * 0.78f,
                    center = Offset(size.width / 2f, size.height / 2f)
                )
            }

            drawRoundRect(
                color = fillColor,
                topLeft = Offset(inset, inset),
                size = Size(w, h),
                cornerRadius = radius
            )

            if (day.isFullGlow) {
                drawRoundRect(
                    color = accentGlow.copy(alpha = 0.45f),
                    topLeft = Offset(inset, inset),
                    size = Size(w, h),
                    cornerRadius = radius,
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            if (isSelected || day.isToday) {
                drawRoundRect(
                    color = if (isSelected) (if (isDark) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextDark) else accentGlow,
                    topLeft = Offset(inset, inset),
                    size = Size(w, h),
                    cornerRadius = radius,
                    style = Stroke(width = if (isSelected) 1.6.dp.toPx() else 1.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun HeatmapStatBadge(
    label: String,
    value: String,
    accent: Color,
    isDark: Boolean
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(accent.copy(alpha = if (isDark) 0.14f else 0.09f))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = label,
            color = if (isDark) com.example.ui.theme.StudioPalette.TextMutedBright else com.example.ui.theme.StudioPalette.TextMutedDark,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp
        )
    }
}

@Composable
private fun LegendDot(color: Color, glow: Boolean = false) {
    Box(
        modifier = Modifier
            .size(9.dp)
            .clip(RoundedCornerShape(2.5.dp))
            .background(color)
            .then(
                if (glow) Modifier.border(0.8.dp, VeeryaTheme.colors.onMedia.copy(alpha = 0.55f), RoundedCornerShape(2.5.dp))
                else Modifier
            )
    )
}

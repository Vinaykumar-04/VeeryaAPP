package com.example.ui.train

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ProgressionEngine
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaColors
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Computed symmetric barbell loading breakdown.
 */
data class BarbellPlateCalculation(
    val perSide: List<Pair<Double, Int>>,
    val barWeightDisplay: Double,
    val perSideWeightDisplay: Double,
    val totalLoadedDisplay: Double,
    val remainderDisplay: Double
) {
    val totalPlateCount: Int get() = perSide.sumOf { it.second } * 2
    val totalPlatesWeightDisplay: Double get() = perSideWeightDisplay * 2.0
    val isExactMatch: Boolean get() = remainderDisplay <= 0.05
}

/**
 * Default available plate denominations for a unit ("kg" or "lbs").
 */
fun defaultPlateSizesForUnit(isLbs: Boolean): List<Double> =
    if (isLbs) listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
    else listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)

/**
 * Default Olympic bar weight for a unit ("kg" or "lbs").
 */
fun defaultBarWeightForUnit(isLbs: Boolean): Double = if (isLbs) 45.0 else 20.0

/**
 * Greedy symmetric per-side plate breakdown calculator.
 */
fun calculateBarbellPlates(
    targetWeightDisplay: Double,
    barWeightDisplay: Double,
    availablePlates: List<Double>
): BarbellPlateCalculation {
    val sortedPlates = availablePlates.filter { it > 0.0 }.sortedDescending()
    val loadTotal = (targetWeightDisplay - barWeightDisplay).coerceAtLeast(0.0)
    var perSideLeft = loadTotal / 2.0
    val counts = mutableListOf<Pair<Double, Int>>()

    for (plate in sortedPlates) {
        val qty = ((perSideLeft + 0.0005) / plate).toInt()
        if (qty > 0) {
            counts.add(plate to qty)
            perSideLeft -= qty * plate
        }
    }
    val perSideAchieved = counts.sumOf { (p, c) -> p * c }
    val achieved = barWeightDisplay + perSideAchieved * 2.0
    val remainder = (targetWeightDisplay - achieved).coerceAtLeast(0.0)
    return BarbellPlateCalculation(
        perSide = counts,
        barWeightDisplay = barWeightDisplay,
        perSideWeightDisplay = perSideAchieved,
        totalLoadedDisplay = achieved,
        remainderDisplay = remainder
    )
}

/**
 * Formats plate and bar weights without trailing decimal zeroes.
 */
fun formatPlateNum(v: Double): String =
    if (abs(v - v.roundToInt()) < 0.02) v.roundToInt().toString()
    else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')

/**
 * IPF-inspired color mapping strictly using VeeryaTheme.colors semantic tokens.
 */
fun plateColorFor(plate: Double, isLbs: Boolean, vc: VeeryaColors): Color = when {
    isLbs -> when {
        plate >= 45.0 -> vc.blue
        plate >= 35.0 -> vc.amber
        plate >= 25.0 -> vc.green
        plate >= 10.0 -> vc.foreground
        plate >= 5.0 -> vc.orange
        else -> vc.muted
    }
    else -> when {
        plate >= 25.0 -> vc.red
        plate >= 20.0 -> vc.blue
        plate >= 15.0 -> vc.amber
        plate >= 10.0 -> vc.green
        plate >= 5.0 -> vc.foreground
        plate >= 2.5 -> vc.orange
        else -> vc.muted
    }
}

private fun plateTextColorFor(plate: Double, isLbs: Boolean, vc: VeeryaColors): Color = when {
    isLbs -> when {
        plate >= 10.0 && plate < 25.0 -> vc.background
        plate >= 25.0 -> vc.onAccent
        else -> vc.onBrightSemantic
    }
    else -> when {
        plate >= 5.0 && plate < 10.0 -> vc.background
        plate >= 10.0 -> vc.onAccent
        else -> vc.onBrightSemantic
    }
}

private fun plateHeightFractionFor(plate: Double, isLbs: Boolean): Float = when {
    isLbs -> when {
        plate >= 45.0 -> 0.96f
        plate >= 35.0 -> 0.84f
        plate >= 25.0 -> 0.72f
        plate >= 10.0 -> 0.56f
        plate >= 5.0 -> 0.44f
        else -> 0.34f
    }
    else -> when {
        plate >= 25.0 -> 0.98f
        plate >= 20.0 -> 0.90f
        plate >= 15.0 -> 0.78f
        plate >= 10.0 -> 0.65f
        plate >= 5.0 -> 0.50f
        plate >= 2.5 -> 0.40f
        else -> 0.32f
    }
}

private fun plateThicknessWeightFor(plate: Double, isLbs: Boolean): Float = when {
    isLbs -> when {
        plate >= 45.0 -> 1.35f
        plate >= 35.0 -> 1.20f
        plate >= 25.0 -> 1.05f
        plate >= 10.0 -> 0.82f
        plate >= 5.0 -> 0.68f
        else -> 0.56f
    }
    else -> when {
        plate >= 25.0 -> 1.40f
        plate >= 20.0 -> 1.25f
        plate >= 15.0 -> 1.10f
        plate >= 10.0 -> 0.94f
        plate >= 5.0 -> 0.78f
        plate >= 2.5 -> 0.64f
        else -> 0.54f
    }
}

/**
 * Interactive Barbell Plate Calculator bottom sheet for Active Session.
 * Features a full symmetric loaded barbell graphic, live load equation,
 * tap-to-highlight ordered plate distribution breakdown, and toggleable plate inventory.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlateCalculatorSheet(
    initialWeightKg: Double,
    weightUnit: String,
    onApplyWeightKg: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isLbs = weightUnit.equals("lbs", ignoreCase = true)
    val unitLabel = if (isLbs) "lbs" else "kg"

    val barOptions = remember(isLbs) {
        if (isLbs) listOf(45.0, 35.0) else listOf(20.0, 15.0)
    }
    val allPlateSizes = remember(isLbs) { defaultPlateSizesForUnit(isLbs) }
    val stepDisplay = if (isLbs) 5.0 else 2.5
    val bigJumpDisplay = if (isLbs) 10.0 else 5.0
    val plateJumpDisplay = if (isLbs) 45.0 else 20.0
    val maxWeightDisplay = if (isLbs) 995.0 else 450.0

    var barWeight by remember(isLbs) { mutableDoubleStateOf(barOptions.first()) }
    var targetDisplay by remember(initialWeightKg, isLbs) {
        val raw = ProgressionEngine.kgToDisplayWeight(initialWeightKg, weightUnit)
        mutableDoubleStateOf(raw.coerceAtLeast(barOptions.first()))
    }
    var disabledPlates by remember(isLbs) { mutableStateOf(emptySet<Double>()) }
    var highlightedPlate by remember(isLbs) { mutableStateOf<Double?>(null) }

    val enabledPlates = remember(allPlateSizes, disabledPlates) {
        allPlateSizes.filterNot { it in disabledPlates }
    }

    val calc = remember(targetDisplay, barWeight, enabledPlates) {
        calculateBarbellPlates(targetDisplay, barWeight, enabledPlates)
    }

    val activeHighlight = highlightedPlate?.takeIf { sel -> calc.perSide.any { abs(it.first - sel) < 0.01 } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = vc.surfaceElevated,
        contentColor = vc.foreground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Header + Bar Weight Segmented Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Plate Calculator",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = vc.foreground
                    )
                    Text(
                        text = "${formatPlateNum(barWeight)} $unitLabel Olympic bar · symmetric load",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(vc.surfaceField)
                        .border(1.dp, vc.border, RoundedCornerShape(999.dp))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    barOptions.forEach { b ->
                        val active = abs(barWeight - b) < 0.01
                        Surface(
                            onClick = {
                                haptics.select()
                                barWeight = b
                                if (targetDisplay < b) targetDisplay = b
                            },
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) vc.accent else Color.Transparent,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("plate_calc_bar_option_${formatPlateNum(b)}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${formatPlateNum(b)}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) vc.onAccent else vc.muted
                                )
                            }
                        }
                    }
                }
            }

            // 2. Full Symmetric Barbell Loading Graphic
            BarbellVisualCard(
                calc = calc,
                isLbs = isLbs,
                unitLabel = unitLabel,
                highlightedPlate = activeHighlight,
                onTapBarbell = {
                    if (highlightedPlate != null) {
                        haptics.tap()
                        highlightedPlate = null
                    }
                }
            )

            // 3. Target Weight Stepper + Smart Quick-Jump Presets
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(vc.surfaceField)
                        .border(1.dp, vc.border, RoundedCornerShape(18.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        onClick = {
                            haptics.sliderStep(0.3f)
                            targetDisplay = (targetDisplay - stepDisplay).coerceAtLeast(barWeight)
                        },
                        shape = CircleShape,
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("plate_calc_decrement_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease weight", tint = vc.foreground)
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${formatPlateNum(targetDisplay)} $unitLabel",
                            fontFamily = PlusJakartaSansFontFamily,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFeatureSettings = "tnum"),
                            color = vc.foreground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (calc.isExactMatch) Icons.Rounded.CheckCircle else Icons.Rounded.Info,
                                contentDescription = if (calc.isExactMatch) "Exact plate match" else "Closest achievable load",
                                tint = if (calc.isExactMatch) vc.green else vc.amber,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (calc.isExactMatch) {
                                    "Exact match · ${calc.totalPlateCount} plate${if (calc.totalPlateCount == 1) "" else "s"}"
                                } else {
                                    "Closest: ${formatPlateNum(calc.totalLoadedDisplay)} $unitLabel (−${formatPlateNum(calc.remainderDisplay)})"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (calc.isExactMatch) vc.green else vc.amber
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.sliderStep(0.7f)
                            targetDisplay = (targetDisplay + stepDisplay).coerceAtMost(maxWeightDisplay)
                        },
                        shape = CircleShape,
                        color = vc.surfaceElevated,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("plate_calc_increment_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase weight", tint = vc.foreground)
                        }
                    }
                }

                // Quick Jump Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuickJumpChip(
                        label = "Bar",
                        isActive = abs(targetDisplay - barWeight) < 0.01,
                        onClick = {
                            haptics.tap()
                            targetDisplay = barWeight
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("plate_calc_empty_bar_button")
                    )
                    QuickJumpChip(
                        label = "−${formatPlateNum(bigJumpDisplay)}",
                        isActive = false,
                        onClick = {
                            haptics.sliderStep(0.25f)
                            targetDisplay = (targetDisplay - bigJumpDisplay).coerceAtLeast(barWeight)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickJumpChip(
                        label = "+${formatPlateNum(bigJumpDisplay)}",
                        isActive = false,
                        onClick = {
                            haptics.sliderStep(0.75f)
                            targetDisplay = (targetDisplay + bigJumpDisplay).coerceAtMost(maxWeightDisplay)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    QuickJumpChip(
                        label = "+${formatPlateNum(plateJumpDisplay)}",
                        isActive = false,
                        onClick = {
                            haptics.sliderStep(0.95f)
                            targetDisplay = (targetDisplay + plateJumpDisplay).coerceAtMost(maxWeightDisplay)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Load Equation Summary Strip (Bar + Per Side x 2 = Total)
            LoadEquationStrip(
                calc = calc,
                unitLabel = unitLabel
            )

            // 5. Ordered Plate Distribution Breakdown (Inside → Outside)
            PlateDistributionBreakdownCard(
                calc = calc,
                isLbs = isLbs,
                unitLabel = unitLabel,
                highlightedPlate = activeHighlight,
                onSelectPlate = { plate ->
                    haptics.select()
                    highlightedPlate = if (activeHighlight != null && abs(activeHighlight - plate) < 0.01) null else plate
                }
            )

            // 6. Toggleable Gym Plate Inventory Chips
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "AVAILABLE PLATES",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = vc.muted
                    )
                    if (disabledPlates.isNotEmpty()) {
                        Text(
                            text = "Use all",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = vc.accent,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    haptics.tap()
                                    disabledPlates = emptySet()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allPlateSizes.forEach { size ->
                        val enabled = size !in disabledPlates
                        val swatchColor = plateColorFor(size, isLbs, vc)
                        Surface(
                            onClick = {
                                haptics.select()
                                disabledPlates = if (enabled) {
                                    if (enabledPlates.size > 1) disabledPlates + size else disabledPlates
                                } else {
                                    disabledPlates - size
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (enabled) swatchColor.copy(alpha = 0.14f) else vc.surfaceField,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (enabled) swatchColor.copy(alpha = 0.50f) else vc.border
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("plate_calc_inventory_${formatPlateNum(size)}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (enabled) swatchColor else vc.muted.copy(alpha = 0.35f))
                                )
                                Text(
                                    text = formatPlateNum(size),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (enabled) vc.foreground else vc.muted.copy(alpha = 0.55f),
                                    textDecoration = if (enabled) TextDecoration.None else TextDecoration.LineThrough
                                )
                            }
                        }
                    }
                }
            }

            // 7. Primary Apply CTA
            PrimaryAccentButton(
                text = "Apply ${formatPlateNum(calc.totalLoadedDisplay)} $unitLabel",
                icon = Icons.Rounded.Check,
                onClick = {
                    haptics.success()
                    val kg = ProgressionEngine.displayWeightToKg(calc.totalLoadedDisplay, weightUnit)
                    onApplyWeightKg(kg)
                    onDismiss()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plate_calc_apply_button")
            )
        }
    }
}

@Composable
private fun BarbellVisualCard(
    calc: BarbellPlateCalculation,
    isLbs: Boolean,
    unitLabel: String,
    highlightedPlate: Double?,
    onTapBarbell: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val textMeasurer = rememberTextMeasurer()
    val expandedPlates = remember(calc.perSide) {
        calc.perSide.flatMap { (plate, qty) -> List(qty) { plate } }.take(12)
    }

    val summaryDescription = remember(calc, unitLabel) {
        if (calc.perSide.isEmpty()) {
            "Empty ${formatPlateNum(calc.barWeightDisplay)} $unitLabel barbell"
        } else {
            val sideText = calc.perSide.joinToString(", ") { (p, q) -> "$q times ${formatPlateNum(p)}" }
            "Symmetric barbell loaded to ${formatPlateNum(calc.totalLoadedDisplay)} $unitLabel with $sideText per side"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(vc.background)
            .border(1.dp, vc.border, RoundedCornerShape(20.dp))
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(vc.accent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.42f),
                        radius = size.width * 0.55f
                    ),
                    radius = size.width * 0.55f,
                    center = Offset(size.width * 0.5f, size.height * 0.42f)
                )
            }
            .clickable(enabled = highlightedPlate != null, onClick = onTapBarbell)
            .padding(horizontal = 12.dp, vertical = 12.dp)
            .semantics { contentDescription = summaryDescription }
            .testTag("plate_calc_barbell_graphic"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Symmetric Left + Center Knurled Shaft + Right Canvas
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp)
        ) {
            val w = size.width
            val h = size.height
            val centerY = h * 0.50f
            val centerX = w * 0.50f

            // Core geometric proportions adapting smoothly to any screen width
            val gripHalfWidth = (w * 0.16f).coerceAtLeast(36.dp.toPx())
            val collarWidth = 8.dp.toPx()
            val collarHeight = 26.dp.toPx()
            val shaftHeight = 7.dp.toPx()
            val sleeveHeight = 13.dp.toPx()
            val endCapPad = 8.dp.toPx()
            val innerSleeveGap = 3.dp.toPx()
            val maxPlateHeight = h * 0.88f

            val leftCollarRight = centerX - gripHalfWidth
            val leftCollarLeft = leftCollarRight - collarWidth
            val rightCollarLeft = centerX + gripHalfWidth
            val rightCollarRight = rightCollarLeft + collarWidth

            // 1. Outer Loading Sleeves (steel gradient)
            val sleeveBrush = Brush.verticalGradient(
                colors = listOf(
                    vc.mannequinCapsuleTop,
                    vc.foreground.copy(alpha = 0.28f),
                    vc.mannequinCapsuleBottom
                ),
                startY = centerY - sleeveHeight / 2f,
                endY = centerY + sleeveHeight / 2f
            )
            // Left sleeve
            drawRoundRect(
                brush = sleeveBrush,
                topLeft = Offset(endCapPad, centerY - sleeveHeight / 2f),
                size = Size(leftCollarLeft - endCapPad, sleeveHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
            // Right sleeve
            drawRoundRect(
                brush = sleeveBrush,
                topLeft = Offset(rightCollarRight, centerY - sleeveHeight / 2f),
                size = Size(w - endCapPad - rightCollarRight, sleeveHeight),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )

            // 2. Center Knurled Grip Shaft
            val shaftBrush = Brush.verticalGradient(
                colors = listOf(
                    vc.muted.copy(alpha = 0.60f),
                    vc.foreground.copy(alpha = 0.42f),
                    vc.muted.copy(alpha = 0.40f)
                ),
                startY = centerY - shaftHeight / 2f,
                endY = centerY + shaftHeight / 2f
            )
            drawRect(
                brush = shaftBrush,
                topLeft = Offset(leftCollarRight, centerY - shaftHeight / 2f),
                size = Size(gripHalfWidth * 2f, shaftHeight)
            )

            // Subtle knurling hatch marks across grip zones
            val knurlColor = vc.background.copy(alpha = 0.42f)
            val knurlStep = 4.dp.toPx()
            val zoneWidth = gripHalfWidth * 0.62f
            var xOff = 10.dp.toPx()
            while (xOff < zoneWidth) {
                // Left grip knurl
                drawLine(
                    color = knurlColor,
                    start = Offset(centerX - xOff, centerY - shaftHeight * 0.42f),
                    end = Offset(centerX - xOff + 1.5.dp.toPx(), centerY + shaftHeight * 0.42f),
                    strokeWidth = 1.dp.toPx()
                )
                // Right grip knurl
                drawLine(
                    color = knurlColor,
                    start = Offset(centerX + xOff, centerY - shaftHeight * 0.42f),
                    end = Offset(centerX + xOff - 1.5.dp.toPx(), centerY + shaftHeight * 0.42f),
                    strokeWidth = 1.dp.toPx()
                )
                xOff += knurlStep
            }
            // Center knurl alignment band
            drawLine(
                color = vc.accent.copy(alpha = 0.72f),
                start = Offset(centerX, centerY - shaftHeight * 0.65f),
                end = Offset(centerX, centerY + shaftHeight * 0.65f),
                strokeWidth = 1.8.dp.toPx()
            )

            // 3. Machined Inner Collar Stops (left & right)
            val collarBrush = Brush.verticalGradient(
                colors = listOf(
                    vc.foreground.copy(alpha = 0.55f),
                    vc.muted.copy(alpha = 0.55f),
                    vc.mannequinCapsuleBottom
                ),
                startY = centerY - collarHeight / 2f,
                endY = centerY + collarHeight / 2f
            )
            listOf(leftCollarLeft, rightCollarLeft).forEach { cx ->
                drawRoundRect(
                    brush = collarBrush,
                    topLeft = Offset(cx, centerY - collarHeight / 2f),
                    size = Size(collarWidth, collarHeight),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
                )
                drawRoundRect(
                    color = vc.border,
                    topLeft = Offset(cx, centerY - collarHeight / 2f),
                    size = Size(collarWidth, collarHeight),
                    cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
                    style = Stroke(width = 0.8.dp.toPx())
                )
            }

            // 4. Symmetric Loaded Bumper Plates (heaviest closest to collar, lightest outer)
            if (expandedPlates.isNotEmpty()) {
                val clipSpace = 11.dp.toPx()
                val usableSleeveWidth = (leftCollarLeft - endCapPad - innerSleeveGap - clipSpace).coerceAtLeast(24.dp.toPx())
                val gapPx = 2.dp.toPx()
                val weights = expandedPlates.map { plateThicknessWeightFor(it, isLbs) }
                val totalGap = gapPx * (expandedPlates.size - 1).coerceAtLeast(0)
                val baseUnitWidth = 16.dp.toPx()
                val rawStackWidth = weights.sum() * baseUnitWidth + totalGap
                val scaleFactor = if (rawStackWidth > usableSleeveWidth) {
                    (usableSleeveWidth - totalGap).coerceAtLeast(8f) / (weights.sum() * baseUnitWidth)
                } else {
                    1f
                }

                var leftCursor = leftCollarLeft - innerSleeveGap
                var rightCursor = rightCollarRight + innerSleeveGap

                expandedPlates.forEachIndexed { idx, plate ->
                    val pw = (weights[idx] * baseUnitWidth * scaleFactor).coerceAtLeast(5.dp.toPx())
                    val ph = maxPlateHeight * plateHeightFractionFor(plate, isLbs)
                    val baseColor = plateColorFor(plate, isLbs, vc)
                    val isDimmed = highlightedPlate != null && abs(highlightedPlate - plate) >= 0.01
                    val isFocused = highlightedPlate != null && abs(highlightedPlate - plate) < 0.01
                    val alpha = if (isDimmed) 0.25f else 1f
                    val drawColor = baseColor.copy(alpha = alpha)
                    val topY = centerY - ph / 2f
                    val corner = CornerRadius(min(4.dp.toPx(), pw * 0.35f), min(4.dp.toPx(), pw * 0.35f))

                    val leftPlateX = leftCursor - pw
                    val rightPlateX = rightCursor

                    listOf(leftPlateX, rightPlateX).forEach { px ->
                        if (isFocused) {
                            drawRoundRect(
                                color = baseColor.copy(alpha = 0.32f),
                                topLeft = Offset(px - 2.dp.toPx(), topY - 2.dp.toPx()),
                                size = Size(pw + 4.dp.toPx(), ph + 4.dp.toPx()),
                                cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                            )
                        }
                        // Plate body with subtle beveled lighting gradient
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    drawColor.copy(alpha = alpha * 0.82f),
                                    drawColor,
                                    drawColor.copy(alpha = alpha * 0.72f)
                                ),
                                startX = px,
                                endX = px + pw
                            ),
                            topLeft = Offset(px, topY),
                            size = Size(pw, ph),
                            cornerRadius = corner
                        )
                        // Center glossy rim highlight
                        drawLine(
                            color = vc.glassSpecular.copy(alpha = alpha * 0.38f),
                            start = Offset(px + pw * 0.25f, topY + 3.dp.toPx()),
                            end = Offset(px + pw * 0.25f, topY + ph - 3.dp.toPx()),
                            strokeWidth = 1.dp.toPx()
                        )
                        // Crisp dark edge contour
                        drawRoundRect(
                            color = if (isFocused) vc.foreground.copy(alpha = 0.85f) else vc.background.copy(alpha = 0.45f),
                            topLeft = Offset(px, topY),
                            size = Size(pw, ph),
                            cornerRadius = corner,
                            style = Stroke(width = if (isFocused) 1.5.dp.toPx() else 0.8.dp.toPx())
                        )

                        // Stamped weight numeral inside wide enough plates
                        if (pw >= 12.dp.toPx() && ph >= 32.dp.toPx() && !isDimmed) {
                            val labelStr = formatPlateNum(plate)
                            val txtStyle = TextStyle(
                                fontFamily = PlusJakartaSansFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = if (pw >= 17.dp.toPx()) 9.sp else 7.5.sp,
                                color = plateTextColorFor(plate, isLbs, vc)
                            )
                            val measured = textMeasurer.measure(labelStr, txtStyle)
                            if (measured.size.width <= ph - 6.dp.toPx()) {
                                rotate(degrees = -90f, pivot = Offset(px + pw / 2f, centerY)) {
                                    drawText(
                                        textLayoutResult = measured,
                                        topLeft = Offset(
                                            px + pw / 2f - measured.size.width / 2f,
                                            centerY - measured.size.height / 2f
                                        )
                                    )
                                }
                            } else {
                                drawText(
                                    textLayoutResult = measured,
                                    topLeft = Offset(
                                        px + pw / 2f - measured.size.width / 2f,
                                        centerY - measured.size.height / 2f
                                    )
                                )
                            }
                        }
                    }

                    leftCursor = leftPlateX - gapPx
                    rightCursor = rightPlateX + pw + gapPx
                }

                // 5. Locking Spring Collar Clips seated outside each stack
                val clipW = 5.5.dp.toPx()
                val clipH = 22.dp.toPx()
                val leftClipX = (leftCursor + gapPx - clipW - 1.5.dp.toPx()).coerceAtLeast(endCapPad * 0.5f)
                val rightClipX = (rightCursor - gapPx + 1.5.dp.toPx()).coerceAtMost(w - endCapPad * 0.5f - clipW)
                listOf(leftClipX, rightClipX).forEach { clx ->
                    drawRoundRect(
                        color = vc.accent,
                        topLeft = Offset(clx, centerY - clipH / 2f),
                        size = Size(clipW, clipH),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                    )
                    // Little tension ear handle on clip
                    drawRect(
                        color = vc.accent.copy(alpha = 0.85f),
                        topLeft = Offset(clx + clipW * 0.25f, centerY - clipH / 2f - 4.dp.toPx()),
                        size = Size(clipW * 0.5f, 4.dp.toPx())
                    )
                }
            }
        }

        // 3-Column Balanced Callout Footer (Left Sleeve · Bar · Right Sleeve)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(vc.surfaceElevated)
                .border(1.dp, vc.border, RoundedCornerShape(12.dp))
                .padding(vertical = 8.dp, horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarbellCalloutCell(
                label = "LEFT SIDE",
                value = "${formatPlateNum(calc.perSideWeightDisplay)} $unitLabel",
                valueColor = if (calc.perSide.isEmpty()) vc.muted else vc.accent,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(vc.border)
            )
            BarbellCalloutCell(
                label = "BAR",
                value = "${formatPlateNum(calc.barWeightDisplay)} $unitLabel",
                valueColor = vc.foreground,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(22.dp)
                    .background(vc.border)
            )
            BarbellCalloutCell(
                label = "RIGHT SIDE",
                value = "${formatPlateNum(calc.perSideWeightDisplay)} $unitLabel",
                valueColor = if (calc.perSide.isEmpty()) vc.muted else vc.accent,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BarbellCalloutCell(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.8.sp,
            color = vc.muted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun QuickJumpChip(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) vc.accentSoft else vc.surfaceField,
        border = BorderStroke(1.dp, if (isActive) vc.accent.copy(alpha = 0.5f) else vc.border),
        modifier = modifier.height(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (isActive) vc.accent else vc.foreground
            )
        }
    }
}

@Composable
private fun LoadEquationStrip(
    calc: BarbellPlateCalculation,
    unitLabel: String
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(vc.surfaceField)
            .border(1.dp, vc.border, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        EquationTerm(value = formatPlateNum(calc.barWeightDisplay), caption = "bar")
        Text("+", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = vc.muted)
        EquationTerm(
            value = "${formatPlateNum(calc.perSideWeightDisplay)} × 2",
            caption = "plates"
        )
        Text("=", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = vc.muted)
        EquationTerm(
            value = "${formatPlateNum(calc.totalLoadedDisplay)} $unitLabel",
            caption = "total",
            highlight = true
        )
    }
}

@Composable
private fun EquationTerm(
    value: String,
    caption: String,
    highlight: Boolean = false
) {
    val vc = VeeryaTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.ExtraBold,
            color = if (highlight) vc.accent else vc.foreground
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            color = vc.muted
        )
    }
}

@Composable
private fun PlateDistributionBreakdownCard(
    calc: BarbellPlateCalculation,
    isLbs: Boolean,
    unitLabel: String,
    highlightedPlate: Double?,
    onSelectPlate: (Double) -> Unit
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceField)
            .border(1.dp, vc.border, RoundedCornerShape(18.dp))
            .padding(14.dp)
            .testTag("plate_calc_breakdown_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LOAD INSIDE → OUTSIDE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = vc.muted
            )
            Text(
                text = if (highlightedPlate != null) "Tap to clear highlight" else "${calc.totalPlateCount} total",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (highlightedPlate != null) vc.accent else vc.muted
            )
        }

        if (calc.perSide.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(vc.surfaceElevated)
                    .padding(vertical = 16.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Empty bar only — no plates needed.",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = vc.muted
                )
            }
        } else {
            val totalPlatesWeight = calc.totalPlatesWeightDisplay.coerceAtLeast(0.01)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                calc.perSide.forEachIndexed { idx, (plate, qtyPerSide) ->
                    val subtotalTotal = plate * qtyPerSide * 2.0
                    val shareFraction = (subtotalTotal / totalPlatesWeight).toFloat().coerceIn(0.06f, 1f)
                    val animShare by animateFloatAsState(
                        targetValue = shareFraction,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "plate_share_${idx}"
                    )
                    val isSelected = highlightedPlate != null && abs(highlightedPlate - plate) < 0.01
                    val swatchColor = plateColorFor(plate, isLbs, vc)
                    val rowBg by animateColorAsState(
                        targetValue = if (isSelected) swatchColor.copy(alpha = 0.16f) else vc.surfaceElevated,
                        animationSpec = tween(180),
                        label = "plate_row_bg_${idx}"
                    )
                    val rowBorder by animateColorAsState(
                        targetValue = if (isSelected) swatchColor.copy(alpha = 0.70f) else vc.border,
                        animationSpec = tween(180),
                        label = "plate_row_border_${idx}"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(rowBg)
                            .border(1.dp, rowBorder, RoundedCornerShape(14.dp))
                            .clickable { onSelectPlate(plate) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Loading order badge (#1 closest to collar)
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(swatchColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (swatchColor == vc.foreground) vc.foreground else swatchColor
                            )
                        }

                        // Scaled plate swatch icon
                        Box(
                            modifier = Modifier
                                .width(10.dp)
                                .height((18f + 16f * plateHeightFractionFor(plate, isLbs)).dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(swatchColor)
                                .border(0.8.dp, vc.background.copy(alpha = 0.35f), RoundedCornerShape(3.dp))
                        )

                        // Denomination + Weight Share Bar
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "${formatPlateNum(plate)} $unitLabel",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = vc.foreground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${(shareFraction * 100f).roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = vc.muted
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(vc.surfaceField)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animShare)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                )
                            }
                        }

                        // Per Side & Total Count Breakdown
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "$qtyPerSide / side",
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.ExtraBold,
                                color = vc.accent
                            )
                            Text(
                                text = "${qtyPerSide * 2} total · ${formatPlateNum(subtotalTotal)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = vc.muted
                            )
                        }
                    }
                }
            }
        }
    }
}

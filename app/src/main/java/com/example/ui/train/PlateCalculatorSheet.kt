package com.example.ui.train

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.ProgressionEngine
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private data class PlateCalculation(
    val perSide: List<Pair<Double, Int>>,
    val totalLoadedDisplay: Double,
    val remainderDisplay: Double
)

private fun calculatePlates(
    targetWeightDisplay: Double,
    barWeightDisplay: Double,
    availablePlates: List<Double>
): PlateCalculation {
    val loadTotal = (targetWeightDisplay - barWeightDisplay).coerceAtLeast(0.0)
    var perSideLeft = loadTotal / 2.0
    val counts = mutableListOf<Pair<Double, Int>>()

    for (plate in availablePlates) {
        val qty = ((perSideLeft + 0.001) / plate).toInt()
        if (qty > 0) {
            counts.add(plate to qty)
            perSideLeft -= qty * plate
        }
    }
    val achieved = barWeightDisplay + counts.sumOf { (p, c) -> p * c * 2.0 }
    val remainder = (targetWeightDisplay - achieved).coerceAtLeast(0.0)
    return PlateCalculation(
        perSide = counts,
        totalLoadedDisplay = achieved,
        remainderDisplay = remainder
    )
}

/**
 * Interactive Barbell Plate Calculator bottom sheet for Active Session.
 * Visually stacks plates per side on a barbell sleeve using VeeryaTheme.colors tokens.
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
    val plateSizes = remember(isLbs) {
        if (isLbs) listOf(45.0, 35.0, 25.0, 10.0, 5.0, 2.5)
        else listOf(25.0, 20.0, 15.0, 10.0, 5.0, 2.5, 1.25)
    }
    val stepDisplay = if (isLbs) 5.0 else 2.5

    var barWeight by remember(isLbs) { mutableDoubleStateOf(barOptions.first()) }
    var targetDisplay by remember(initialWeightKg, isLbs) {
        val raw = ProgressionEngine.kgToDisplayWeight(initialWeightKg, weightUnit)
        mutableDoubleStateOf(raw.coerceAtLeast(barOptions.first()))
    }

    val calc = remember(targetDisplay, barWeight, plateSizes) {
        calculatePlates(targetDisplay, barWeight, plateSizes)
    }

    fun plateColor(plate: Double): Color = when {
        isLbs -> when {
            plate >= 45.0 -> vc.blue
            plate >= 35.0 -> vc.amber
            plate >= 25.0 -> vc.green
            plate >= 10.0 -> vc.accent
            else -> vc.muted
        }
        else -> when {
            plate >= 25.0 -> vc.red
            plate >= 20.0 -> vc.blue
            plate >= 15.0 -> vc.amber
            plate >= 10.0 -> vc.green
            plate >= 5.0 -> vc.accent
            else -> vc.muted
        }
    }

    fun plateHeightDp(plate: Double): Int = when {
        isLbs -> when {
            plate >= 45.0 -> 88
            plate >= 35.0 -> 76
            plate >= 25.0 -> 64
            plate >= 10.0 -> 50
            else -> 38
        }
        else -> when {
            plate >= 25.0 -> 88
            plate >= 20.0 -> 82
            plate >= 15.0 -> 70
            plate >= 10.0 -> 58
            plate >= 5.0 -> 46
            else -> 36
        }
    }

    val formatNum: (Double) -> String = { v ->
        if (abs(v - v.roundToInt()) < 0.05) v.roundToInt().toString()
        else String.format(Locale.US, "%.2f", v).trimEnd('0').trimEnd('.')
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = vc.surfaceElevated,
        contentColor = vc.foreground
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Plate Calculator",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = vc.foreground
                    )
                    Text(
                        text = "Load per side on a ${formatNum(barWeight)} $unitLabel bar",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }

                // Bar weight toggle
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
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${formatNum(b)}",
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) vc.onAccent else vc.muted
                                )
                            }
                        }
                    }
                }
            }

            // Target weight stepper bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(vc.surfaceField)
                    .border(1.dp, vc.border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease weight", tint = vc.foreground)
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${formatNum(targetDisplay)} $unitLabel",
                        fontFamily = PlusJakartaSansFontFamily,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = vc.foreground
                    )
                    if (calc.remainderDisplay > 0.1) {
                        Text(
                            text = "Closest load: ${formatNum(calc.totalLoadedDisplay)} $unitLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.amber
                        )
                    }
                }
                Surface(
                    onClick = {
                        haptics.sliderStep(0.7f)
                        targetDisplay = (targetDisplay + stepDisplay).coerceAtMost(if (isLbs) 995.0 else 450.0)
                    },
                    shape = CircleShape,
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase weight", tint = vc.foreground)
                    }
                }
            }

            // Visual barbell sleeve diagram (1 side)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(vc.background)
                    .border(1.dp, vc.border, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                // Horizontal bar shaft
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(vc.border)
                )
                // Collar stop
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(14.dp)
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(vc.muted.copy(alpha = 0.7f))
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    if (calc.perSide.isEmpty()) {
                        Text(
                            text = "Empty bar (${formatNum(barWeight)} $unitLabel)",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.muted,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    } else {
                        val expanded = calc.perSide.flatMap { (plate, qty) -> List(qty) { plate } }.take(10)
                        expanded.forEach { p ->
                            val c = plateColor(p)
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(plateHeightDp(p).dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(c)
                                    .border(1.dp, vc.background.copy(alpha = 0.35f), RoundedCornerShape(5.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = formatNum(p),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = vc.onAccent,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Text summary chips
            if (calc.perSide.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    calc.perSide.take(4).forEach { (plate, qty) ->
                        val c = plateColor(plate)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = c.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, c.copy(alpha = 0.50f))
                        ) {
                            Text(
                                text = "${qty}× ${formatNum(plate)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            PrimaryAccentButton(
                text = "Apply ${formatNum(calc.totalLoadedDisplay)} $unitLabel",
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

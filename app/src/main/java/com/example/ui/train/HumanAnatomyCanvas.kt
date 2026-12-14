package com.example.ui.train

import android.graphics.RectF
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AnatomicalMuscle
import com.example.data.TrainMuscleFilter
import com.example.ui.theme.VeeryaTheme

enum class AnatomySide(val label: String) {
    FRONT("FRONT"),
    BACK("BACK")
}

private data class MuscleVectorRegion(
    val muscle: AnatomicalMuscle,
    val side: AnatomySide,
    val svgPath: String,
    /** Normalized hit-box (x1, y1, x2, y2) in 0..400 x 0..760 viewBox */
    val hitBox: RectF
)

/**
 * Clean, athletic vector human musculature coordinate registry in a 400x760 viewBox.
 * Every major anatomical muscle is bilaterally rendered and accurately tap-targeted.
 */
private object HumanAnatomyVectors {
    const val VIEW_W = 400f
    const val VIEW_H = 760f

    // Sculpted athletic head, neck, torso silhouette outline for grounding context
    const val SILHOUETTE_PATH =
        "M 200,26 C 221,26 234,42 234,64 C 234,83 224,99 216,106 L 217,124 " +
        "L 262,138 C 288,146 304,164 311,196 L 330,290 L 343,366 C 345,382 336,396 325,396 " +
        "C 314,396 309,382 306,362 L 292,292 L 274,234 L 266,312 L 256,374 " +
        "L 264,412 L 270,516 L 260,624 L 266,708 C 267,722 256,734 242,734 C 228,734 221,722 220,706 " +
        "L 214,610 L 204,474 L 196,474 L 186,610 L 180,706 C 179,722 172,734 158,734 " +
        "C 144,734 133,722 134,708 L 140,624 L 130,516 L 136,412 L 144,374 " +
        "L 134,312 L 126,234 L 108,292 L 94,362 C 91,382 86,396 75,396 C 64,396 55,382 57,366 " +
        "L 70,290 L 89,196 C 96,164 112,146 138,138 L 183,124 L 184,106 " +
        "C 176,99 166,83 166,64 C 166,42 179,26 200,26 Z"

    val FRONT_REGIONS: List<MuscleVectorRegion> = listOf(
        // Upper Traps (collar sweep)
        MuscleVectorRegion(
            AnatomicalMuscle.TRAPS, AnatomySide.FRONT,
            "M 182,118 L 144,138 L 174,148 L 194,136 Z M 218,118 L 256,138 L 226,148 L 206,136 Z",
            RectF(142f, 114f, 258f, 150f)
        ),
        // Front Delts
        MuscleVectorRegion(
            AnatomicalMuscle.FRONT_DELT, AnatomySide.FRONT,
            "M 136,144 C 118,150 107,168 106,192 L 130,196 L 142,162 Z " +
            "M 264,144 C 282,150 293,168 294,192 L 270,196 L 258,162 Z",
            RectF(104f, 142f, 144f, 198f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.FRONT_DELT, AnatomySide.FRONT,
            "M 264,144 C 282,150 293,168 294,192 L 270,196 L 258,162 Z",
            RectF(256f, 142f, 296f, 198f)
        ),
        // Side Delts (outer cap)
        MuscleVectorRegion(
            AnatomicalMuscle.SIDE_DELT, AnatomySide.FRONT,
            "M 110,152 C 94,162 88,184 90,210 L 106,204 L 108,168 Z",
            RectF(84f, 150f, 112f, 212f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.SIDE_DELT, AnatomySide.FRONT,
            "M 290,152 C 306,162 312,184 310,210 L 294,204 L 292,168 Z",
            RectF(288f, 150f, 316f, 212f)
        ),
        // Upper Chest (clavicular pec fan)
        MuscleVectorRegion(
            AnatomicalMuscle.UPPER_CHEST, AnatomySide.FRONT,
            "M 144,152 L 196,156 L 196,178 L 138,176 Z M 256,152 L 204,156 L 204,178 L 262,176 Z",
            RectF(136f, 150f, 264f, 180f)
        ),
        // Mid Chest (sternal pec plates)
        MuscleVectorRegion(
            AnatomicalMuscle.MID_CHEST, AnatomySide.FRONT,
            "M 136,181 L 196,182 L 196,222 C 170,225 144,216 136,200 Z " +
            "M 264,181 L 204,182 L 204,222 C 230,225 256,216 264,200 Z",
            RectF(134f, 180f, 266f, 226f)
        ),
        // Biceps
        MuscleVectorRegion(
            AnatomicalMuscle.BICEPS, AnatomySide.FRONT,
            "M 96,214 C 90,240 88,266 96,288 L 116,284 C 122,260 122,236 116,210 Z",
            RectF(86f, 210f, 124f, 290f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.BICEPS, AnatomySide.FRONT,
            "M 304,214 C 310,240 312,266 304,288 L 284,284 C 278,260 278,236 284,210 Z",
            RectF(276f, 210f, 314f, 290f)
        ),
        // Forearms
        MuscleVectorRegion(
            AnatomicalMuscle.FOREARMS, AnatomySide.FRONT,
            "M 91,294 L 112,292 L 96,368 L 76,364 Z",
            RectF(68f, 292f, 114f, 376f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.FOREARMS, AnatomySide.FRONT,
            "M 309,294 L 288,292 L 304,368 L 324,364 Z",
            RectF(286f, 292f, 332f, 376f)
        ),
        // Abs (6-pack segmented core)
        MuscleVectorRegion(
            AnatomicalMuscle.ABS, AnatomySide.FRONT,
            "M 176,232 L 197,232 L 197,258 L 176,258 Z M 203,232 L 224,232 L 224,258 L 203,258 Z " +
            "M 176,264 L 197,264 L 197,292 L 177,292 Z M 203,264 L 224,264 L 223,292 L 203,292 Z " +
            "M 178,298 L 197,298 L 197,330 L 182,330 Z M 203,298 L 222,298 L 218,330 L 203,330 Z " +
            "M 183,336 L 217,336 L 208,376 L 192,376 Z",
            RectF(172f, 230f, 228f, 378f)
        ),
        // Obliques (lateral flanks)
        MuscleVectorRegion(
            AnatomicalMuscle.OBLIQUES, AnatomySide.FRONT,
            "M 140,228 L 170,234 L 172,334 L 150,356 L 140,302 Z",
            RectF(136f, 226f, 172f, 360f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.OBLIQUES, AnatomySide.FRONT,
            "M 260,228 L 230,234 L 228,334 L 250,356 L 260,302 Z",
            RectF(228f, 226f, 264f, 360f)
        ),
        // Quads (teardrop & sweep)
        MuscleVectorRegion(
            AnatomicalMuscle.QUADS, AnatomySide.FRONT,
            "M 142,396 C 134,442 134,504 146,554 L 188,554 C 196,506 196,446 192,402 Z " +
            "M 258,396 C 266,442 266,504 254,554 L 212,554 C 204,506 204,446 208,402 Z",
            RectF(132f, 392f, 268f, 560f)
        ),
        // Calves (anterior lower taper)
        MuscleVectorRegion(
            AnatomicalMuscle.CALVES, AnatomySide.FRONT,
            "M 144,580 C 138,616 140,656 152,692 L 178,692 C 186,654 186,614 180,580 Z " +
            "M 256,580 C 262,616 260,656 248,692 L 222,692 C 214,654 214,614 220,580 Z",
            RectF(136f, 576f, 264f, 700f)
        )
    )

    val BACK_REGIONS: List<MuscleVectorRegion> = listOf(
        // Traps (diamond upper & mid back)
        MuscleVectorRegion(
            AnatomicalMuscle.TRAPS, AnatomySide.BACK,
            "M 200,114 L 252,144 L 230,224 L 200,264 L 170,224 L 148,144 Z",
            RectF(146f, 112f, 254f, 264f)
        ),
        // Rear Delts
        MuscleVectorRegion(
            AnatomicalMuscle.REAR_DELT, AnatomySide.BACK,
            "M 144,148 L 114,158 C 108,176 112,196 128,204 L 148,186 Z",
            RectF(108f, 146f, 150f, 206f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.REAR_DELT, AnatomySide.BACK,
            "M 256,148 L 286,158 C 292,176 288,196 272,204 L 252,186 Z",
            RectF(250f, 146f, 292f, 206f)
        ),
        // Side Delts (outer cap from back)
        MuscleVectorRegion(
            AnatomicalMuscle.SIDE_DELT, AnatomySide.BACK,
            "M 110,158 C 94,168 88,188 92,212 L 108,204 Z",
            RectF(86f, 156f, 112f, 214f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.SIDE_DELT, AnatomySide.BACK,
            "M 290,158 C 306,168 312,188 308,212 L 292,204 Z",
            RectF(288f, 156f, 314f, 214f)
        ),
        // Lats (V-taper wings)
        MuscleVectorRegion(
            AnatomicalMuscle.LATS, AnatomySide.BACK,
            "M 134,208 L 166,226 L 194,274 L 188,342 L 148,332 C 134,296 128,248 134,208 Z " +
            "M 266,208 L 234,226 L 206,274 L 212,342 L 252,332 C 266,296 272,248 266,208 Z",
            RectF(128f, 206f, 272f, 344f)
        ),
        // Triceps (horseshoe)
        MuscleVectorRegion(
            AnatomicalMuscle.TRICEPS, AnatomySide.BACK,
            "M 96,214 L 118,210 C 124,238 122,266 114,290 L 94,288 C 88,264 90,236 96,214 Z",
            RectF(86f, 208f, 126f, 292f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.TRICEPS, AnatomySide.BACK,
            "M 304,214 L 282,210 C 276,238 278,266 286,290 L 306,288 C 312,264 310,236 304,214 Z",
            RectF(274f, 208f, 314f, 292f)
        ),
        // Forearms (posterior extensors)
        MuscleVectorRegion(
            AnatomicalMuscle.FOREARMS, AnatomySide.BACK,
            "M 91,294 L 112,292 L 96,368 L 76,364 Z",
            RectF(68f, 292f, 114f, 376f)
        ),
        MuscleVectorRegion(
            AnatomicalMuscle.FOREARMS, AnatomySide.BACK,
            "M 309,294 L 288,292 L 304,368 L 324,364 Z",
            RectF(286f, 292f, 332f, 376f)
        ),
        // Glutes
        MuscleVectorRegion(
            AnatomicalMuscle.GLUTES, AnatomySide.BACK,
            "M 144,358 C 134,388 134,426 150,450 L 196,448 L 196,362 Z " +
            "M 256,358 C 266,388 266,426 250,450 L 204,448 L 204,362 Z",
            RectF(132f, 354f, 268f, 454f)
        ),
        // Hamstrings
        MuscleVectorRegion(
            AnatomicalMuscle.HAMSTRINGS, AnatomySide.BACK,
            "M 144,458 L 194,458 L 188,566 L 148,566 C 138,530 138,492 144,458 Z " +
            "M 256,458 L 206,458 L 212,566 L 252,566 C 262,530 262,492 256,458 Z",
            RectF(136f, 456f, 264f, 568f)
        ),
        // Calves (gastrocnemius diamond)
        MuscleVectorRegion(
            AnatomicalMuscle.CALVES, AnatomySide.BACK,
            "M 146,580 L 184,580 C 192,616 186,656 176,696 L 152,696 C 140,656 136,616 146,580 Z " +
            "M 254,580 L 216,580 C 208,616 214,656 224,696 L 248,696 C 260,656 264,616 254,580 Z",
            RectF(136f, 576f, 264f, 702f)
        )
    )
}

/**
 * Interactive Vector Human Anatomy Selector + Synchronized Quick-Filter Pills.
 * - Tap any anatomical muscle on FRONT or BACK view -> illuminates in active accentColor & syncs quick filter.
 * - Tap any quick-filter pill (All, Chest, Back, Shoulders, Arms, Core, Legs) -> highlights corresponding regions & flips side automatically when appropriate.
 * - Displays subtle 48-72h fatigue alpha heat across recently trained muscles.
 */
@Composable
fun HumanAnatomySelectorCard(
    selectedFilter: TrainMuscleFilter,
    selectedMuscle: AnatomicalMuscle?,
    fatigueMap: Map<AnatomicalMuscle, Float>,
    onSelectFilter: (TrainMuscleFilter) -> Unit,
    onSelectMuscle: (AnatomicalMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptic = LocalHapticFeedback.current
    var side by remember { mutableStateOf(AnatomySide.FRONT) }

    val cardBg = vc.surfaceElevated
    val hairline = vc.border

    // Determine which muscles are illuminated based on either exact muscle tap or group pill
    val highlightedMuscles: Set<AnatomicalMuscle> = remember(selectedFilter, selectedMuscle) {
        when {
            selectedMuscle != null -> setOf(selectedMuscle)
            selectedFilter != TrainMuscleFilter.ALL -> AnatomicalMuscle.entries
                .filter { it.filterGroup == selectedFilter }
                .toSet()
            else -> emptySet()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("human_anatomy_selector_card")
            .clip(RoundedCornerShape(20.dp))
            .background(cardBg)
            .border(1.dp, hairline, RoundedCornerShape(20.dp))
            .padding(14.dp)
    ) {
        // Header + FRONT/BACK Segmented Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ANATOMY & RECOVERY MAP",
                    color = vc.accent,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.1.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = selectedMuscle?.label
                        ?: if (selectedFilter == TrainMuscleFilter.ALL) "Tap muscle or filter below" else "${selectedFilter.label} Focus",
                    color = vc.foreground,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // Crisp FRONT / BACK toggle pill
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(vc.surfaceField)
                    .border(1.dp, hairline, RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                AnatomySide.entries.forEach { option ->
                    val active = side == option
                    val bg by animateColorAsState(
                        targetValue = if (active) vc.accent else Color.Transparent,
                        label = "anatomy_side_bg"
                    )
                    Box(
                        modifier = Modifier
                            .testTag("anatomy_side_${option.name.lowercase()}")
                            .clip(RoundedCornerShape(8.dp))
                            .background(bg)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                side = option
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = option.label,
                            color = if (active) vc.onAccent else vc.muted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Synchronized Quick-Filter Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            TrainMuscleFilter.entries.forEach { filter ->
                val isSelected = selectedFilter == filter && (selectedMuscle == null || selectedMuscle.filterGroup == filter)
                val pillBg by animateColorAsState(
                    targetValue = if (isSelected) vc.accent else vc.surfaceField,
                    label = "filter_pill_bg"
                )
                val pillBorder = if (isSelected) vc.accent else hairline
                Box(
                    modifier = Modifier
                        .testTag("train_filter_pill_${filter.name.lowercase()}")
                        .clip(RoundedCornerShape(20.dp))
                        .background(pillBg)
                        .border(1.dp, pillBorder, RoundedCornerShape(20.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSelectFilter(filter)
                            // Smart auto-flip so Back immediately shows Posterior view, Chest/Core shows Anterior
                            if (filter == TrainMuscleFilter.BACK) side = AnatomySide.BACK
                            else if (filter == TrainMuscleFilter.CHEST || filter == TrainMuscleFilter.CORE) side = AnatomySide.FRONT
                        }
                        .padding(horizontal = 13.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = filter.label,
                        color = if (isSelected) vc.onAccent else vc.foreground,
                        fontSize = 11.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Interactive Real Human Anatomy Canvas + Live Readiness Legend
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1.05f)
                    .height(265.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(vc.background)
                    .border(1.dp, hairline, RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center
            ) {
                HumanAnatomyCanvas(
                    side = side,
                    highlightedMuscles = highlightedMuscles,
                    fatigueMap = fatigueMap,
                    onTapMuscle = { tapped ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectMuscle(tapped)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 8.dp)
                )
            }

            // Right-hand side recovery telemetry column
            Column(
                modifier = Modifier.weight(0.95f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeFocusMuscles = remember(highlightedMuscles, side) {
                    if (highlightedMuscles.isNotEmpty()) {
                        highlightedMuscles.toList().take(4)
                    } else if (side == AnatomySide.FRONT) {
                        listOf(
                            AnatomicalMuscle.MID_CHEST,
                            AnatomicalMuscle.FRONT_DELT,
                            AnatomicalMuscle.ABS,
                            AnatomicalMuscle.QUADS
                        )
                    } else {
                        listOf(
                            AnatomicalMuscle.LATS,
                            AnatomicalMuscle.TRAPS,
                            AnatomicalMuscle.GLUTES,
                            AnatomicalMuscle.HAMSTRINGS
                        )
                    }
                }

                Text(
                    text = "72H READINESS",
                    color = vc.muted,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp
                )

                activeFocusMuscles.forEach { muscle ->
                    val fatigue = (fatigueMap[muscle] ?: 0f).coerceIn(0f, 1f)
                    val readinessPct = ((1f - fatigue) * 100f).toInt().coerceIn(0, 100)
                    val heatColor = muscleHeatColor(fatigue, vc)
                    val isSelected = muscle in highlightedMuscles
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(
                                if (isSelected) heatColor.copy(alpha = if (vc.isDark) 0.18f else 0.12f)
                                else vc.surfaceField
                            )
                            .border(
                                1.dp,
                                if (isSelected) heatColor.copy(alpha = 0.55f) else hairline,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectMuscle(muscle)
                            }
                            .padding(horizontal = 9.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = muscle.label,
                                color = if (isSelected) heatColor else vc.foreground,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Text(
                                text = when {
                                    fatigue >= 0.78f -> "Today · High"
                                    fatigue > 0.18f -> "Secondary / Rec."
                                    else -> "Ready Tomorrow"
                                },
                                color = vc.muted,
                                fontSize = 9.5.sp
                            )
                        }
                        Text(
                            text = "$readinessPct%",
                            color = heatColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(vc.red))
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(vc.amber))
                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(vc.green))
                    Text(
                        text = "Today · Gradient · Tomorrow",
                        color = vc.muted,
                        fontSize = 9.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun HumanAnatomyCanvas(
    side: AnatomySide,
    highlightedMuscles: Set<AnatomicalMuscle>,
    fatigueMap: Map<AnatomicalMuscle, Float>,
    onTapMuscle: (AnatomicalMuscle) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val accent = vc.accent
    val accentBright = remember(accent, vc.onAccent) { lerp(accent, vc.onAccent, 0.35f) }
    val silhouetteFill = vc.surfaceElevated
    val silhouetteStroke = vc.border
    val muscleIdleFill = vc.surfaceField
    val muscleIdleStroke = vc.muted.copy(alpha = 0.40f)

    val regions = remember(side) {
        if (side == AnatomySide.FRONT) HumanAnatomyVectors.FRONT_REGIONS else HumanAnatomyVectors.BACK_REGIONS
    }

    val parsedSilhouette = remember {
        PathParser().parsePathString(HumanAnatomyVectors.SILHOUETTE_PATH).toPath()
    }
    val parsedRegions = remember(regions) {
        regions.map { region ->
            region to PathParser().parsePathString(region.svgPath).toPath()
        }
    }

    Canvas(
        modifier = modifier
            .aspectRatio(HumanAnatomyVectors.VIEW_W / HumanAnatomyVectors.VIEW_H)
            .testTag("human_anatomy_canvas_${side.name.lowercase()}")
            .pointerInput(regions) {
                detectTapGestures { tapOffset ->
                    val scale = minOf(
                        size.width / HumanAnatomyVectors.VIEW_W,
                        size.height / HumanAnatomyVectors.VIEW_H
                    )
                    val dx = (size.width - HumanAnatomyVectors.VIEW_W * scale) / 2f
                    val dy = (size.height - HumanAnatomyVectors.VIEW_H * scale) / 2f
                    val vx = (tapOffset.x - dx) / scale
                    val vy = (tapOffset.y - dy) / scale

                    val hit = regions.firstOrNull { it.hitBox.contains(vx, vy) }
                        ?: regions.minByOrNull { r ->
                            val cx = (r.hitBox.left + r.hitBox.right) / 2f
                            val cy = (r.hitBox.top + r.hitBox.bottom) / 2f
                            val distSq = (vx - cx) * (vx - cx) + (vy - cy) * (vy - cy)
                            distSq
                        }
                    if (hit != null) {
                        onTapMuscle(hit.muscle)
                    }
                }
            }
    ) {
        val scale = minOf(
            size.width / HumanAnatomyVectors.VIEW_W,
            size.height / HumanAnatomyVectors.VIEW_H
        )
        if (scale <= 0f) return@Canvas
        val dx = (size.width - HumanAnatomyVectors.VIEW_W * scale) / 2f
        val dy = (size.height - HumanAnatomyVectors.VIEW_H * scale) / 2f
        val invScale = 1f / scale
        val silhouetteStrokePx = 1.4.dp.toPx() * invScale
        val highlightStrokePx = 1.5.dp.toPx() * invScale
        val idleStrokePx = 0.85.dp.toPx() * invScale
        val glowRadiusPx = 38.dp.toPx()

        // Zero-allocation Canvas transform reusing pre-parsed vector paths directly
        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            drawPath(path = parsedSilhouette, color = silhouetteFill, style = Fill)
            drawPath(path = parsedSilhouette, color = silhouetteStroke, style = Stroke(width = silhouetteStrokePx))
        }

        // Draw subtle accent radial glow behind highlighted regions in canvas coordinates
        parsedRegions.forEach { (region, _) ->
            if (region.muscle in highlightedMuscles) {
                val cx = dx + ((region.hitBox.left + region.hitBox.right) / 2f) * scale
                val cy = dy + ((region.hitBox.top + region.hitBox.bottom) / 2f) * scale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.32f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = glowRadiusPx
                    ),
                    radius = glowRadiusPx,
                    center = Offset(cx, cy)
                )
            }
        }

        withTransform({
            translate(left = dx, top = dy)
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }) {
            parsedRegions.forEach { (region, basePath) ->
                val isHighlighted = region.muscle in highlightedMuscles
                val fatigue = (fatigueMap[region.muscle] ?: 0f).coerceIn(0f, 1f)
                val heatColor = muscleHeatColor(fatigue, vc)

                val fill = when {
                    isHighlighted -> heatColor.copy(alpha = 0.92f)
                    else -> heatColor.copy(alpha = if (vc.isDark) 0.62f else 0.52f)
                }
                val strokeColor = when {
                    isHighlighted -> vc.foreground
                    else -> heatColor.copy(alpha = 0.82f)
                }

                drawPath(path = basePath, color = fill, style = Fill)
                drawPath(
                    path = basePath,
                    color = strokeColor,
                    style = Stroke(width = if (isHighlighted) highlightStrokePx else idleStrokePx)
                )
            }
        }
    }
}

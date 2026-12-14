package com.example.ui.train

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import com.example.data.AnatomicalMuscle
import com.example.domain.MuscleReadinessSnapshot
import com.example.domain.ProgressionEngine
import com.example.ui.theme.VeeryaTheme
import kotlin.math.hypot

/**
 * Full-screen 3D-Shaded Realistic Full-Body Muscle Anatomy Heatmap.
 * - Head-to-toe fitCenter scaling ensures head, shoulders, arms, legs, and calves never clip.
 * - Theme-reactive readiness shading strictly bound to VeeryaTheme.colors (zero hardcoded hex):
 *     - Fresh / 100% Ready (>=80%): Active accent glow
 *     - Recovering (45..79%): Intermediate theme shade
 *     - Fatigued (<45%): Dimmed low-alpha silhouette
 * - Interactive FRONT / BACK / Rotate controls + direct tap-to-inspect muscle telemetry
 *   (Freshness %, Recovery Countdown, Weekly Working Sets X / 16, and Train Muscle shortcut).
 */
@Composable
fun MuscleAnatomyHeatmapScreen(
    muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot>,
    onTrainMuscle: (AnatomicalMuscle) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val vc = VeeryaTheme.colors

    var showBackView by remember { mutableStateOf(false) }
    var selectedMuscle by remember { mutableStateOf(AnatomicalMuscle.MID_CHEST) }

    val visibleMuscles = remember(showBackView) {
        if (showBackView) {
            listOf(
                AnatomicalMuscle.TRAPS,
                AnatomicalMuscle.REAR_DELT,
                AnatomicalMuscle.LATS,
                AnatomicalMuscle.TRICEPS,
                AnatomicalMuscle.FOREARMS,
                AnatomicalMuscle.GLUTES,
                AnatomicalMuscle.HAMSTRINGS,
                AnatomicalMuscle.CALVES
            )
        } else {
            listOf(
                AnatomicalMuscle.UPPER_CHEST,
                AnatomicalMuscle.MID_CHEST,
                AnatomicalMuscle.FRONT_DELT,
                AnatomicalMuscle.SIDE_DELT,
                AnatomicalMuscle.BICEPS,
                AnatomicalMuscle.FOREARMS,
                AnatomicalMuscle.ABS,
                AnatomicalMuscle.OBLIQUES,
                AnatomicalMuscle.QUADS
            )
        }
    }

    val snapshot = muscleReadiness[selectedMuscle] ?: MuscleReadinessSnapshot(
        muscle = selectedMuscle,
        freshnessPercent = 100,
        fatigue = 0f,
        recoveryHoursRemaining = 0,
        weeklyWorkingSets = 0,
        weeklyTargetSets = ProgressionEngine.WEEKLY_TARGET_SETS
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(vc.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top Header Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("anatomy_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back to Train Hub",
                        tint = vc.foreground
                    )
                }
                Column {
                    Text(
                        text = "3D Anatomy Heatmap",
                        color = vc.foreground,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Tap any muscle to inspect recovery & volume",
                        color = vc.muted,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                shape = CircleShape,
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        showBackView = !showBackView
                        selectedMuscle = if (showBackView) AnatomicalMuscle.LATS else AnatomicalMuscle.MID_CHEST
                    }
                    .testTag("anatomy_rotate_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Rotate anatomy front or back",
                        tint = vc.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // FRONT / BACK toggle & Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border)
            ) {
                Row(modifier = Modifier.padding(3.dp)) {
                    listOf(false to "FRONT", true to "BACK").forEach { (isBack, label) ->
                        val active = showBackView == isBack
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (active) vc.accent else Color.Transparent,
                            modifier = Modifier
                                .height(40.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable {
                                    showBackView = isBack
                                    if (isBack && !selectedMuscle.isPosterior) {
                                        selectedMuscle = AnatomicalMuscle.LATS
                                    } else if (!isBack && selectedMuscle.isPosterior) {
                                        selectedMuscle = AnatomicalMuscle.MID_CHEST
                                    }
                                }
                                .testTag("anatomy_view_${label.lowercase()}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) vc.onAccent else vc.muted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            }
                        }
                    }
                }
            }

            // Theme-bound readiness legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendDot(color = vc.accent, label = "Fresh")
                LegendDot(color = vc.accent.copy(alpha = 0.45f), label = "24–48h")
                LegendDot(color = vc.muted.copy(alpha = 0.26f), label = "<24h")
            }
        }

        // 3D-Shaded Full-Body Anatomy Canvas (head-to-toe fitCenter, never clips)
        Surface(
            shape = RoundedCornerShape(vc.cardCornerRadius),
            color = vc.surfaceGlass,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("anatomy_3d_canvas_card")
        ) {
            AnimatedContent(
                targetState = showBackView,
                transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                label = "anatomy_orientation"
            ) { isBack ->
                AnatomyFigureCanvas(
                    isBackView = isBack,
                    muscleReadiness = muscleReadiness,
                    selectedMuscle = selectedMuscle,
                    onSelectMuscle = { selectedMuscle = it },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(vertical = 10.dp, horizontal = 8.dp)
                )
            }
        }

        // Quick muscle chips strip for one-tap precision
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            visibleMuscles.forEach { muscle ->
                val isSelected = selectedMuscle == muscle
                val snap = muscleReadiness[muscle]
                val pct = snap?.freshnessPercent ?: 100
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isSelected) vc.accent else vc.surfaceElevated,
                    border = BorderStroke(1.dp, if (isSelected) vc.accent else vc.border),
                    modifier = Modifier
                        .height(40.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { selectedMuscle = muscle }
                        .testTag("muscle_chip_${muscle.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = muscle.label,
                            color = if (isSelected) vc.onAccent else vc.foreground,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$pct%",
                            color = if (isSelected) vc.onAccent.copy(alpha = 0.85f) else vc.muted,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Selected Muscle Telemetry & Train Shortcut Card
        Surface(
            shape = RoundedCornerShape(vc.cardCornerRadius),
            color = vc.surfaceElevated,
            border = BorderStroke(1.dp, vc.border),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = selectedMuscle.label,
                            color = vc.foreground,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = snapshot.readinessTier,
                            color = if (snapshot.freshnessPercent >= 80) vc.accent else vc.muted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = { onTrainMuscle(selectedMuscle) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = vc.accent,
                            contentColor = vc.onAccent
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("train_muscle_shortcut_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FitnessCenter,
                            contentDescription = "Train selected muscle",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Train Muscle",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // 3 telemetry metrics: Freshness %, Recovery Countdown, Weekly Working Sets (X / 16)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TelemetryTile(
                        label = "FRESHNESS",
                        value = "${snapshot.freshnessPercent}%",
                        highlight = snapshot.freshnessPercent >= 80,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryTile(
                        label = "RECOVERY",
                        value = if (snapshot.recoveryHoursRemaining == 0) "Ready" else "${snapshot.recoveryHoursRemaining}h left",
                        highlight = snapshot.recoveryHoursRemaining == 0,
                        modifier = Modifier.weight(1f)
                    )
                    TelemetryTile(
                        label = "WEEKLY SETS",
                        value = "${snapshot.weeklyWorkingSets} / ${snapshot.weeklyTargetSets}",
                        highlight = snapshot.weeklyWorkingSets in 10..16,
                        modifier = Modifier.weight(1f)
                    )
                }

                LinearProgressIndicator(
                    progress = { (snapshot.weeklyWorkingSets.toFloat() / snapshot.weeklyTargetSets.toFloat()).coerceIn(0f, 1f) },
                    color = vc.accent,
                    trackColor = vc.surfaceField,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val vc = VeeryaTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, color = vc.muted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    highlight: Boolean,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = vc.surfaceField,
        border = BorderStroke(1.dp, if (highlight) vc.accent.copy(alpha = 0.45f) else vc.border),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                color = vc.muted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
            Text(
                text = value,
                color = if (highlight) vc.accent else vc.foreground,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private data class MuscleHitZone(
    val muscle: AnatomicalMuscle,
    val centerX: Float, // normalized in 0..240 virtual anatomy space
    val centerY: Float, // normalized in 0..500 virtual anatomy space
    val radius: Float
)

@Composable
internal fun AnatomyFigureCanvas(
    isBackView: Boolean,
    muscleReadiness: Map<AnatomicalMuscle, MuscleReadinessSnapshot>,
    selectedMuscle: AnatomicalMuscle,
    onSelectMuscle: (AnatomicalMuscle) -> Unit,
    modifier: Modifier = Modifier,
    interactive: Boolean = true
) {
    val vc = VeeryaTheme.colors
    val hitZones = remember(isBackView) {
        if (isBackView) backHitZones() else frontHitZones()
    }

    BoxWithConstraints(modifier = modifier) {
        val canvasModifier = if (interactive) {
            Modifier
                .fillMaxSize()
                .pointerInput(isBackView) {
                    detectTapGestures { tap ->
                        val vw = 240f
                        val vh = 500f
                        val scale = minOf(size.width / vw, size.height / vh) * 0.94f
                        val offsetX = (size.width - vw * scale) / 2f
                        val offsetY = (size.height - vh * scale) / 2f
                        val vx = (tap.x - offsetX) / scale
                        val vy = (tap.y - offsetY) / scale

                        val best = hitZones.minByOrNull { zone ->
                            hypot(vx - zone.centerX, vy - zone.centerY) / zone.radius
                        }
                        if (best != null && hypot(vx - best.centerX, vy - best.centerY) <= best.radius * 1.45f) {
                            onSelectMuscle(best.muscle)
                        }
                    }
                }
        } else {
            Modifier.fillMaxSize()
        }
        Canvas(modifier = canvasModifier) {
            // Virtual anatomical coordinate space: 240 x 500 (head y=20 to feet y=486)
            val vw = 240f
            val vh = 500f
            val scale = minOf(size.width / vw, size.height / vh) * 0.94f
            val ox = (size.width - vw * scale) / 2f
            val oy = (size.height - vh * scale) / 2f

            fun pt(x: Float, y: Float) = Offset(ox + x * scale, oy + y * scale)
            fun sc(v: Float) = v * scale

            // Soft 3D pedestal shadow beneath feet
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(vc.accent.copy(alpha = 0.16f), Color.Transparent),
                    center = pt(120f, 488f),
                    radius = sc(62f)
                ),
                topLeft = pt(58f, 476f),
                size = androidx.compose.ui.geometry.Size(sc(124f), sc(20f))
            )

            // 1. Base 3D-shaded human anatomical silhouette (head to feet, zero clipping)
            drawFullBodySilhouette(
                pt = ::pt,
                sc = ::sc,
                bodyBase = vc.surfaceElevated,
                bodyShadow = vc.surfaceField,
                rimHighlight = vc.foreground.copy(alpha = 0.24f),
                outlineColor = vc.foreground.copy(alpha = 0.34f)
            )

            // 2. Sculpted muscle groups with volumetric 3D gradients driven by readiness & active theme
            fun readinessFill(muscle: AnatomicalMuscle): Triple<Color, Color, Float> {
                val freshness = muscleReadiness[muscle]?.freshnessPercent ?: 100
                return when {
                    freshness >= 80 -> Triple(vc.accent, vc.accent.copy(alpha = 0.55f), 0.92f)
                    freshness >= 45 -> Triple(vc.accent.copy(alpha = 0.48f), vc.muted.copy(alpha = 0.30f), 0.72f)
                    else -> Triple(vc.muted.copy(alpha = 0.22f), vc.surfaceField.copy(alpha = 0.85f), 0.45f)
                }
            }

            fun drawSculptedMuscle(
                muscle: AnatomicalMuscle,
                center: Offset,
                radius: Float,
                buildPath: Path.() -> Unit
            ) {
                val path = Path().apply(buildPath)
                val (peakColor, edgeColor, _) = readinessFill(muscle)
                val isSelected = muscle == selectedMuscle

                // 3D volumetric radial gradient for muscle belly depth
                drawPath(
                    path = path,
                    brush = Brush.radialGradient(
                        colors = listOf(
                            peakColor,
                            edgeColor
                        ),
                        center = Offset(center.x - radius * 0.18f, center.y - radius * 0.22f),
                        radius = radius * 1.45f
                    )
                )

                // Specular muscle fiber ridge highlight
                drawPath(
                    path = path,
                    color = if (isSelected) vc.foreground else vc.foreground.copy(alpha = 0.28f),
                    style = Stroke(
                        width = if (isSelected) sc(2.2f) else sc(1.0f),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }

            if (!isBackView) {
                // ═══ FRONT ANATOMY ═══
                // Upper Chest (clavicular pecs)
                drawSculptedMuscle(AnatomicalMuscle.UPPER_CHEST, pt(102f, 118f), sc(24f)) {
                    moveTo(pt(118f, 110f).x, pt(118f, 110f).y)
                    quadraticTo(pt(96f, 108f).x, pt(96f, 108f).y, pt(82f, 120f).x, pt(82f, 120f).y)
                    quadraticTo(pt(98f, 126f).x, pt(98f, 126f).y, pt(118f, 124f).x, pt(118f, 124f).y)
                    close()
                }
                drawSculptedMuscle(AnatomicalMuscle.UPPER_CHEST, pt(138f, 118f), sc(24f)) {
                    moveTo(pt(122f, 110f).x, pt(122f, 110f).y)
                    quadraticTo(pt(144f, 108f).x, pt(144f, 108f).y, pt(158f, 120f).x, pt(158f, 120f).y)
                    quadraticTo(pt(142f, 126f).x, pt(142f, 126f).y, pt(122f, 124f).x, pt(122f, 124f).y)
                    close()
                }
                // Mid Chest (sternal pecs)
                drawSculptedMuscle(AnatomicalMuscle.MID_CHEST, pt(102f, 138f), sc(28f)) {
                    moveTo(pt(118f, 126f).x, pt(118f, 126f).y)
                    lineTo(pt(83f, 123f).x, pt(83f, 123f).y)
                    quadraticTo(pt(81f, 146f).x, pt(81f, 146f).y, pt(98f, 152f).x, pt(98f, 152f).y)
                    quadraticTo(pt(112f, 152f).x, pt(112f, 152f).y, pt(118f, 145f).x, pt(118f, 145f).y)
                    close()
                }
                drawSculptedMuscle(AnatomicalMuscle.MID_CHEST, pt(138f, 138f), sc(28f)) {
                    moveTo(pt(122f, 126f).x, pt(122f, 126f).y)
                    lineTo(pt(157f, 123f).x, pt(157f, 123f).y)
                    quadraticTo(pt(159f, 146f).x, pt(159f, 146f).y, pt(142f, 152f).x, pt(142f, 152f).y)
                    quadraticTo(pt(128f, 152f).x, pt(128f, 152f).y, pt(122f, 145f).x, pt(122f, 145f).y)
                    close()
                }
                // Front & Side Delts
                drawSculptedMuscle(AnatomicalMuscle.FRONT_DELT, pt(75f, 118f), sc(18f)) {
                    addOval(Rect(pt(65f, 106f), pt(84f, 132f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.FRONT_DELT, pt(165f, 118f), sc(18f)) {
                    addOval(Rect(pt(156f, 106f), pt(175f, 132f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.SIDE_DELT, pt(64f, 122f), sc(16f)) {
                    addOval(Rect(pt(55f, 108f), pt(71f, 138f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.SIDE_DELT, pt(176f, 122f), sc(16f)) {
                    addOval(Rect(pt(169f, 108f), pt(185f, 138f)))
                }
                // Biceps
                drawSculptedMuscle(AnatomicalMuscle.BICEPS, pt(60f, 165f), sc(22f)) {
                    addOval(Rect(pt(49f, 140f), pt(70f, 192f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.BICEPS, pt(180f, 165f), sc(22f)) {
                    addOval(Rect(pt(170f, 140f), pt(191f, 192f)))
                }
                // Forearms
                drawSculptedMuscle(AnatomicalMuscle.FOREARMS, pt(50f, 222f), sc(22f)) {
                    addOval(Rect(pt(39f, 196f), pt(61f, 250f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.FOREARMS, pt(190f, 222f), sc(22f)) {
                    addOval(Rect(pt(179f, 196f), pt(201f, 250f)))
                }
                // Sculpted 6-Pack Abs
                listOf(160f to 178f, 182f to 200f, 204f to 224f).forEach { (y1, y2) ->
                    drawSculptedMuscle(AnatomicalMuscle.ABS, pt(111f, (y1 + y2) / 2f), sc(13f)) {
                        addOval(Rect(pt(103f, y1), pt(118f, y2)))
                    }
                    drawSculptedMuscle(AnatomicalMuscle.ABS, pt(129f, (y1 + y2) / 2f), sc(13f)) {
                        addOval(Rect(pt(122f, y1), pt(137f, y2)))
                    }
                }
                // Obliques
                drawSculptedMuscle(AnatomicalMuscle.OBLIQUES, pt(91f, 195f), sc(22f)) {
                    addOval(Rect(pt(83f, 164f), pt(100f, 226f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.OBLIQUES, pt(149f, 195f), sc(22f)) {
                    addOval(Rect(pt(140f, 164f), pt(157f, 226f)))
                }
                // Quads (Teardrop & Rectus Femoris)
                drawSculptedMuscle(AnatomicalMuscle.QUADS, pt(95f, 306f), sc(42f)) {
                    moveTo(pt(82f, 252f).x, pt(82f, 252f).y)
                    quadraticTo(pt(72f, 310f).x, pt(72f, 310f).y, pt(86f, 366f).x, pt(86f, 366f).y)
                    quadraticTo(pt(106f, 366f).x, pt(106f, 366f).y, pt(114f, 312f).x, pt(114f, 312f).y)
                    quadraticTo(pt(112f, 266f).x, pt(112f, 266f).y, pt(82f, 252f).x, pt(82f, 252f).y)
                    close()
                }
                drawSculptedMuscle(AnatomicalMuscle.QUADS, pt(145f, 306f), sc(42f)) {
                    moveTo(pt(158f, 252f).x, pt(158f, 252f).y)
                    quadraticTo(pt(168f, 310f).x, pt(168f, 310f).y, pt(154f, 366f).x, pt(154f, 366f).y)
                    quadraticTo(pt(134f, 366f).x, pt(134f, 366f).y, pt(126f, 312f).x, pt(126f, 312f).y)
                    quadraticTo(pt(128f, 266f).x, pt(128f, 266f).y, pt(158f, 252f).x, pt(158f, 252f).y)
                    close()
                }
                // Front Calf Silhouette hints
                drawSculptedMuscle(AnatomicalMuscle.CALVES, pt(92f, 418f), sc(22f)) {
                    addOval(Rect(pt(81f, 386f), pt(104f, 452f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.CALVES, pt(148f, 418f), sc(22f)) {
                    addOval(Rect(pt(136f, 386f), pt(159f, 452f)))
                }
            } else {
                // ═══ BACK ANATOMY ═══
                // Upper & Mid Traps (Diamond)
                drawSculptedMuscle(AnatomicalMuscle.TRAPS, pt(120f, 118f), sc(34f)) {
                    moveTo(pt(120f, 82f).x, pt(120f, 82f).y)
                    lineTo(pt(84f, 114f).x, pt(84f, 114f).y)
                    lineTo(pt(108f, 152f).x, pt(108f, 152f).y)
                    lineTo(pt(120f, 166f).x, pt(120f, 166f).y)
                    lineTo(pt(132f, 152f).x, pt(132f, 152f).y)
                    lineTo(pt(156f, 114f).x, pt(156f, 114f).y)
                    close()
                }
                // Rear Delts
                drawSculptedMuscle(AnatomicalMuscle.REAR_DELT, pt(70f, 122f), sc(18f)) {
                    addOval(Rect(pt(58f, 108f), pt(83f, 136f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.REAR_DELT, pt(170f, 122f), sc(18f)) {
                    addOval(Rect(pt(157f, 108f), pt(182f, 136f)))
                }
                // Wide V-Taper Lats
                drawSculptedMuscle(AnatomicalMuscle.LATS, pt(94f, 174f), sc(36f)) {
                    moveTo(pt(78f, 138f).x, pt(78f, 138f).y)
                    quadraticTo(pt(74f, 184f).x, pt(74f, 184f).y, pt(98f, 224f).x, pt(98f, 224f).y)
                    lineTo(pt(116f, 212f).x, pt(116f, 212f).y)
                    lineTo(pt(112f, 156f).x, pt(112f, 156f).y)
                    close()
                }
                drawSculptedMuscle(AnatomicalMuscle.LATS, pt(146f, 174f), sc(36f)) {
                    moveTo(pt(162f, 138f).x, pt(162f, 138f).y)
                    quadraticTo(pt(166f, 184f).x, pt(166f, 184f).y, pt(142f, 224f).x, pt(142f, 224f).y)
                    lineTo(pt(124f, 212f).x, pt(124f, 212f).y)
                    lineTo(pt(128f, 156f).x, pt(128f, 156f).y)
                    close()
                }
                // Triceps (Horseshoe)
                drawSculptedMuscle(AnatomicalMuscle.TRICEPS, pt(59f, 165f), sc(22f)) {
                    addOval(Rect(pt(48f, 140f), pt(70f, 192f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.TRICEPS, pt(181f, 165f), sc(22f)) {
                    addOval(Rect(pt(170f, 140f), pt(192f, 192f)))
                }
                // Posterior Forearms
                drawSculptedMuscle(AnatomicalMuscle.FOREARMS, pt(50f, 222f), sc(22f)) {
                    addOval(Rect(pt(39f, 196f), pt(61f, 250f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.FOREARMS, pt(190f, 222f), sc(22f)) {
                    addOval(Rect(pt(179f, 196f), pt(201f, 250f)))
                }
                // Glutes
                drawSculptedMuscle(AnatomicalMuscle.GLUTES, pt(100f, 258f), sc(28f)) {
                    addOval(Rect(pt(80f, 232f), pt(118f, 286f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.GLUTES, pt(140f, 258f), sc(28f)) {
                    addOval(Rect(pt(122f, 232f), pt(160f, 286f)))
                }
                // Hamstrings
                drawSculptedMuscle(AnatomicalMuscle.HAMSTRINGS, pt(95f, 330f), sc(34f)) {
                    addOval(Rect(pt(79f, 290f), pt(112f, 372f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.HAMSTRINGS, pt(145f, 330f), sc(34f)) {
                    addOval(Rect(pt(128f, 290f), pt(161f, 372f)))
                }
                // Gastrocnemius / Calves
                drawSculptedMuscle(AnatomicalMuscle.CALVES, pt(93f, 418f), sc(26f)) {
                    addOval(Rect(pt(80f, 382f), pt(106f, 454f)))
                }
                drawSculptedMuscle(AnatomicalMuscle.CALVES, pt(147f, 418f), sc(26f)) {
                    addOval(Rect(pt(134f, 382f), pt(160f, 454f)))
                }
            }
        }
    }
}

private fun DrawScope.drawFullBodySilhouette(
    pt: (Float, Float) -> Offset,
    sc: (Float) -> Float,
    bodyBase: Color,
    bodyShadow: Color,
    rimHighlight: Color,
    outlineColor: Color
) {
    // Head + Neck
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(bodyBase, bodyShadow),
            center = pt(114f, 42f),
            radius = sc(32f)
        ),
        topLeft = pt(99f, 18f),
        size = androidx.compose.ui.geometry.Size(sc(42f), sc(54f))
    )
    drawOval(
        color = outlineColor,
        topLeft = pt(99f, 18f),
        size = androidx.compose.ui.geometry.Size(sc(42f), sc(54f)),
        style = Stroke(width = sc(1.4f))
    )

    // Full symmetric torso, arms, hands, legs & feet silhouette
    val silhouette = Path().apply {
        moveTo(pt(109f, 70f).x, pt(109f, 70f).y)
        lineTo(pt(105f, 92f).x, pt(105f, 92f).y)
        lineTo(pt(64f, 108f).x, pt(64f, 108f).y)
        // Left arm to hand
        lineTo(pt(47f, 182f).x, pt(47f, 182f).y)
        lineTo(pt(34f, 256f).x, pt(34f, 256f).y)
        lineTo(pt(46f, 272f).x, pt(46f, 272f).y)
        lineTo(pt(58f, 256f).x, pt(58f, 256f).y)
        lineTo(pt(76f, 160f).x, pt(76f, 160f).y)
        // Left waist & leg to foot
        lineTo(pt(84f, 224f).x, pt(84f, 224f).y)
        lineTo(pt(74f, 306f).x, pt(74f, 306f).y)
        lineTo(pt(80f, 386f).x, pt(80f, 386f).y)
        lineTo(pt(82f, 472f).x, pt(82f, 472f).y)
        lineTo(pt(72f, 486f).x, pt(72f, 486f).y)
        lineTo(pt(104f, 486f).x, pt(104f, 486f).y)
        lineTo(pt(104f, 466f).x, pt(104f, 466f).y)
        lineTo(pt(112f, 370f).x, pt(112f, 370f).y)
        lineTo(pt(120f, 276f).x, pt(120f, 276f).y)
        // Right leg to foot
        lineTo(pt(128f, 370f).x, pt(128f, 370f).y)
        lineTo(pt(136f, 466f).x, pt(136f, 466f).y)
        lineTo(pt(136f, 486f).x, pt(136f, 486f).y)
        lineTo(pt(168f, 486f).x, pt(168f, 486f).y)
        lineTo(pt(158f, 472f).x, pt(158f, 472f).y)
        lineTo(pt(160f, 386f).x, pt(160f, 386f).y)
        lineTo(pt(166f, 306f).x, pt(166f, 306f).y)
        lineTo(pt(156f, 224f).x, pt(156f, 224f).y)
        // Right arm to hand
        lineTo(pt(164f, 160f).x, pt(164f, 160f).y)
        lineTo(pt(182f, 256f).x, pt(182f, 256f).y)
        lineTo(pt(194f, 272f).x, pt(194f, 272f).y)
        lineTo(pt(206f, 256f).x, pt(206f, 256f).y)
        lineTo(pt(193f, 182f).x, pt(193f, 182f).y)
        lineTo(pt(176f, 108f).x, pt(176f, 108f).y)
        lineTo(pt(135f, 92f).x, pt(135f, 92f).y)
        lineTo(pt(131f, 70f).x, pt(131f, 70f).y)
        close()
    }

    drawPath(
        path = silhouette,
        brush = Brush.horizontalGradient(
            colors = listOf(bodyShadow, bodyBase, bodyBase, bodyShadow),
            startX = pt(34f, 0f).x,
            endX = pt(206f, 0f).x
        )
    )
    drawPath(
        path = silhouette,
        color = outlineColor,
        style = Stroke(width = sc(1.4f), join = StrokeJoin.Round, cap = StrokeCap.Round)
    )
    // Centerline 3D anatomical sternum/spine ridge
    drawLine(
        color = rimHighlight,
        start = pt(120f, 104f),
        end = pt(120f, 232f),
        strokeWidth = sc(1.0f)
    )
}

private fun frontHitZones(): List<MuscleHitZone> = listOf(
    MuscleHitZone(AnatomicalMuscle.UPPER_CHEST, 120f, 118f, 32f),
    MuscleHitZone(AnatomicalMuscle.MID_CHEST, 120f, 140f, 34f),
    MuscleHitZone(AnatomicalMuscle.FRONT_DELT, 76f, 118f, 22f),
    MuscleHitZone(AnatomicalMuscle.FRONT_DELT, 164f, 118f, 22f),
    MuscleHitZone(AnatomicalMuscle.SIDE_DELT, 62f, 124f, 20f),
    MuscleHitZone(AnatomicalMuscle.SIDE_DELT, 178f, 124f, 20f),
    MuscleHitZone(AnatomicalMuscle.BICEPS, 59f, 166f, 24f),
    MuscleHitZone(AnatomicalMuscle.BICEPS, 181f, 166f, 24f),
    MuscleHitZone(AnatomicalMuscle.FOREARMS, 50f, 222f, 24f),
    MuscleHitZone(AnatomicalMuscle.FOREARMS, 190f, 222f, 24f),
    MuscleHitZone(AnatomicalMuscle.ABS, 120f, 192f, 28f),
    MuscleHitZone(AnatomicalMuscle.OBLIQUES, 90f, 195f, 22f),
    MuscleHitZone(AnatomicalMuscle.OBLIQUES, 150f, 195f, 22f),
    MuscleHitZone(AnatomicalMuscle.QUADS, 94f, 310f, 38f),
    MuscleHitZone(AnatomicalMuscle.QUADS, 146f, 310f, 38f),
    MuscleHitZone(AnatomicalMuscle.CALVES, 92f, 418f, 26f),
    MuscleHitZone(AnatomicalMuscle.CALVES, 148f, 418f, 26f)
)

private fun backHitZones(): List<MuscleHitZone> = listOf(
    MuscleHitZone(AnatomicalMuscle.TRAPS, 120f, 122f, 34f),
    MuscleHitZone(AnatomicalMuscle.REAR_DELT, 70f, 122f, 22f),
    MuscleHitZone(AnatomicalMuscle.REAR_DELT, 170f, 122f, 22f),
    MuscleHitZone(AnatomicalMuscle.LATS, 94f, 176f, 32f),
    MuscleHitZone(AnatomicalMuscle.LATS, 146f, 176f, 32f),
    MuscleHitZone(AnatomicalMuscle.TRICEPS, 59f, 166f, 24f),
    MuscleHitZone(AnatomicalMuscle.TRICEPS, 181f, 166f, 24f),
    MuscleHitZone(AnatomicalMuscle.FOREARMS, 50f, 222f, 24f),
    MuscleHitZone(AnatomicalMuscle.FOREARMS, 190f, 222f, 24f),
    MuscleHitZone(AnatomicalMuscle.GLUTES, 100f, 258f, 28f),
    MuscleHitZone(AnatomicalMuscle.GLUTES, 140f, 258f, 28f),
    MuscleHitZone(AnatomicalMuscle.HAMSTRINGS, 95f, 330f, 34f),
    MuscleHitZone(AnatomicalMuscle.HAMSTRINGS, 145f, 330f, 34f),
    MuscleHitZone(AnatomicalMuscle.CALVES, 93f, 418f, 28f),
    MuscleHitZone(AnatomicalMuscle.CALVES, 147f, 418f, 28f)
)

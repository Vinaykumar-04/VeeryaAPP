package com.example.ui.components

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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.LocalVeeryaHaptics

private val SilhouetteBaseSlate = Color(0xFF2A2A2A)
private val SilhouetteContour = Color(0xFF3A3A3F)
private val ActiveCrimson = Color(0xFFE50914)
private val ActiveCrimsonGlass = Color(0x1FE50914) // rgba(229, 9, 20, 0.12)
private val InactiveMuscleShade = Color(0xFF4A1518)
private val InactiveLabelGray = Color(0xFF8E8E93)

/**
 * Horizontal row of Anatomical Muscle Selector Cards for the Exercise Library:
 * `All`, `Chest`, `Back`, `Shoulders`, `Arms`, `Legs`, `Core`.
 *
 * Uses anterior view for All/Chest/Shoulders/Arms/Legs/Core and posterior rear view for Back.
 */
@Composable
fun AnatomicalMuscleFilterRow(
    muscles: List<String>,
    selectedMuscle: String,
    onSelectMuscle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalVeeryaHaptics.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("anatomical_muscle_filter_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        muscles.forEach { muscle ->
            AnatomicalMuscleCard(
                muscle = muscle,
                selected = selectedMuscle == muscle,
                onClick = {
                    haptics.select()
                    onSelectMuscle(muscle)
                }
            )
        }
    }
}

@Composable
private fun AnatomicalMuscleCard(
    muscle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.94f
            selected -> 1.02f
            else -> 1f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "muscle_card_scale_$muscle"
    )
    val bgColor by animateColorAsState(
        targetValue = if (selected) ActiveCrimsonGlass else Color.Black,
        animationSpec = tween(200),
        label = "muscle_card_bg_$muscle"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) ActiveCrimson else Color.Transparent,
        animationSpec = tween(200),
        label = "muscle_card_border_$muscle"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else InactiveLabelGray,
        animationSpec = tween(180),
        label = "muscle_card_label_$muscle"
    )
    val muscleHighlightColor by animateColorAsState(
        targetValue = if (selected) ActiveCrimson else InactiveMuscleShade,
        animationSpec = tween(220),
        label = "muscle_card_fill_$muscle"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (selected) 0.42f else 0f,
        animationSpec = tween(220),
        label = "muscle_card_glow_$muscle"
    )

    val cardShape = RoundedCornerShape(16.dp)
    Column(
        modifier = Modifier
            .width(74.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(cardShape)
            .background(bgColor)
            .border(BorderStroke(1.dp, borderColor), cardShape)
            .testTag("library_muscle_${muscle.lowercase()}")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Canvas(
            modifier = Modifier.size(width = 50.dp, height = 62.dp)
        ) {
            drawAnatomicalMiniFigure(
                muscleGroup = muscle,
                highlightColor = muscleHighlightColor,
                glowAlpha = glowAlpha
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = muscle,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

private fun DrawScope.drawAnatomicalMiniFigure(
    muscleGroup: String,
    highlightColor: Color,
    glowAlpha: Float
) {
    val w = size.width
    val h = size.height
    val cx = w * 0.5f
    val isPosterior = muscleGroup.equals("Back", ignoreCase = true)

    // Subtle radial crimson aura behind active target area
    if (glowAlpha > 0.01f) {
        val glowCenter = when (muscleGroup) {
            "Chest", "Back" -> Offset(cx, h * 0.34f)
            "Shoulders" -> Offset(cx, h * 0.25f)
            "Arms" -> Offset(cx, h * 0.37f)
            "Core" -> Offset(cx, h * 0.46f)
            "Legs" -> Offset(cx, h * 0.72f)
            else -> Offset(cx, h * 0.46f)
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ActiveCrimson.copy(alpha = glowAlpha),
                    Color.Transparent
                ),
                center = glowCenter,
                radius = w * 0.56f
            ),
            radius = w * 0.56f,
            center = glowCenter
        )
    }

    // 1. Head & Neck
    val headR = w * 0.115f
    drawCircle(
        color = SilhouetteBaseSlate,
        radius = headR,
        center = Offset(cx, h * 0.105f)
    )
    drawCircle(
        color = SilhouetteContour,
        radius = headR,
        center = Offset(cx, h * 0.105f),
        style = Stroke(width = w * 0.022f)
    )
    drawRoundRect(
        color = SilhouetteBaseSlate,
        topLeft = Offset(cx - w * 0.055f, h * 0.175f),
        size = Size(w * 0.11f, h * 0.065f),
        cornerRadius = CornerRadius(w * 0.03f, w * 0.03f)
    )

    // 2. Torso V-taper silhouette
    val torsoPath = Path().apply {
        moveTo(cx - w * 0.24f, h * 0.245f)
        quadraticTo(cx, h * 0.21f, cx + w * 0.24f, h * 0.245f)
        lineTo(cx + w * 0.195f, h * 0.40f)
        lineTo(cx + w * 0.145f, h * 0.545f)
        lineTo(cx - w * 0.145f, h * 0.545f)
        lineTo(cx - w * 0.195f, h * 0.40f)
        close()
    }
    drawPath(torsoPath, color = SilhouetteBaseSlate)
    drawPath(torsoPath, color = SilhouetteContour, style = Stroke(width = w * 0.022f))

    // 3. Arms (upper arm + forearm)
    val leftShoulder = Offset(cx - w * 0.24f, h * 0.265f)
    val rightShoulder = Offset(cx + w * 0.24f, h * 0.265f)
    val leftElbow = Offset(cx - w * 0.305f, h * 0.415f)
    val rightElbow = Offset(cx + w * 0.305f, h * 0.415f)
    val leftWrist = Offset(cx - w * 0.335f, h * 0.56f)
    val rightWrist = Offset(cx + w * 0.335f, h * 0.56f)

    drawLine(SilhouetteBaseSlate, leftShoulder, leftElbow, strokeWidth = w * 0.115f, cap = StrokeCap.Round)
    drawLine(SilhouetteBaseSlate, rightShoulder, rightElbow, strokeWidth = w * 0.115f, cap = StrokeCap.Round)
    drawLine(SilhouetteBaseSlate, leftElbow, leftWrist, strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    drawLine(SilhouetteBaseSlate, rightElbow, rightWrist, strokeWidth = w * 0.09f, cap = StrokeCap.Round)

    // 4. Pelvis & Legs (thighs + calves)
    val leftHip = Offset(cx - w * 0.105f, h * 0.555f)
    val rightHip = Offset(cx + w * 0.105f, h * 0.555f)
    val leftKnee = Offset(cx - w * 0.125f, h * 0.74f)
    val rightKnee = Offset(cx + w * 0.125f, h * 0.74f)
    val leftAnkle = Offset(cx - w * 0.115f, h * 0.925f)
    val rightAnkle = Offset(cx + w * 0.115f, h * 0.925f)

    drawLine(SilhouetteBaseSlate, leftHip, leftKnee, strokeWidth = w * 0.145f, cap = StrokeCap.Round)
    drawLine(SilhouetteBaseSlate, rightHip, rightKnee, strokeWidth = w * 0.145f, cap = StrokeCap.Round)
    drawLine(SilhouetteBaseSlate, leftKnee, leftAnkle, strokeWidth = w * 0.105f, cap = StrokeCap.Round)
    drawLine(SilhouetteBaseSlate, rightKnee, rightAnkle, strokeWidth = w * 0.105f, cap = StrokeCap.Round)

    // 5. Muscle Group Overlays
    if (isPosterior) {
        // Posterior rear-view Back anatomy: upper traps + broad lats + rear delts + mid spine line
        val upperTraps = Path().apply {
            moveTo(cx, h * 0.205f)
            lineTo(cx - w * 0.17f, h * 0.265f)
            lineTo(cx, h * 0.345f)
            lineTo(cx + w * 0.17f, h * 0.265f)
            close()
        }
        drawPath(upperTraps, color = highlightColor)

        // Left & Right Lat Wings
        val leftLat = Path().apply {
            moveTo(cx - w * 0.205f, h * 0.295f)
            lineTo(cx - w * 0.03f, h * 0.33f)
            lineTo(cx - w * 0.045f, h * 0.495f)
            lineTo(cx - w * 0.155f, h * 0.44f)
            close()
        }
        val rightLat = Path().apply {
            moveTo(cx + w * 0.205f, h * 0.295f)
            lineTo(cx + w * 0.03f, h * 0.33f)
            lineTo(cx + w * 0.045f, h * 0.495f)
            lineTo(cx + w * 0.155f, h * 0.44f)
            close()
        }
        drawPath(leftLat, color = highlightColor)
        drawPath(rightLat, color = highlightColor)

        // Subtle spine groove & rear glute contours to signal posterior view immediately
        drawLine(
            color = Color.Black.copy(alpha = 0.45f),
            start = Offset(cx, h * 0.24f),
            end = Offset(cx, h * 0.51f),
            strokeWidth = w * 0.024f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = SilhouetteContour,
            start = Offset(cx - w * 0.12f, h * 0.56f),
            end = Offset(cx + w * 0.12f, h * 0.56f),
            strokeWidth = w * 0.02f
        )
    } else {
        // Anterior views
        val highlightAll = muscleGroup.equals("All", ignoreCase = true)

        if (highlightAll || muscleGroup.equals("Chest", ignoreCase = true)) {
            val leftPec = Path().apply {
                moveTo(cx - w * 0.19f, h * 0.268f)
                lineTo(cx - w * 0.02f, h * 0.275f)
                lineTo(cx - w * 0.025f, h * 0.365f)
                quadraticTo(cx - w * 0.125f, h * 0.385f, cx - w * 0.185f, h * 0.34f)
                close()
            }
            val rightPec = Path().apply {
                moveTo(cx + w * 0.19f, h * 0.268f)
                lineTo(cx + w * 0.02f, h * 0.275f)
                lineTo(cx + w * 0.025f, h * 0.365f)
                quadraticTo(cx + w * 0.125f, h * 0.385f, cx + w * 0.185f, h * 0.34f)
                close()
            }
            drawPath(leftPec, color = highlightColor)
            drawPath(rightPec, color = highlightColor)
        }

        if (highlightAll || muscleGroup.equals("Shoulders", ignoreCase = true)) {
            drawOval(
                color = highlightColor,
                topLeft = Offset(cx - w * 0.315f, h * 0.225f),
                size = Size(w * 0.135f, h * 0.105f)
            )
            drawOval(
                color = highlightColor,
                topLeft = Offset(cx + w * 0.18f, h * 0.225f),
                size = Size(w * 0.135f, h * 0.105f)
            )
        }

        if (highlightAll || muscleGroup.equals("Arms", ignoreCase = true)) {
            drawLine(
                color = highlightColor,
                start = Offset(cx - w * 0.265f, h * 0.305f),
                end = Offset(cx - w * 0.315f, h * 0.47f),
                strokeWidth = w * 0.105f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = highlightColor,
                start = Offset(cx + w * 0.265f, h * 0.305f),
                end = Offset(cx + w * 0.315f, h * 0.47f),
                strokeWidth = w * 0.105f,
                cap = StrokeCap.Round
            )
        }

        if (highlightAll || muscleGroup.equals("Core", ignoreCase = true)) {
            // Sculpted 6-pack abs + obliques
            val abW = w * 0.07f
            val abH = h * 0.038f
            val gapX = w * 0.015f
            listOf(0.39f, 0.44f, 0.49f).forEach { rowY ->
                drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(cx - abW - gapX, h * rowY),
                    size = Size(abW, abH),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
                drawRoundRect(
                    color = highlightColor,
                    topLeft = Offset(cx + gapX, h * rowY),
                    size = Size(abW, abH),
                    cornerRadius = CornerRadius(w * 0.02f, w * 0.02f)
                )
            }
        }

        if (highlightAll || muscleGroup.equals("Legs", ignoreCase = true)) {
            drawLine(
                color = highlightColor,
                start = Offset(cx - w * 0.105f, h * 0.57f),
                end = Offset(cx - w * 0.125f, h * 0.725f),
                strokeWidth = w * 0.13f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = highlightColor,
                start = Offset(cx + w * 0.105f, h * 0.57f),
                end = Offset(cx + w * 0.125f, h * 0.725f),
                strokeWidth = w * 0.13f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = highlightColor.copy(alpha = 0.85f),
                start = Offset(cx - w * 0.122f, h * 0.775f),
                end = Offset(cx - w * 0.115f, h * 0.895f),
                strokeWidth = w * 0.088f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = highlightColor.copy(alpha = 0.85f),
                start = Offset(cx + w * 0.122f, h * 0.775f),
                end = Offset(cx + w * 0.115f, h * 0.895f),
                strokeWidth = w * 0.088f,
                cap = StrokeCap.Round
            )
        }
    }
}

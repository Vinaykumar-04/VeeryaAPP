package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.LocalVeeryaHaptics

private val CapsuleTopFrost = Color(0xFF25262A)
private val CapsuleBottomFrost = Color(0xFF17181B)
private val CapsuleBorderFrost = Color(0xFF34363C)
private val InactiveLabelSlate = Color(0xFF96989E)

/**
 * Rebuilt Horizontal 3D Anatomical Muscle Selector Strip modeled directly on the user's reference:
 * - Sculpted 3D volumetric matte-slate human mannequins with luminous highlighted target muscles.
 * - Tall rounded vertical dark-frosted capsule (`28.dp` radius) framing ONLY the active muscle card.
 * - Frameless pitch-black inactive items with crisp muted labels.
 * - Anterior 3D orientation for All / Chest / Shoulders / Legs / Core; Posterior 3D orientation for Back / Arms.
 */
@Composable
fun AnatomicalMuscleFilterRow(
    muscles: List<String>,
    selectedMuscle: String,
    onSelectMuscle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalVeeryaHaptics.current
    androidx.compose.foundation.layout.Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 2.dp)
            .testTag("anatomical_muscle_filter_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        muscles.forEach { muscle ->
            Anatomical3DMuscleCard(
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
private fun Anatomical3DMuscleCard(
    muscle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.94f
            selected -> 1.0f
            else -> 0.98f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "muscle_3d_scale_$muscle"
    )
    val glowIntensity by animateFloatAsState(
        targetValue = if (selected) 1f else 0.78f,
        animationSpec = tween(220),
        label = "muscle_3d_glow_$muscle"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) Color.White else InactiveLabelSlate,
        animationSpec = tween(180),
        label = "muscle_3d_label_$muscle"
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) CapsuleBorderFrost else Color.Transparent,
        animationSpec = tween(200),
        label = "muscle_3d_border_$muscle"
    )

    val regions = remember(muscle) { filterCategoryToRegions(muscle) }
    val yaw = remember(muscle) { defaultYawForCategory(muscle) }
    val capsuleShape = RoundedCornerShape(28.dp)

    val containerModifier = if (selected) {
        Modifier
            .clip(capsuleShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(CapsuleTopFrost, CapsuleBottomFrost)
                )
            )
            .border(BorderStroke(1.dp, borderColor), capsuleShape)
    } else {
        Modifier
            .clip(capsuleShape)
            .background(Color.Transparent)
    }

    Column(
        modifier = Modifier
            .width(92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(containerModifier)
            .testTag("library_muscle_${muscle.lowercase()}")
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 6.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(width = 72.dp, height = 104.dp),
            contentAlignment = Alignment.Center
        ) {
            Anatomical3DMannequinCanvas(
                primaryRegions = regions,
                yawDegrees = yaw,
                pitchDegrees = 3f,
                activeGlowIntensity = glowIntensity,
                showFloorShadow = false,
                showStudioBackdropGlow = selected && regions.isNotEmpty(),
                modifier = Modifier.size(width = 72.dp, height = 104.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = muscle,
            style = MaterialTheme.typography.labelLarge,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

package com.example.ui.components

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.VeeryaTheme

/**
 * Dedicated Frosted Glass surface reserved STRICTLY for completion & confirmation pop-up messages
 * (e.g., "You have completed your workout", daily target completions, and Bonus Session confirmation).
 * Regular cards and screens intentionally keep the solid Veerya OLED aesthetic.
 */
@Composable
fun FrostedGlassPopupSurface(
    accentColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    contentPadding: PaddingValues = PaddingValues(24.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val vc = VeeryaTheme.colors
    val shape = RoundedCornerShape(cornerRadius)

    val frostedBaseBrush = if (vc.isDark) {
        Brush.linearGradient(
            colors = listOf(
                com.example.ui.theme.StudioPalette.FrostDarkTop,
                com.example.ui.theme.StudioPalette.FrostDarkMid,
                com.example.ui.theme.StudioPalette.FrostDarkBottom
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                com.example.ui.theme.StudioPalette.FrostLightTop,
                com.example.ui.theme.StudioPalette.FrostLightMid,
                com.example.ui.theme.StudioPalette.FrostLightBottom
            )
        )
    }

    val specularRimBrush = Brush.linearGradient(
        colors = listOf(
            vc.onMedia.copy(alpha = if (vc.isDark) 0.52f else 0.92f),
            accentColor.copy(alpha = if (vc.isDark) 0.48f else 0.36f),
            vc.onMedia.copy(alpha = if (vc.isDark) 0.16f else 0.55f)
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .border(BorderStroke(1.25.dp, specularRimBrush), shape)
    ) {
        // Frosted mist backdrop layer (blurred on Android 12+ without softening foreground text)
        Box(
            modifier = Modifier
                .matchParentSize()
                .then(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Modifier.blur(26.dp) else Modifier)
                .background(frostedBaseBrush)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                // Top-left luminous frost diffusion bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vc.onMedia.copy(alpha = if (vc.isDark) 0.22f else 0.55f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.10f),
                        radius = size.maxDimension * 0.65f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.10f),
                    radius = size.maxDimension * 0.65f
                )
                // Subtle accent frost refraction on bottom-right
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (vc.isDark) 0.24f else 0.16f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.85f, size.height * 0.88f),
                        radius = size.maxDimension * 0.62f
                    ),
                    center = Offset(size.width * 0.85f, size.height * 0.88f),
                    radius = size.maxDimension * 0.62f
                )
            }
        }

        // Crisp translucent top frost sheen highlight
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            vc.onMedia.copy(alpha = if (vc.isDark) 0.12f else 0.32f),
                            Color.Transparent,
                            vc.mediaScrim.copy(alpha = if (vc.isDark) 0.14f else 0.03f)
                        )
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Frosted Glass confirmation pop-up asking whether the user wants to start the next split day
 * early as a Bonus Session after already completing today's scheduled workout.
 */
@Composable
fun FrostedBonusSessionDialog(
    completedDayTitle: String,
    nextDayNumber: Int,
    nextDayTitle: String,
    onStayRested: () -> Unit,
    onConfirmBonusSession: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    Dialog(
        onDismissRequest = onStayRested,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        FrostedGlassPopupSurface(
            accentColor = vc.accent,
            cornerRadius = 28.dp,
            contentPadding = PaddingValues(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 360.dp)
                .padding(horizontal = 24.dp)
                .testTag("frosted_bonus_session_dialog")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(vc.accent.copy(alpha = 0.20f))
                        .border(BorderStroke(1.dp, vc.accent.copy(alpha = 0.55f)), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "Bonus session",
                        tint = vc.accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "BONUS SESSION?",
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 1.4.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = vc.accent
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "You already finished $completedDayTitle today",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = ClaudeSerifFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (vc.isDark) vc.onMedia else vc.foreground,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Recovery builds strength. Would you like to unlock Day $nextDayNumber ($nextDayTitle) early as a bonus session today?",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (vc.isDark) vc.onMedia.copy(alpha = 0.78f) else vc.muted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            onStayRested()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (vc.isDark) vc.onMedia.copy(alpha = 0.10f) else vc.surfaceField,
                        border = BorderStroke(
                            1.dp,
                            if (vc.isDark) vc.onMedia.copy(alpha = 0.24f) else vc.border
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp)
                            .testTag("bonus_session_cancel_button")
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                            Text(
                                text = "Stay Rested",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (vc.isDark) vc.onMedia else vc.foreground
                            )
                        }
                    }

                    PrimaryAccentButton(
                        text = "Start Day $nextDayNumber",
                        onClick = {
                            haptics.milestone()
                            onConfirmBonusSession()
                        },
                        modifier = Modifier
                            .weight(1.15f)
                            .testTag("bonus_session_confirm_button")
                    )
                }
            }
        }
    }
}

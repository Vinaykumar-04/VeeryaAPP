package com.example.ui.components

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.TapasyaCrimson
import com.example.ui.theme.TapasyaGold
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure OLED black canvas (#000000) in dark mode with crisp optical caustic blooms
 * so zero-frost Glossy Glass cards visibly catch, refract, and disperse depth without muddiness.
 */
@Composable
fun AmbientBackground(modifier: Modifier = Modifier) {
    val vc = VeeryaTheme.colors
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(vc.background)
    ) {
        if (!vc.zenMode && vc.ambientGlowEnabled && vc.glassIntensity > 0.2f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Top-right primary crimson caustic bloom for glossy refraction
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vc.auraPrimary,
                            vc.auraPrimary.copy(alpha = vc.auraPrimary.alpha * 0.32f),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.86f, h * 0.09f),
                        radius = w * 0.84f
                    ),
                    radius = w * 0.84f,
                    center = Offset(w * 0.86f, h * 0.09f)
                )
                // Upper-left crisp prism silver-cyan light source for dispersion 19 edge catch
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vc.auraSecondary,
                            vc.dispersionCool.copy(alpha = (if (vc.isDark) 0.055f else 0.04f) * vc.glassRefraction),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.12f, h * 0.22f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.12f, h * 0.22f)
                )
                // Mid-right subtle optical light ribbon for scrolling cards to refract across
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vc.dispersionWarm.copy(alpha = (if (vc.isDark) 0.075f else 0.04f) * vc.glassRefraction),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.92f, h * 0.54f),
                        radius = w * 0.66f
                    ),
                    radius = w * 0.66f,
                    center = Offset(w * 0.92f, h * 0.54f)
                )
                // Bottom-left horizon glow behind floating glossy pill dock
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vc.auraPrimary.copy(alpha = vc.auraPrimary.alpha * 0.85f),
                            vc.dispersionCool.copy(alpha = (if (vc.isDark) 0.04f else 0.03f) * vc.glassDispersion),
                            Color.Transparent
                        ),
                        center = Offset(w * 0.24f, h * 0.91f),
                        radius = w * 0.78f
                    ),
                    radius = w * 0.78f,
                    center = Offset(w * 0.24f, h * 0.91f)
                )
            }
        }
    }
}

/**
 * Shared Glossy Glass optical overlay:
 * - Zero Frost (0% milky haze; crystal-clear specular sheen)
 * - 50% Refraction (curved internal lens sheen + bright meniscus rim bend)
 * - 20% Depth (crisp upper-left glass thickness bevel + lower-right recessed depth shadow)
 * - Dispersion 19 (chromatic cyan/rose spectral edge split along refracted bevels)
 */
@Composable
fun GlossyGlassOpticalOverlay(
    cornerRadius: Dp,
    accentHighlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    if (vc.zenMode || vc.glassIntensity <= 0.15f) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 2f || h <= 2f) return@Canvas

        val refraction = vc.glassRefraction.coerceIn(0f, 1f)   // 0.50 default
        val depth = vc.glassDepth.coerceIn(0f, 1f)             // 0.20 default
        val dispersion = vc.glassDispersion.coerceIn(0f, 0.40f)// 0.19 default
        val frost = vc.glassFrost.coerceIn(0f, 1f)             // 0.00 default
        val rPx = cornerRadius.toPx().coerceAtMost(minOf(w, h) * 0.5f)
        val strokePx = 1.dp.toPx()

        // Optional Satin Frost veil (0% by default = crystal-clear glossy glass)
        if (frost > 0.01f) {
            drawRoundRect(
                color = (if (vc.isDark) com.example.ui.theme.StudioPalette.StageSlateBright else vc.onMedia)
                    .copy(alpha = (if (vc.isDark) 0.14f else 0.48f) * frost),
                size = Size(w, h),
                cornerRadius = CornerRadius(rPx)
            )
        }

        // 1. ZERO-FROST GLOSSY MIRROR SHEEN (crisp liquid-crystal diagonal specular reflection without washing out text)
        val sheenHeight = (h * (0.26f + 0.16f * refraction)).coerceIn(20.dp.toPx(), 78.dp.toPx())
        drawRect(
            brush = Brush.linearGradient(
                colorStops = arrayOf(
                    0.00f to vc.onMedia.copy(alpha = (if (vc.isDark) 0.13f else 0.62f) * refraction),
                    0.26f to vc.onMedia.copy(alpha = (if (vc.isDark) 0.05f else 0.28f) * refraction),
                    0.56f to Color.Transparent,
                    1.00f to Color.Transparent
                ),
                start = Offset(w * 0.12f, 0f),
                end = Offset(w * 0.42f, sheenHeight * 1.35f)
            ),
            size = Size(w, sheenHeight)
        )

        // 2. 50% REFRACTION LENS CAUSTIC (curved internal light bend at top-left & bottom-right corners)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    vc.onMedia.copy(alpha = (if (vc.isDark) 0.10f else 0.45f) * refraction),
                    vc.dispersionCool.copy(alpha = (if (vc.isDark) 0.07f else 0.12f) * dispersion),
                    Color.Transparent
                ),
                center = Offset(w * 0.14f, h * 0.06f),
                radius = maxOf(w, h) * 0.52f
            ),
            radius = maxOf(w, h) * 0.52f,
            center = Offset(w * 0.14f, h * 0.06f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (accentHighlight) vc.accent else vc.dispersionWarm)
                        .copy(alpha = (if (vc.isDark) 0.11f else 0.10f) * (refraction * 0.6f + dispersion)),
                    Color.Transparent
                ),
                center = Offset(w * 0.88f, h * 0.94f),
                radius = maxOf(w, h) * 0.48f
            ),
            radius = maxOf(w, h) * 0.48f,
            center = Offset(w * 0.88f, h * 0.94f)
        )

        // 3. DISPERSION 19 CHROMATIC PRISM SPLIT (micro-shifted cyan & warm crimson inner bevels)
        val dispShift = (1.35f + dispersion * 4.5f).dp.toPx().coerceAtMost(2.6.dp.toPx())
        val dispAlpha = ((if (vc.isDark) 0.34f else 0.26f) * (dispersion / 0.19f)).coerceIn(0.08f, 0.46f)

        // Cool cyan spectral fringe (shifted slightly down-left from outer bevel)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    vc.dispersionCool.copy(alpha = dispAlpha),
                    Color.Transparent,
                    Color.Transparent,
                    vc.dispersionCool.copy(alpha = dispAlpha * 0.45f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(dispShift * 0.45f, dispShift * 0.75f),
            size = Size((w - dispShift * 0.9f).coerceAtLeast(1f), (h - dispShift * 1.5f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((rPx - dispShift * 0.4f).coerceAtLeast(2f)),
            style = Stroke(width = 0.9.dp.toPx())
        )

        // Warm rose/crimson spectral fringe (shifted slightly up-right along opposing refracted edge)
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    vc.dispersionWarm.copy(alpha = dispAlpha * 0.85f),
                    (if (accentHighlight) vc.accent else vc.dispersionWarm).copy(alpha = dispAlpha * 1.05f)
                ),
                start = Offset(0f, 0f),
                end = Offset(w, h)
            ),
            topLeft = Offset(dispShift * 0.55f, dispShift * 0.45f),
            size = Size((w - dispShift * 1.1f).coerceAtLeast(1f), (h - dispShift * 0.9f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((rPx - dispShift * 0.4f).coerceAtLeast(2f)),
            style = Stroke(width = 0.9.dp.toPx())
        )

        // 4. 20% DEPTH GLASS THICKNESS BEVEL (inner dark recess shadow + razor specular rim)
        val depthInset = (1.6f + depth * 5.0f).dp.toPx().coerceAtMost(3.2.dp.toPx())
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    vc.onMedia.copy(alpha = (if (vc.isDark) 0.24f else 0.70f) * (depth * 2.5f + 0.35f)),
                    Color.Transparent,
                    vc.shadow.copy(alpha = (if (vc.isDark) 0.42f else 0.12f) * (depth * 3.0f + 0.25f))
                ),
                start = Offset(0f, 0f),
                end = Offset(w * 0.85f, h)
            ),
            topLeft = Offset(depthInset * 0.5f, depthInset * 0.5f),
            size = Size((w - depthInset).coerceAtLeast(1f), (h - depthInset).coerceAtLeast(1f)),
            cornerRadius = CornerRadius((rPx - depthInset * 0.5f).coerceAtLeast(2f)),
            style = Stroke(width = (1.15f + depth * 1.2f).dp.toPx())
        )

        // Crisp razor-sharp top optical meniscus specular highlight line (zero frost)
        val insetX = rPx.coerceAtMost(w * 0.26f)
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    vc.dispersionCool.copy(alpha = dispAlpha * 0.65f),
                    vc.onMedia.copy(alpha = (if (vc.isDark) 0.82f else 0.98f) * (0.55f + refraction * 0.45f)),
                    vc.dispersionWarm.copy(alpha = dispAlpha * 0.55f),
                    Color.Transparent
                ),
                startX = insetX,
                endX = w - insetX
            ),
            start = Offset(insetX, strokePx * 0.8f),
            end = Offset(w - insetX, strokePx * 0.8f),
            strokeWidth = 1.25.dp.toPx()
        )
    }
}

/**
 * Veerya Glossy Glass Bento Container:
 * Crystal-clear optical glass tuned to 50% refraction, 20% depth, dispersion 19, and zero frost.
 */
@Composable
fun LumaBentoCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    accentHighlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val vc = VeeryaTheme.colors
    val resolvedRadius = if (cornerRadius == 24.dp) vc.cardCornerRadius else cornerRadius
    val shape = RoundedCornerShape(resolvedRadius)
    val resolvedPadding = if (vc.compactDensity && contentPadding == PaddingValues(18.dp)) {
        PaddingValues(14.dp)
    } else {
        contentPadding
    }

    // Zero-frost clear optical body tint
    val glassFillBrush = if (vc.isDark) {
        if (accentHighlight) {
            Brush.linearGradient(
                colors = listOf(
                    vc.glassTop.copy(alpha = (vc.glassTop.alpha + 0.08f).coerceAtMost(0.46f)),
                    vc.accent.copy(alpha = 0.11f * vc.glassRefraction),
                    vc.glassBottom
                ),
                start = Offset(0f, 0f),
                end = Offset(720f, 920f)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    vc.glassTop,
                    PureOledBlack.copy(alpha = (vc.glassBottom.alpha + 0.04f).coerceAtMost(0.45f)),
                    vc.glassBottom
                ),
                start = Offset(0f, 0f),
                end = Offset(580f, 880f)
            )
        }
    } else {
        Brush.linearGradient(
            colors = listOf(vc.glassTop, vc.glassBottom),
            start = Offset(0f, 0f),
            end = Offset(550f, 850f)
        )
    }

    // Prismatic dispersion-19 outer crystal bevel rim
    val prismaticBorderBrush = Brush.linearGradient(
        colorStops = arrayOf(
            0.00f to vc.onMedia.copy(alpha = if (vc.isDark) 0.72f else 0.96f),
            0.22f to vc.dispersionCool.copy(alpha = if (vc.isDark) 0.42f else 0.34f),
            0.50f to vc.border.copy(alpha = if (vc.isDark) 0.22f else 0.18f),
            0.78f to vc.dispersionWarm.copy(alpha = if (accentHighlight) 0.56f else 0.36f),
            1.00f to (if (accentHighlight) vc.accent.copy(alpha = 0.65f) else vc.onMedia.copy(alpha = 0.44f))
        )
    )

    val baseModifier = if (vc.zenMode) {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(vc.surfaceGlass)
            .border(
                BorderStroke(
                    width = 1.dp,
                    color = if (accentHighlight) vc.accent.copy(alpha = 0.35f) else vc.border
                ),
                shape
            )
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    } else {
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(glassFillBrush)
            .border(BorderStroke(1.15.dp, prismaticBorderBrush), shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    }

    Box(modifier = baseModifier) {
        if (!vc.zenMode) {
            GlossyGlassOpticalOverlay(
                cornerRadius = resolvedRadius,
                accentHighlight = accentHighlight,
                modifier = Modifier.matchParentSize()
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(resolvedPadding),
            content = content
        )
    }
}

/**
 * Clean, single-action minimalist empty state card shared across modules.
 */
@Composable
fun MinimalEmptyStateCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    actionTestTag: String? = null
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    LumaBentoCard(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IosIconTile(
                icon = icon,
                backgroundColor = vc.accent,
                size = 44.dp,
                iconSize = 20.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = vc.foreground,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = vc.muted,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            if (!actionLabel.isNullOrBlank() && onAction != null) {
                Spacer(modifier = Modifier.height(2.dp))
                PrimaryAccentButton(
                    text = actionLabel,
                    onClick = {
                        haptics.tap()
                        onAction()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .let { if (actionTestTag != null) it.testTag(actionTestTag) else it }
                )
            }
        }
    }
}

/**
 * Compatibility alias routing straight into the Liquid Glass Bento container.
 */
@Composable
fun IosGroupedCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    LumaBentoCard(
        modifier = modifier,
        cornerRadius = cornerRadius,
        accentHighlight = false,
        onClick = onClick,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    LumaBentoCard(
        modifier = modifier,
        cornerRadius = cornerRadius,
        accentHighlight = borderColor != null,
        onClick = onClick,
        contentPadding = contentPadding,
        content = content
    )
}

@Composable
fun IosHairlineDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = 16.dp
) {
    val vc = VeeryaTheme.colors
    HorizontalDivider(
        modifier = modifier.padding(start = insetStart, end = 16.dp),
        thickness = 0.75.dp,
        color = vc.border
    )
}

/**
 * Luma Signature 240-Degree Radial Arc Gauge with outer tick marks, smooth crimson sweep,
 * and crisp glowing end-cap dot.
 */
@Composable
fun LumaArcGauge(
    progressFraction: Float,
    scoreText: String,
    caption: String,
    accentColor: Color? = null,
    size: Dp = 186.dp,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val ringColor = accentColor ?: vc.accent
    val animated by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 750),
        label = "luma_arc_gauge"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val startAngle = 150f
            val totalSweep = 240f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val outerRadius = this.size.minDimension / 2f - 4.dp.toPx()

            // Crisp architectural perimeter ticks
            val tickCount = 28
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount.toFloat()
                val angleDeg = startAngle + totalSweep * frac
                val angleRad = (angleDeg * PI / 180.0).toFloat()
                val innerTick = outerRadius - if (i % 7 == 0) 6.dp.toPx() else 3.5.dp.toPx()
                val p1 = Offset(center.x + cos(angleRad) * innerTick, center.y + sin(angleRad) * innerTick)
                val p2 = Offset(center.x + cos(angleRad) * outerRadius, center.y + sin(angleRad) * outerRadius)
                val isLit = frac <= animated
                drawLine(
                    color = if (isLit) ringColor.copy(alpha = 0.85f) else vc.muted.copy(alpha = 0.24f),
                    start = p1,
                    end = p2,
                    strokeWidth = if (i % 7 == 0) 1.5.dp.toPx() else 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            // Inner thick track & glowing progress arc
            val arcInset = 18.dp.toPx()
            val strokePx = 11.dp.toPx()
            val arcSize = Size(this.size.width - arcInset * 2f, this.size.height - arcInset * 2f)
            val arcTopLeft = Offset(arcInset, arcInset)

            drawArc(
                color = if (vc.isDark) com.example.ui.theme.StudioPalette.StageCardElevated else com.example.ui.theme.StudioPalette.StageSoftWhite,
                startAngle = startAngle,
                sweepAngle = totalSweep,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            val sweep = totalSweep * animated
            if (sweep > 0.5f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(ringColor.copy(alpha = 0.72f), ringColor, vc.red, ringColor)
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Crisp bright endpoint indicator dot
                val endRad = ((startAngle + sweep) * PI / 180.0).toFloat()
                val arcRadius = arcSize.width / 2f
                val dotCenter = Offset(center.x + cos(endRad) * arcRadius, center.y + sin(endRad) * arcRadius)
                drawCircle(color = vc.onMedia, radius = 3.5.dp.toPx(), center = dotCenter)
            }
        }

        val scoreFontSize = when {
            scoreText.length >= 5 -> if (size >= 180.dp) 30.sp else 22.sp
            scoreText.length == 4 -> if (size >= 180.dp) 36.sp else 26.sp
            else -> if (size >= 180.dp) 44.sp else 32.sp
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Text(
                text = scoreText,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = scoreFontSize,
                    lineHeight = scoreFontSize
                ),
                color = vc.foreground,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = caption.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted
            )
        }
    }
}

/**
 * Luma Signature Smooth Cubic Bezier Area Trend Wave Chart.
 */
@Composable
fun LumaSmoothAreaChart(
    values: List<Float>,
    labels: List<String>,
    lineColor: Color? = null,
    height: Dp = 112.dp,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val strokeColor = lineColor ?: vc.accent
    val safeValues = if (values.size >= 2) values else listOf(0.2f, 0.4f, 0.35f, 0.6f, 0.55f, 0.75f, 0.8f)
    val maxVal = (safeValues.maxOrNull() ?: 1f).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
        ) {
            val topPad = 12.dp.toPx()
            val bottomPad = 8.dp.toPx()
            val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
            val stepX = size.width / (safeValues.size - 1).coerceAtLeast(1)

            // Horizontal hairline reference lines
            for (i in 0..2) {
                val y = topPad + usableH * (i / 2f)
                drawLine(
                    color = vc.border.copy(alpha = 0.65f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 0.75.dp.toPx()
                )
            }

            val pts = safeValues.mapIndexed { idx, v ->
                val norm = (v / maxVal).coerceIn(0.05f, 1f)
                Offset(
                    x = idx * stepX,
                    y = topPad + usableH * (1f - norm)
                )
            }

            val linePath = Path().apply {
                moveTo(pts.first().x, pts.first().y)
                for (i in 0 until pts.lastIndex) {
                    val p0 = pts[i]
                    val p1 = pts[i + 1]
                    val ctrlX = (p0.x + p1.x) / 2f
                    cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                }
            }

            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(pts.last().x, size.height)
                lineTo(pts.first().x, size.height)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(strokeColor.copy(alpha = 0.28f), Color.Transparent),
                    startY = topPad,
                    endY = size.height
                )
            )

            drawPath(
                path = linePath,
                color = strokeColor,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // Crisp active endpoint halo
            val last = pts.last()
            drawCircle(color = strokeColor.copy(alpha = 0.26f), radius = 8.dp.toPx(), center = last)
            drawCircle(color = strokeColor, radius = 4.dp.toPx(), center = last)
            drawCircle(color = vc.onMedia, radius = 2.dp.toPx(), center = last)
        }

        if (labels.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEachIndexed { idx, label ->
                    val isLast = idx == labels.lastIndex
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isLast) vc.foreground else vc.muted,
                        fontWeight = if (isLast) FontWeight.SemiBold else FontWeight.Normal
                    )
                }
            }
        }
    }
}

data class LumaWeekDayItem(
    val dateKey: String,
    val dayShort: String,
    val dayNumber: String,
    val isToday: Boolean,
    val hasActivity: Boolean,
    val completionFraction: Float = 0f
)

/**
 * Enlarged, Smooth-Scrolling 7-Day Interactive Liquid Glass Calendar Strip.
 * Swipes cleanly across weeks with spring physics, subtle page depth interpolation,
 * tactile haptic snaps, and glowing bottom completion bars per day.
 */
@Composable
fun InteractiveWeekCalendarPager(
    selectedDateKey: String,
    todayKey: String,
    monthLabelForWeekOffset: (Int) -> String,
    daysForWeekOffset: (Int) -> List<LumaWeekDayItem>,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val scope = rememberCoroutineScope()
    val totalWeeks = 25
    val currentWeekPage = 12
    val pagerState = rememberPagerState(initialPage = currentWeekPage, pageCount = { totalWeeks })

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .drop(1)
            .collect {
                haptics.select()
            }
    }

    val activeWeekOffset = pagerState.currentPage - currentWeekPage
    val monthHeader = monthLabelForWeekOffset(activeWeekOffset)
    val showTodayJump = activeWeekOffset != 0 || selectedDateKey != todayKey

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = monthHeader,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = ClaudeSerifFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = vc.foreground
            )

            AnimatedVisibility(
                visible = showTodayJump,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    onClick = {
                        haptics.success()
                        onSelectDate(todayKey)
                        scope.launch {
                            pagerState.animateScrollToPage(
                                page = currentWeekPage,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("calendar_jump_today_button")
                ) {
                    Text(
                        text = "Today",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.accent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            pageSpacing = 10.dp,
            beyondViewportPageCount = 1,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_calendar_pager")
        ) { page ->
            val offset = page - currentWeekPage
            val days = daysForWeekOffset(offset)
            val pageOffset = abs((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                .coerceIn(0f, 1f)
            val pageScale = 1f - (pageOffset * 0.035f)
            val pageAlpha = 1f - (pageOffset * 0.25f)

            LumaWeekStrip(
                days = days,
                selectedDateKey = selectedDateKey,
                onSelectDate = { key ->
                    haptics.select()
                    onSelectDate(key)
                },
                modifier = Modifier.graphicsLayer {
                    scaleX = pageScale
                    scaleY = pageScale
                    alpha = pageAlpha
                }
            )
        }
    }
}

/**
 * Enlarged Liquid Glass Horizontal 7-Day Rhythm Calendar Strip with crisp selected tile
 * and glowing daily completion bar.
 */
@Composable
fun LumaWeekStrip(
    days: List<LumaWeekDayItem>,
    selectedDateKey: String = "",
    onSelectDate: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val glassRim = Brush.linearGradient(colors = listOf(vc.glassRimStart, vc.border, vc.glassRimEnd))
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        days.forEach { item ->
            val isSelected = if (selectedDateKey.isNotEmpty()) item.dateKey == selectedDateKey else item.isToday
            val tileHeight by animateDpAsState(
                targetValue = if (isSelected) 98.dp else 94.dp,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "calendar_tile_height"
            )
            val primaryTextColor = when {
                isSelected && vc.isDark -> PureOledBlack
                isSelected && !vc.isDark -> vc.onMedia
                else -> vc.foreground
            }
            val secondaryTextColor = when {
                isSelected && vc.isDark -> com.example.ui.theme.StudioPalette.StageHairlineZinc
                isSelected && !vc.isDark -> com.example.ui.theme.StudioPalette.StageZincLight
                else -> vc.muted
            }
            val shape = RoundedCornerShape(22.dp)
            val cardModifier = if (isSelected) {
                val activeBg = if (vc.isDark) vc.onMedia else com.example.ui.theme.StudioPalette.StageInkDeep
                Modifier
                    .weight(1f)
                    .height(tileHeight)
                    .clip(shape)
                    .background(activeBg)
                    .border(BorderStroke(1.5.dp, if (item.isToday) vc.accent else activeBg), shape)
            } else {
                Modifier
                    .weight(1f)
                    .height(tileHeight)
                    .clip(shape)
                    .background(Brush.verticalGradient(listOf(vc.glassTop, vc.glassBottom)))
                    .border(
                        BorderStroke(
                            width = if (item.isToday) 1.4.dp else 1.dp,
                            brush = if (item.isToday) Brush.linearGradient(listOf(vc.accent, vc.accent.copy(alpha = 0.55f))) else glassRim
                        ),
                        shape
                    )
            }

            Column(
                modifier = cardModifier
                    .testTag("calendar_day_${item.dateKey}")
                    .let { base ->
                        if (onSelectDate != null) base.clickable { onSelectDate(item.dateKey) } else base
                    }
                    .padding(vertical = 12.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = item.dayShort.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    fontSize = 10.sp,
                    letterSpacing = 0.4.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = secondaryTextColor,
                    maxLines = 1
                )
                Text(
                    text = item.dayNumber,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = ClaudeSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp
                    ),
                    color = primaryTextColor
                )
                // Glowing completion bar for day rhythm
                val fillFraction = when {
                    item.completionFraction > 0f -> item.completionFraction.coerceIn(0.22f, 1f)
                    item.hasActivity -> 0.45f
                    else -> 0f
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isSelected) {
                                if (vc.isDark) com.example.ui.theme.StudioPalette.BlackAlpha13 else com.example.ui.theme.StudioPalette.WhiteAlpha20
                            } else {
                                vc.surfaceField.copy(alpha = 0.7f)
                            }
                        )
                ) {
                    if (fillFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fillFraction)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (fillFraction >= 0.85f) vc.green else vc.accent)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Luma Crisp Multi-Segment Progress Bar (lights up discrete pill cells).
 */
@Composable
fun LumaSegmentedProgressBar(
    completed: Int,
    total: Int,
    activeColor: Color? = null,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val fill = activeColor ?: vc.accent
    val count = total.coerceAtLeast(1)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(count) { idx ->
            val lit = idx < completed
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (lit) fill else vc.surfaceField)
            )
        }
    }
}

/**
 * Crisp Editorial SaaS Page Header.
 */
@Composable
fun IosLargeTitleHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    eyebrow: String? = null,
    eyebrowIcon: ImageVector? = null,
    backLabel: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        if (onBack != null || trailing != null || !eyebrow.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 42.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (onBack != null) {
                    Surface(
                        onClick = onBack,
                        shape = RoundedCornerShape(999.dp),
                        color = vc.surfaceGlass,
                        border = BorderStroke(1.dp, vc.border),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("ios_nav_back_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = vc.foreground,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = backLabel ?: "Back",
                                style = MaterialTheme.typography.titleSmall,
                                color = vc.foreground
                            )
                        }
                    }
                } else if (!eyebrow.isNullOrBlank()) {
                    PillBadge(
                        text = eyebrow,
                        accentColor = vc.accent,
                        leadingIcon = eyebrowIcon
                    )
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (trailing != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        content = trailing
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        Text(
            text = title,
            style = MaterialTheme.typography.displayMedium.copy(
                fontFamily = ClaudeSerifFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = vc.foreground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        if (!vc.minimalTextMode && !subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeading(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = vc.foreground
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

/**
 * Crisp Circular Icon Orb.
 */
@Composable
fun IosIconTile(
    icon: ImageVector,
    backgroundColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    iconSize: Dp = 18.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor.copy(alpha = 0.14f))
            .border(BorderStroke(1.dp, backgroundColor.copy(alpha = 0.24f)), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = backgroundColor,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
fun IosListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    leadingTint: Color? = null,
    trailingText: String? = null,
    showChevron: Boolean = false,
    titleColor: Color? = null,
    onClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (leadingIcon != null) {
            IosIconTile(
                icon = leadingIcon,
                backgroundColor = leadingTint ?: vc.accent
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = titleColor ?: vc.foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.titleSmall,
                color = vc.muted
            )
        }

        if (trailingContent != null) {
            trailingContent()
        }

        if (showChevron) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = vc.muted.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Liquid Glass Pill Segmented Selector with specular rim lighting.
 */
@Composable
fun IosSegmentedControl(
    options: List<String>,
    selectedOption: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "segmented"
) {
    val vc = VeeryaTheme.colors
    val rimBrush = Brush.linearGradient(colors = listOf(vc.glassRimStart, vc.border, vc.glassRimEnd))
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(999.dp))
            .background(Brush.verticalGradient(listOf(vc.glassTop, vc.glassBottom)))
            .border(BorderStroke(1.dp, rimBrush), RoundedCornerShape(999.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val selected = option == selectedOption
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (selected) vc.accent else Color.Transparent)
                    .testTag("${testTagPrefix}_${option.lowercase().replace(" ", "_")}")
                    .clickable { onSelect(option) }
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = option,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) vc.onAccent else vc.muted,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun CircularProgressRing(
    progressFraction: Float,
    ringColor: Color,
    size: Dp = 88.dp,
    strokeWidth: Dp = 8.dp,
    modifier: Modifier = Modifier,
    centerContent: @Composable () -> Unit
) {
    val vc = VeeryaTheme.colors
    val animated by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650),
        label = "ring_progress"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = if (vc.isDark) com.example.ui.theme.StudioPalette.StageSurfaceRaised else com.example.ui.theme.StudioPalette.StageSoftWhite,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        centerContent()
    }
}

@Composable
fun LinearAccentProgress(
    progressFraction: Float,
    color: Color? = null,
    height: Dp = 6.dp,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val barColor = color ?: vc.accent
    val animated by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 480),
        label = "linear_progress"
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(999.dp))
            .background(vc.surfaceField)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(animated)
                .height(height)
                .clip(RoundedCornerShape(999.dp))
                .background(barColor)
        )
    }
}

/**
 * Liquid Glass Primary CTA Pill honoring active accent & crisp contrast.
 */
@Composable
fun PrimaryAccentButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color? = null,
    pill: Boolean = true
) {
    val vc = VeeryaTheme.colors
    val bg = containerColor ?: vc.accent
    val fg = if (containerColor != null) vc.onMedia else vc.onAccent
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "primary_btn_scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(if (pill) 999.dp else 16.dp),
        border = BorderStroke(1.dp, vc.onMedia.copy(alpha = 0.22f)),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = bg.copy(alpha = 0.35f),
            disabledContentColor = fg.copy(alpha = 0.65f)
        ),
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 14.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Liquid Glass Translucent Secondary Pill Button with specular border and spring press physics.
 */
@Composable
fun IosSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    tintColor: Color? = null
) {
    val vc = VeeryaTheme.colors
    val tint = tintColor ?: vc.foreground
    val rimBrush = Brush.linearGradient(colors = listOf(vc.glassRimStart, vc.border, vc.glassRimEnd))
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.965f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "secondary_btn_scale"
    )
    Button(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .heightIn(min = 50.dp),
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, rimBrush),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = vc.glassTop,
            contentColor = tint,
            disabledContainerColor = vc.surfaceField.copy(alpha = 0.5f),
            disabledContentColor = vc.muted
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 13.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) vc.accent else vc.muted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StyledTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        if (label.isNotBlank()) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
            )
        }
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = if (placeholder.isNotEmpty()) {
                {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = vc.muted.copy(alpha = 0.65f)
                    )
                }
            } else null,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = vc.foreground),
            singleLine = singleLine,
            minLines = minLines,
            keyboardOptions = keyboardOptions,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = vc.accent,
                unfocusedBorderColor = vc.border,
                focusedContainerColor = vc.surfaceElevated,
                unfocusedContainerColor = vc.surfaceElevated,
                focusedTextColor = vc.foreground,
                unfocusedTextColor = vc.foreground,
                cursorColor = vc.accent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun PillBadge(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val vc = VeeryaTheme.colors
    val readableText = com.example.ui.theme.readableAccentText(accentColor, vc.isDark)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.34f)),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = readableText,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = readableText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Sanitizes positive decimal inputs to allow at most one decimal point and bounded digits,
 * preventing multi-decimal crash/fallback edge cases like "75.5.2" or "...".
 */
fun sanitizeDecimalInput(
    raw: String,
    maxWholeDigits: Int = 4,
    maxFractionDigits: Int = 1
): String {
    val cleaned = StringBuilder()
    var seenDot = false
    var wholeCount = 0
    var fracCount = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (!seenDot) {
                    if (wholeCount < maxWholeDigits) {
                        cleaned.append(ch)
                        wholeCount++
                    }
                } else if (fracCount < maxFractionDigits) {
                    cleaned.append(ch)
                    fracCount++
                }
            }
            ch == '.' && !seenDot && maxFractionDigits > 0 -> {
                if (cleaned.isEmpty()) {
                    cleaned.append('0')
                    wholeCount = 1
                }
                cleaned.append('.')
                seenDot = true
            }
        }
    }
    return cleaned.toString()
}

/**
 * Sanitizes non-negative integer inputs to digits only with a safe upper digit cap.
 */
fun sanitizeIntInput(raw: String, maxDigits: Int = 5): String =
    raw.filter { it.isDigit() }.take(maxDigits)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IosBottomSheet(
    onDismissRequest: () -> Unit,
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val vc = VeeryaTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (vc.isDark) PureOledBlack else vc.onMedia,
        contentColor = vc.foreground,
        tonalElevation = 0.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        scrimColor = vc.shadow.copy(alpha = 0.78f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(vc.muted.copy(alpha = 0.4f))
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 24.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = ClaudeSerifFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = vc.foreground
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = vc.muted
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            content()
        }
    }
}

@Composable
fun ProfileAvatar(
    photoPath: String?,
    displayName: String,
    size: Dp = 44.dp,
    borderColor: Color? = null,
    isPro: Boolean = false,
    showProCrest: Boolean = false,
    contentDescription: String = "Profile photo",
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val ringColor = borderColor ?: vc.accent.copy(alpha = 0.45f)
    val imageBitmap = androidx.compose.runtime.remember(photoPath) {
        if (photoPath.isNullOrBlank()) {
            null
        } else {
            try {
                val file = java.io.File(photoPath)
                if (file.exists()) {
                    android.graphics.BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }
        }
    }
    val initialChar = displayName.trim().firstOrNull()?.uppercaseChar()?.toString()

    ProGoldRingFrame(
        isPro = isPro,
        size = size,
        defaultBorderColor = ringColor,
        showCornerCrest = showProCrest,
        modifier = modifier.then(
            if (isPro) Modifier.testTag("profile_avatar_pro_gold_ring") else Modifier
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    if (isPro) ProGoldRingTokens.RoyalGold.copy(alpha = 0.16f)
                    else vc.accent.copy(alpha = 0.16f)
                ),
            contentAlignment = Alignment.Center
        ) {
            if (imageBitmap != null) {
                androidx.compose.foundation.Image(
                    bitmap = imageBitmap,
                    contentDescription = contentDescription,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (initialChar != null) {
                Text(
                    text = initialChar,
                    style = if (size >= 50.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                    color = if (isPro) ProGoldRingTokens.RoyalGold else vc.accent,
                    fontWeight = FontWeight.Bold
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = contentDescription,
                    tint = vc.foreground,
                    modifier = Modifier.size(size * 0.5f)
                )
            }
        }
    }
}

/**
 * Bold, high-impact editorial section header with a 4dp × 18dp #HEX accent pill bar,
 * optional uppercase micro-kicker (11sp, +1.2sp tracking), and bold 22sp title (-0.4sp tracking)
 * constrained cleanly to 1 line for compact 360dp screens.
 */
@Composable
fun EditorialSectionHeader(
    title: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    kicker: String? = null,
    trailing: String? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val vc = VeeryaTheme.colors
    val titleColor = if (vc.isDark) vc.onMedia else vc.foreground

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(if (!kicker.isNullOrBlank()) 24.dp else 18.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accentColor)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (!kicker.isNullOrBlank()) {
                    Text(
                        text = kicker.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp
                        ),
                        color = vc.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        } else if (!trailing.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

enum class HomeTimeWindowBadge(
    val pillLabel: String,
    val tooltipTitle: String,
    val tooltipMessage: String,
    val isGoldAccent: Boolean
) {
    BRAHMA_MUHURTA(
        pillLabel = "Brahma Muhurta • Peak Clarity",
        tooltipTitle = "BRAHMA MUHURTA INTEL",
        tooltipMessage = "Up before the roosters and the algorithms. v1.1 Intel: Aacharya is waking up soon to build your morning macro plan before your first sip of water.",
        isGoldAccent = true
    ),
    LATE_WATCH(
        pillLabel = "Late Watch • Recovery Alert",
        tooltipTitle = "LATE WATCH RECOVERY ALERT",
        tooltipMessage = "Nothing disciplined happens after midnight except regrettable screen time. Go sleep—v1.1 Aacharya will judge your HRV tomorrow.",
        isGoldAccent = false
    );

    fun tooltipMessageFor(humorLevel: String): String = when (this) {
        BRAHMA_MUHURTA -> when (humorLevel) {
            com.example.data.AppCustomization.HUMOR_LEVEL_POLITE,
            com.example.data.AppCustomization.HUMOR_LEVEL_BASIC ->
                "Good early morning. Rising in Brahma Muhurta gives you calm focus before the world wakes—hydrate gently and begin at your own pace."
            com.example.data.AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST,
            com.example.data.AppCustomization.HUMOR_LEVEL_ADVANCED ->
                "Up before the roosters and the algorithms. Don't waste Brahma Muhurta scrolling—hydrate and earn the morning before anyone else wakes up."
            else -> tooltipMessage
        }
        LATE_WATCH -> when (humorLevel) {
            com.example.data.AppCustomization.HUMOR_LEVEL_POLITE,
            com.example.data.AppCustomization.HUMOR_LEVEL_BASIC ->
                "It's past midnight—please set the phone down kindly and let deep sleep restore your muscles and focus for tomorrow."
            com.example.data.AppCustomization.HUMOR_LEVEL_COMPLETE_ROAST,
            com.example.data.AppCustomization.HUMOR_LEVEL_ADVANCED ->
                tooltipMessage
            else ->
                "Past midnight already—tuck the phone in and bank real recovery sleep so tomorrow's session feels strong."
        }
    }

    companion object {
        fun forTimeOfDay(hourOfDay: Int, minute: Int): HomeTimeWindowBadge? {
            val minuteOfDay = (hourOfDay * 60) + minute
            return when (minuteOfDay) {
                in (4 * 60)..(5 * 60 + 30) -> BRAHMA_MUHURTA
                in 0..(3 * 60 + 30) -> LATE_WATCH
                else -> null
            }
        }
    }
}

enum class CharyaStreakMilestone(
    val requiredDays: Int,
    val badgeLabel: String,
    val headerLabel: String,
    val message: String
) {
    DAYS_7(
        requiredDays = 7,
        badgeLabel = "7d • Streak Aura",
        headerLabel = "7-DAY MILESTONE • v1.1 LAB INTEL",
        message = "7 Days Straight. Your excuses officially filed for leave. v1.1 Hint: One-tap Indian meal combos are cooking in the lab."
    ),
    DAYS_21(
        requiredDays = 21,
        badgeLabel = "21d • Forged Loop",
        headerLabel = "21-DAY MILESTONE • v1.1 ENGINE INTEL",
        message = "21 Days. Habit loop forged. v1.1 Hint: Soon you'll just type '2 rotis and paneer' and let the engine do the math."
    ),
    DAYS_108(
        requiredDays = 108,
        badgeLabel = "108 • Siddhi Streak",
        headerLabel = "108 • SIDDHI STREAK • v1.1 TRANSMISSION",
        message = "108 • Siddhi Achieved. Absolute menace to laziness. v1.1 Hint: Aacharya AI is unlocking full tactical voice & macro command next."
    );

    companion object {
        fun fromStreakDays(streakDays: Int): CharyaStreakMilestone? = when {
            streakDays >= 108 -> DAYS_108
            streakDays >= 21 -> DAYS_21
            streakDays >= 7 -> DAYS_7
            else -> null
        }
    }
}

/**
 * Top geometric "V" emblem trigger for Tapasya Mode (7 taps within 2.5 seconds).
 * Enforces a 48dp accessible touch target and crisp OLED obsidian + gold/crimson geometry.
 */
@Composable
fun GeometricVeeryaEmblem(
    tapProgress: Int,
    tapasyaUnlocked: Boolean,
    onTap: () -> Unit,
    customization: com.example.data.AppCustomization = com.example.data.AppCustomization(),
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "geometric_v_emblem_scale"
    )
    val chargeFraction = (tapProgress.coerceIn(0, 7) / 7f)
    val palette = resolveBrandLogoPalette(
        customization = customization,
        themeAccent = vc.accent,
        tapasyaUnlocked = tapasyaUnlocked,
        isDarkSurface = true
    )
    val rimColor = when {
        tapProgress >= 4 -> TapasyaGold.copy(alpha = 0.50f + chargeFraction * 0.50f)
        tapProgress > 0 -> palette.rimColor.copy(alpha = 0.54f + chargeFraction * 0.44f)
        else -> palette.rimColor.copy(alpha = 0.56f)
    }
    val emblemTint = when {
        tapProgress >= 5 -> TapasyaGold
        else -> palette.logoTintColor
    }
    val logoScale = customization.brandLogoScale.coerceIn(0.85f, 1.15f)
    val containerShape = when (customization.brandLogoFrameStyle) {
        com.example.data.AppCustomization.LOGO_FRAME_BADGE -> RoundedCornerShape(11.dp)
        else -> CircleShape
    }

    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onTap
            )
            .testTag("home_veerya_v_emblem"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(containerShape)
                .background(PureOledBlack)
                .border(
                    BorderStroke(
                        width = if (tapasyaUnlocked || tapProgress >= 4) 1.25.dp else 1.dp,
                        color = rimColor
                    ),
                    containerShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (customization.brandLogoGlowEnabled) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.primaryGlowColor.copy(alpha = 0.30f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.veerya_brand_app_icon_transparent),
                contentDescription = "Veerya Charya emblem",
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                colorFilter = emblemTint?.let { androidx.compose.ui.graphics.ColorFilter.tint(it) },
                modifier = Modifier
                    .size(24.dp)
                    .graphicsLayer {
                        scaleX = logoScale
                        scaleY = logoScale
                    }
            )
        }
    }
}

/**
 * Dismissible pure-OLED (#000000) gold-bordered Tapasya Mode Easter egg card revealed
 * after 7 rapid taps on the top geometric V emblem.
 */
@Composable
fun TapasyaModeEasterEggCard(
    xpNewlyAwarded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val breathing = rememberInfiniteTransition(label = "tapasya_gold_breath")
    val borderAlpha by breathing.animateFloat(
        initialValue = 0.52f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tapasya_gold_alpha"
    )
    val cardShape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tapasya_mode_card"),
        shape = cardShape,
        color = PureOledBlack,
        border = BorderStroke(
            width = 1.25.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    TapasyaGold.copy(alpha = borderAlpha),
                    TapasyaCrimson.copy(alpha = 0.65f),
                    TapasyaGold.copy(alpha = borderAlpha * 0.85f)
                )
            )
        ),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        tint = TapasyaGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "TAPASYA MODE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        ),
                        color = TapasyaGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = TapasyaGold.copy(alpha = 0.16f),
                        border = BorderStroke(0.75.dp, TapasyaGold.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = if (xpNewlyAwarded) "+50 WARRIOR XP" else "XP CLAIMED",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = TapasyaGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("tapasya_card_dismiss_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Dismiss Tapasya Mode card",
                        tint = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = "Tapasya Mode Unlocked. You tapped a logo 7 times instead of doing 7 pull-ups—respect the thumb cardio.",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    lineHeight = 20.sp
                ),
                color = com.example.ui.theme.ObsidianForeground
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TapasyaCrimson.copy(alpha = 0.10f),
                border = BorderStroke(0.85.dp, TapasyaCrimson.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 5.dp)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(TapasyaGold)
                    )
                    Text(
                        text = "Transmission from v1.1: Put the kitchen scale away soon—your camera is learning to read nutrition labels and katoris.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            lineHeight = 18.sp
                        ),
                        color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.88f)
                    )
                }
            }
        }
    }
}

/**
 * Interactive Brahma Muhurta (#D4AF37 gold) or Late Watch (#D11A2A crimson) sub-header pill
 * with a compact pure-OLED tooltip revealed on tap.
 */
@Composable
fun TimeWindowEasterEggPill(
    badge: HomeTimeWindowBadge,
    expanded: Boolean,
    onToggle: () -> Unit,
    humorLevel: String = com.example.data.AppCustomization.HUMOR_LEVEL_FRIENDLY,
    modifier: Modifier = Modifier
) {
    val accent = if (badge.isGoldAccent) TapasyaGold else TapasyaCrimson
    val icon = if (badge.isGoldAccent) Icons.Filled.WbTwilight else Icons.Filled.NightsStay

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            onClick = onToggle,
            shape = RoundedCornerShape(999.dp),
            color = PureOledBlack.copy(alpha = 0.90f),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("home_time_window_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = badge.pillLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 0.2.sp
                    ),
                    color = accent,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(180)) + expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
            exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
        ) {
            Surface(
                onClick = onToggle,
                shape = RoundedCornerShape(16.dp),
                color = PureOledBlack,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.78f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_time_window_tooltip")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = badge.tooltipTitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = accent
                    )
                    Text(
                        text = badge.tooltipMessageFor(humorLevel),
                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                        color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.92f)
                    )
                }
            }
        }
    }
}

/**
 * Interactive pure-OLED (#000000) gold-bordered Easter egg banner for Charya 7 / 21 / 108-day
 * streak milestones with witty copy + v1.1 hints.
 */
@Composable
fun CharyaStreakMilestoneBanner(
    milestone: CharyaStreakMilestone,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("charya_milestone_banner"),
        shape = RoundedCornerShape(18.dp),
        color = PureOledBlack,
        border = BorderStroke(1.dp, TapasyaGold.copy(alpha = 0.80f)),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 2.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (milestone == CharyaStreakMilestone.DAYS_108) TapasyaGold else TapasyaCrimson)
                    )
                    Text(
                        text = milestone.headerLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.1.sp
                        ),
                        color = TapasyaGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = milestone.message,
                    style = MaterialTheme.typography.bodySmall.copy(
                        lineHeight = 18.sp
                    ),
                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.92f)
                )
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("charya_milestone_banner_dismiss")
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Dismiss streak milestone banner",
                    tint = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.72f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

data class SevenTapTelemetryState(
    val tapCount: Int,
    val tapsRemainingHint: String?,
    val onTap: () -> Unit
)

@Composable
fun rememberMultiTapTrigger(
    requiredTaps: Int = 5,
    hintStartTap: Int = 3,
    windowMs: Long = 2500L,
    onTrigger: () -> Unit
): SevenTapTelemetryState {
    val haptics = com.example.ui.haptics.LocalVeeryaHaptics.current
    var tapCount by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }

    val safeRequired = requiredTaps.coerceAtLeast(2)
    val hint = if (tapCount in hintStartTap until safeRequired) "${safeRequired - tapCount} more" else null
    val onTap: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        val nextCount = if (now - lastTapMs > windowMs) 1 else tapCount + 1
        lastTapMs = now
        if (nextCount >= safeRequired) {
            tapCount = 0
            haptics.milestone()
            onTrigger()
        } else {
            tapCount = nextCount
            haptics.tap()
        }
    }
    return SevenTapTelemetryState(
        tapCount = tapCount,
        tapsRemainingHint = hint,
        onTap = onTap
    )
}

@Composable
fun rememberSevenTapTelemetryTrigger(
    onOpenTelemetry: () -> Unit
): SevenTapTelemetryState = rememberMultiTapTrigger(
    requiredTaps = 5,
    hintStartTap = 3,
    onTrigger = onOpenTelemetry
)

/**
 * Black-and-crimson celebration modal shown once when all 5 hidden Easter egg seals
 * are discovered, highlighting the 15-day Pro reward and v1.1 feature sneak peeks.
 */
@Composable
fun AllSealsBrokenCelebrationDialog(
    onDismiss: () -> Unit
) {
    val haptics = com.example.ui.haptics.LocalVeeryaHaptics.current
    val crimsonBright = com.example.ui.theme.StudioPalette.EmberCoralAccent
    val crimsonBorder = com.example.ui.theme.IconBgCrimson

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("all_seals_broken_modal"),
            shape = RoundedCornerShape(26.dp),
            color = PureOledBlack,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(crimsonBright, crimsonBorder.copy(alpha = 0.72f), crimsonBright)
                )
            ),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = crimsonBorder.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, crimsonBright.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WorkspacePremium,
                                contentDescription = null,
                                tint = crimsonBright,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "15 DAYS OF PRO ACTIVATED",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.9.sp
                                ),
                                color = crimsonBright
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.tap()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("all_seals_broken_close")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close celebration modal",
                            tint = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.75f)
                        )
                    }
                }

                Text(
                    text = com.example.data.EasterEggManager.CELEBRATION_MODAL_TITLE,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 26.sp
                    ),
                    color = com.example.ui.theme.ObsidianForeground
                )

                Text(
                    text = "You uncovered every hidden seal in VeeryaCharya v1.0.0. Enjoy 15 full days of Pro access—plus an exclusive look at what is shipping in v1.1:",
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.80f)
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.data.EasterEggSeal.entries.forEach { seal ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = com.example.ui.theme.StudioPalette.StageEmberTint,
                            border = BorderStroke(1.dp, crimsonBorder.copy(alpha = 0.36f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = crimsonBright,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = seal.title,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = crimsonBright
                                    )
                                    Text(
                                        text = seal.discoveryMessage,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                                        color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.90f)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        haptics.milestone()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = crimsonBright,
                        contentColor = com.example.ui.theme.ObsidianForeground
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("all_seals_broken_claim_button")
                ) {
                    Text(
                        text = "Enter Veerya Pro (15 Days)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

/**
 * Compact hidden 7-tap "App Telemetry & Build Info" bottom sheet.
 * Strictly bound to VeeryaTheme.colors tokens with zero hardcoded hex color literals.
 */
@Composable
fun AppTelemetryBuildInfoSheet(
    customization: com.example.data.AppCustomization,
    onDismiss: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val themeModeLabel = buildString {
        append(if (vc.isDark) "Dark" else "Light")
        if (vc.zenMode) append(" · Zen")
    }
    val quoteToneLabel = if (!customization.quotesEnabled) {
        "Off"
    } else {
        com.example.data.ScheduleWittyQuotes.humorLevelLabel(customization.humorLevel)
    }
    val rows = listOf(
        "versionName" to com.example.BuildConfig.VERSION_NAME,
        "versionCode" to com.example.BuildConfig.VERSION_CODE.toString(),
        "TrainDatabase" to "v${com.example.data.train.TrainDatabase.SCHEMA_VERSION}",
        "Weight Unit" to customization.weightUnit.uppercase(java.util.Locale.US),
        "Theme Mode" to themeModeLabel,
        "Quote Tone" to quoteToneLabel
    )

    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "App Telemetry",
        subtitle = "Build & runtime configuration"
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("app_telemetry_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = vc.surfaceField,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    rows.forEachIndexed { idx, (label, value) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.bodySmall,
                                color = vc.muted
                            )
                            Text(
                                text = value,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (idx == 0) vc.accent else vc.foreground
                            )
                        }
                        if (idx < rows.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                thickness = 0.75.dp,
                                color = vc.border
                            )
                        }
                    }
                }
            }

            IosSecondaryButton(
                text = "Done",
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("app_telemetry_done_button")
            )
        }
    }
}




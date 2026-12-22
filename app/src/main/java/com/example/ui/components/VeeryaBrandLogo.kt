package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppCustomization
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonAccentBright
import com.example.ui.theme.TapasyaGold
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.contrastOnAccent
import com.example.ui.theme.parseHexColorOrNull
import kotlin.math.roundToInt

private val BrandCrimsonCore = CrimsonAccent
private val BrandTapasyaGoldCore = TapasyaGold
private val BrandTapasyaGoldHighlight = com.example.ui.theme.BrandGoldHighlight
private val BrandEmerald = com.example.ui.theme.SwatchEmerald

private data class BrandLogoTintOption(
    val key: String,
    val label: String,
    val swatchColor: Color
)

@Immutable
data class ResolvedBrandLogoPalette(
    val logoTintColor: Color?,
    val primaryGlowColor: Color,
    val secondaryGlowColor: Color,
    val rimColor: Color,
    val activeSourceLabel: String
)

/**
 * Derives a luminous HSV-lifted highlight color from any base accent (including custom HSV colors)
 * so the inner glow core feels metallic and radiant against OLED black surfaces.
 */
private fun deriveLuminousHighlight(base: Color): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(base.toArgb(), hsv)
    val liftedSaturation = (hsv[1] * 0.72f).coerceIn(0.12f, 1f)
    val liftedValue = (hsv[2] + (1f - hsv[2]) * 0.45f).coerceIn(0.78f, 1f)
    return Color(android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], liftedSaturation, liftedValue)))
}

/**
 * Resolves the centered logo's tint, dual-layer glow aura, rim accent, and human-readable badge label.
 *
 * When `brandLogoTintKey == LOGO_TINT_THEME` (default Auto-Match):
 * - If the user picked a custom HSV color (`accentKey == ACCENT_CUSTOM`), the logo and dual-layer
 *   glow automatically match that exact HSV color + a luminous HSV-derived inner core.
 * - Else if Tapasya Gold is unlocked (`tapasyaUnlocked == true`) and the default Crimson theme is active,
 *   the logo automatically upgrades to Tapasya Gold (`#D4AF37`) with a gilded champagne glow.
 * - Else it follows the chosen theme accent (`Emerald`, `Amber`, `Cyan`, `Platinum`, or native `Crimson`).
 */
fun resolveBrandLogoPalette(
    customization: AppCustomization,
    themeAccent: Color,
    tapasyaUnlocked: Boolean = false,
    isDarkSurface: Boolean = true
): ResolvedBrandLogoPalette {
    val customHsvColor = if (customization.accentKey == AppCustomization.ACCENT_CUSTOM) {
        parseHexColorOrNull(customization.customAccentHex) ?: themeAccent
    } else {
        null
    }

    return when (customization.brandLogoTintKey) {
        AppCustomization.LOGO_TINT_CRIMSON -> ResolvedBrandLogoPalette(
            logoTintColor = null,
            primaryGlowColor = BrandCrimsonCore,
            secondaryGlowColor = CrimsonAccentBright,
            rimColor = BrandCrimsonCore,
            activeSourceLabel = "Crimson"
        )
        AppCustomization.LOGO_TINT_PLATINUM -> {
            val mark = if (isDarkSurface) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextDarkBrand
            ResolvedBrandLogoPalette(
                logoTintColor = mark,
                primaryGlowColor = com.example.ui.theme.SwatchPlatinum,
                secondaryGlowColor = com.example.ui.theme.ObsidianForeground,
                rimColor = com.example.ui.theme.SwatchPlatinumRim,
                activeSourceLabel = "Platinum"
            )
        }
        AppCustomization.LOGO_TINT_GOLD -> ResolvedBrandLogoPalette(
            logoTintColor = BrandTapasyaGoldCore,
            primaryGlowColor = BrandTapasyaGoldCore,
            secondaryGlowColor = BrandTapasyaGoldHighlight,
            rimColor = BrandTapasyaGoldCore,
            activeSourceLabel = "Tapasya Gold"
        )
        AppCustomization.LOGO_TINT_EMERALD -> ResolvedBrandLogoPalette(
            logoTintColor = BrandEmerald,
            primaryGlowColor = BrandEmerald,
            secondaryGlowColor = deriveLuminousHighlight(BrandEmerald),
            rimColor = BrandEmerald,
            activeSourceLabel = "Emerald"
        )
        else -> {
            // LOGO_TINT_THEME (Auto-Match Tapasya Gold or Custom HSV / Active App Theme)
            when {
                customHsvColor != null -> {
                    val highlight = deriveLuminousHighlight(customHsvColor)
                    val hexLabel = AppCustomization.normalizeHexOrDefault(customization.customAccentHex)
                    ResolvedBrandLogoPalette(
                        logoTintColor = customHsvColor,
                        primaryGlowColor = customHsvColor,
                        secondaryGlowColor = highlight,
                        rimColor = customHsvColor,
                        activeSourceLabel = "HSV $hexLabel"
                    )
                }
                tapasyaUnlocked && (
                    customization.accentKey == AppCustomization.ACCENT_CRIMSON ||
                        customization.accentKey == AppCustomization.ACCENT_AMBER
                    ) -> ResolvedBrandLogoPalette(
                    logoTintColor = BrandTapasyaGoldCore,
                    primaryGlowColor = BrandTapasyaGoldCore,
                    secondaryGlowColor = BrandTapasyaGoldHighlight,
                    rimColor = BrandTapasyaGoldCore,
                    activeSourceLabel = "Tapasya Gold"
                )
                customization.accentKey == AppCustomization.ACCENT_CRIMSON -> ResolvedBrandLogoPalette(
                    logoTintColor = null,
                    primaryGlowColor = BrandCrimsonCore,
                    secondaryGlowColor = CrimsonAccentBright,
                    rimColor = BrandCrimsonCore,
                    activeSourceLabel = "Auto · Crimson"
                )
                customization.accentKey == AppCustomization.ACCENT_PLATINUM -> {
                    val mark = if (isDarkSurface) com.example.ui.theme.ObsidianForeground else com.example.ui.theme.StudioPalette.TextDarkAlt
                    ResolvedBrandLogoPalette(
                        logoTintColor = mark,
                        primaryGlowColor = com.example.ui.theme.SwatchPlatinum,
                        secondaryGlowColor = com.example.ui.theme.ObsidianForeground,
                        rimColor = com.example.ui.theme.SwatchPlatinumRim,
                        activeSourceLabel = "Auto · Platinum"
                    )
                }
                else -> {
                    val highlight = deriveLuminousHighlight(themeAccent)
                    val accentName = when (customization.accentKey) {
                        AppCustomization.ACCENT_AMBER -> "Gold"
                        AppCustomization.ACCENT_CYAN -> "Cyan"
                        AppCustomization.ACCENT_EMERALD -> "Emerald"
                        else -> "Theme"
                    }
                    ResolvedBrandLogoPalette(
                        logoTintColor = themeAccent,
                        primaryGlowColor = themeAccent,
                        secondaryGlowColor = highlight,
                        rimColor = themeAccent,
                        activeSourceLabel = "Auto · $accentName"
                    )
                }
            }
        }
    }
}

/**
 * Resolves the optional [ColorFilter] tint for the Veerya V mark based on the user's
 * customization selection, Tapasya Gold state, and active HSV theme accent.
 */
fun resolveBrandLogoTintColor(
    tintKey: String,
    themeAccent: Color,
    isDarkSurface: Boolean,
    customization: AppCustomization = AppCustomization(brandLogoTintKey = tintKey),
    tapasyaUnlocked: Boolean = false
): Color? = resolveBrandLogoPalette(
    customization = customization.copy(brandLogoTintKey = tintKey),
    themeAccent = themeAccent,
    tapasyaUnlocked = tapasyaUnlocked,
    isDarkSurface = isDarkSurface
).logoTintColor

/**
 * Resolves the ambient glow / frame rim accent color corresponding to the active logo palette.
 */
fun resolveBrandLogoGlowColor(
    tintKey: String,
    themeAccent: Color,
    customization: AppCustomization = AppCustomization(brandLogoTintKey = tintKey),
    tapasyaUnlocked: Boolean = false
): Color = resolveBrandLogoPalette(
    customization = customization.copy(brandLogoTintKey = tintKey),
    themeAccent = themeAccent,
    tapasyaUnlocked = tapasyaUnlocked
).primaryGlowColor

/**
 * Centered, customizable Veerya V brand emblem.
 * Automatically matches the user's Tapasya Gold state or custom HSV app theme (with smooth color
 * transitions and a dual-layer radial glow aura) while supporting full frame & size customization.
 */
@Composable
fun VeeryaCenteredBrandLogo(
    customization: AppCustomization,
    size: Dp,
    modifier: Modifier = Modifier,
    tapasyaUnlocked: Boolean = false,
    useHighRes: Boolean = true,
    forceDarkSurface: Boolean = false,
    applyUserScale: Boolean = true,
    overrideTintColor: Color? = null,
    contentDescription: String = "Veerya Charya logo"
) {
    val vc = VeeryaTheme.colors
    val darkSurface = forceDarkSurface || vc.isDark
    val effectiveThemeAccent = com.example.ui.theme.resolveVeeryaColors(
        darkTheme = darkSurface,
        customization = customization
    ).accent
    val resolvedPalette = resolveBrandLogoPalette(
        customization = customization,
        themeAccent = effectiveThemeAccent,
        tapasyaUnlocked = tapasyaUnlocked,
        isDarkSurface = darkSurface
    )

    val targetTint = overrideTintColor ?: resolvedPalette.logoTintColor
    val targetPrimaryGlow = overrideTintColor ?: resolvedPalette.primaryGlowColor
    val targetSecondaryGlow = overrideTintColor?.let { deriveLuminousHighlight(it) } ?: resolvedPalette.secondaryGlowColor
    val targetRim = overrideTintColor ?: resolvedPalette.rimColor

    val animatedTint by animateColorAsState(
        targetValue = targetTint ?: BrandCrimsonCore,
        animationSpec = tween(durationMillis = 280),
        label = "brand_logo_tint_anim"
    )
    val animatedPrimaryGlow by animateColorAsState(
        targetValue = targetPrimaryGlow,
        animationSpec = tween(durationMillis = 320),
        label = "brand_logo_glow_primary_anim"
    )
    val animatedSecondaryGlow by animateColorAsState(
        targetValue = targetSecondaryGlow,
        animationSpec = tween(durationMillis = 320),
        label = "brand_logo_glow_secondary_anim"
    )
    val animatedRim by animateColorAsState(
        targetValue = targetRim,
        animationSpec = tween(durationMillis = 280),
        label = "brand_logo_rim_anim"
    )

    val effectiveColorFilter = if (targetTint == null) {
        null
    } else {
        ColorFilter.tint(animatedTint)
    }

    val scaleFactor = if (applyUserScale) customization.brandLogoScale.coerceIn(0.80f, 1.25f) else 1f
    val drawableRes = if (useHighRes) {
        R.drawable.veerya_brand_main
    } else {
        R.drawable.veerya_brand_app_icon_transparent
    }

    val frameShape = when (customization.brandLogoFrameStyle) {
        AppCustomization.LOGO_FRAME_MEDALLION -> CircleShape
        AppCustomization.LOGO_FRAME_BADGE -> RoundedCornerShape(size * 0.26f)
        else -> null
    }
    val innerPadding = when (customization.brandLogoFrameStyle) {
        AppCustomization.LOGO_FRAME_MEDALLION -> size * 0.16f
        AppCustomization.LOGO_FRAME_BADGE -> size * 0.14f
        else -> 0.dp
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        if (customization.brandLogoGlowEnabled) {
            // Layer 1: Wide atmospheric radial bloom matching Tapasya Gold / Custom HSV accent
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.42f * scaleFactor
                        scaleY = 1.42f * scaleFactor
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                animatedPrimaryGlow.copy(alpha = if (darkSurface) 0.24f else 0.15f),
                                animatedPrimaryGlow.copy(alpha = if (darkSurface) 0.08f else 0.04f),
                                Color.Transparent
                            )
                        )
                    )
            )
            // Layer 2: Focused inner luminous highlight core
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 0.96f * scaleFactor
                        scaleY = 0.96f * scaleFactor
                    }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                animatedSecondaryGlow.copy(alpha = if (darkSurface) 0.22f else 0.12f),
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        val frameModifier = if (frameShape != null) {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleFactor
                    scaleY = scaleFactor
                }
                .clip(frameShape)
                .background(if (darkSurface) com.example.ui.theme.StudioPalette.StageCharcoal else com.example.ui.theme.StudioPalette.StageLightSurface)
                .border(
                    BorderStroke(1.25.dp, animatedRim.copy(alpha = 0.56f)),
                    frameShape
                )
                .padding(innerPadding)
        } else {
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scaleFactor
                    scaleY = scaleFactor
                }
        }

        Box(
            modifier = frameModifier,
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = drawableRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                colorFilter = effectiveColorFilter,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Interactive Brand Logo customization card for Settings -> Appearance & Theme
 * and the Profile Hub quick customizer sheet.
 */
@Composable
fun BrandLogoCustomizerCard(
    customization: AppCustomization,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    tapasyaUnlocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    LumaBentoCard(
        modifier = modifier.testTag("brand_logo_customizer_card"),
        accentHighlight = true,
        contentPadding = PaddingValues(16.dp)
    ) {
        BrandLogoCustomizerControls(
            customization = customization,
            tapasyaUnlocked = tapasyaUnlocked,
            onUpdateCustomization = onUpdateCustomization
        )
    }
}

@Composable
fun BrandLogoCustomizerSheet(
    customization: AppCustomization,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onDismiss: () -> Unit,
    tapasyaUnlocked: Boolean = false
) {
    val haptics = LocalVeeryaHaptics.current
    IosBottomSheet(
        onDismissRequest = onDismiss,
        title = "Customize Logo",
        subtitle = "Auto-matches Tapasya Gold & custom HSV themes"
    ) {
        BrandLogoCustomizerControls(
            customization = customization,
            tapasyaUnlocked = tapasyaUnlocked,
            onUpdateCustomization = onUpdateCustomization
        )
        Spacer(modifier = Modifier.height(14.dp))
        PrimaryAccentButton(
            text = "Done",
            icon = Icons.Filled.Check,
            onClick = {
                haptics.success()
                onDismiss()
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("brand_logo_sheet_done_button")
        )
    }
}

@Composable
private fun BrandLogoCustomizerControls(
    customization: AppCustomization,
    tapasyaUnlocked: Boolean,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val autoMatchedPalette = resolveBrandLogoPalette(
        customization = customization.copy(brandLogoTintKey = AppCustomization.LOGO_TINT_THEME),
        themeAccent = vc.accent,
        tapasyaUnlocked = tapasyaUnlocked,
        isDarkSurface = true
    )
    val activePalette = resolveBrandLogoPalette(
        customization = customization,
        themeAccent = vc.accent,
        tapasyaUnlocked = tapasyaUnlocked,
        isDarkSurface = true
    )

    val tintOptions = listOf(
        BrandLogoTintOption(
            key = AppCustomization.LOGO_TINT_THEME,
            label = "Auto",
            swatchColor = autoMatchedPalette.primaryGlowColor
        ),
        BrandLogoTintOption(AppCustomization.LOGO_TINT_CRIMSON, "Crimson", BrandCrimsonCore),
        BrandLogoTintOption(AppCustomization.LOGO_TINT_GOLD, "Tapasya", BrandTapasyaGoldCore),
        BrandLogoTintOption(AppCustomization.LOGO_TINT_PLATINUM, "Platinum", com.example.ui.theme.ObsidianForeground),
        BrandLogoTintOption(AppCustomization.LOGO_TINT_EMERALD, "Emerald", BrandEmerald)
    )

    val framePairs = listOf(
        AppCustomization.LOGO_FRAME_PURE to "Pure",
        AppCustomization.LOGO_FRAME_MEDALLION to "Medallion",
        AppCustomization.LOGO_FRAME_BADGE to "Badge"
    )
    val selectedFrameLabel = framePairs.firstOrNull { it.first == customization.brandLogoFrameStyle }?.second ?: "Pure"

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Centered Live Preview Stage with live synced theme badge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(156.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(vc.mediaCanvas)
                .border(
                    BorderStroke(1.dp, activePalette.rimColor.copy(alpha = 0.32f)),
                    RoundedCornerShape(18.dp)
                )
                .testTag("brand_logo_live_preview"),
            contentAlignment = Alignment.Center
        ) {
            VeeryaCenteredBrandLogo(
                customization = customization,
                tapasyaUnlocked = tapasyaUnlocked,
                size = 86.dp,
                forceDarkSurface = true,
                contentDescription = "Live customized Veerya logo preview"
            )

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = activePalette.primaryGlowColor.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, activePalette.rimColor.copy(alpha = 0.42f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(activePalette.primaryGlowColor)
                    )
                    Text(
                        text = activePalette.activeSourceLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.onMedia.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Logo Color Swatches (Auto-Match Tapasya Gold / Custom HSV first!)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "LOGO COLOR & AUTO-SYNC",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                tintOptions.forEach { opt ->
                    val selected = customization.brandLogoTintKey == opt.key
                    val iconTint = contrastOnAccent(opt.swatchColor)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(
                                    BorderStroke(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) vc.foreground else vc.border
                                    ),
                                    CircleShape
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(opt.swatchColor)
                                .clickable {
                                    haptics.select()
                                    onUpdateCustomization { it.copy(brandLogoTintKey = opt.key) }
                                }
                                .testTag("brand_logo_tint_${opt.key}"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "${opt.label} selected",
                                    tint = iconTint,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else if (opt.key == AppCustomization.LOGO_TINT_THEME) {
                                Icon(
                                    imageVector = Icons.Filled.Palette,
                                    contentDescription = "Auto-match Tapasya Gold or custom HSV theme",
                                    tint = iconTint.copy(alpha = 0.9f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        Text(
                            text = opt.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) vc.foreground else vc.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Frame Style Selector
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "FRAME STYLE",
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted
            )
            IosSegmentedControl(
                options = framePairs.map { it.second },
                selectedOption = selectedFrameLabel,
                onSelect = { chosenLabel ->
                    haptics.select()
                    val chosenKey = framePairs.firstOrNull { it.second == chosenLabel }?.first
                        ?: AppCustomization.LOGO_FRAME_PURE
                    onUpdateCustomization { it.copy(brandLogoFrameStyle = chosenKey) }
                },
                testTagPrefix = "brand_logo_frame"
            )
        }

        // Size Scale Slider
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val scalePct = (customization.brandLogoScale * 100f).roundToInt()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "LOGO SIZE",
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.muted
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = vc.accentSoft,
                    border = BorderStroke(1.dp, vc.accent.copy(alpha = 0.4f))
                ) {
                    Text(
                        text = "$scalePct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = vc.accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Slider(
                value = customization.brandLogoScale.coerceIn(0.80f, 1.25f),
                onValueChange = { nextScale ->
                    onUpdateCustomization { it.copy(brandLogoScale = nextScale.coerceIn(0.80f, 1.25f)) }
                },
                valueRange = 0.80f..1.25f,
                colors = SliderDefaults.colors(
                    thumbColor = vc.accent,
                    activeTrackColor = vc.accent,
                    inactiveTrackColor = vc.surfaceField
                ),
                modifier = Modifier.testTag("brand_logo_size_slider")
            )
        }

        IosHairlineDivider()

        // Ambient Glow Switch
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = activePalette.primaryGlowColor,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Theme-Synced Glow Aura",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.foreground
                    )
                    Text(
                        text = "Dual-layer halo matched to ${activePalette.activeSourceLabel}",
                        style = MaterialTheme.typography.bodySmall,
                        color = vc.muted
                    )
                }
            }
            Switch(
                checked = customization.brandLogoGlowEnabled,
                onCheckedChange = { enabled ->
                    haptics.select()
                    onUpdateCustomization { it.copy(brandLogoGlowEnabled = enabled) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = vc.onAccent,
                    checkedTrackColor = vc.accent,
                    uncheckedThumbColor = vc.onMedia,
                    uncheckedTrackColor = vc.surfaceField,
                    uncheckedBorderColor = Color.Transparent
                ),
                modifier = Modifier.testTag("brand_logo_glow_switch")
            )
        }
    }
}

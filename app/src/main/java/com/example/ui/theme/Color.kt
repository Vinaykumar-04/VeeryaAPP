package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization

// Crisp Pure Black OLED & High-Contrast Veerya Liquid Glass Palette
val ObsidianBackground = Color(0xFF000000)
val ObsidianSurface = Color(0xFF0C0C11)
val ObsidianSurface2 = Color(0xFF15151C)
val ObsidianSurface3 = Color(0xFF20202A)
val ObsidianForeground = Color(0xFFFFFFFF)
val ObsidianMuted = Color(0xC2EAEAF2) // High-contrast ~76% luminous silver-white (>8:1 on OLED cards)
val ObsidianBorder = Color(0x36FFFFFF)
val CrimsonAccent = Color(0xFFE50914)
val CrimsonAccentBright = Color(0xFFFF4D57)
val CrimsonSoft = Color(0x2EE50914)
val PureOledBlack = Color(0xFF000000)
val TapasyaGold = Color(0xFFD4AF37)
val TapasyaCrimson = Color(0xFFE50914)

val LightBackground = Color(0xFFF3F4F8)
val PaperLightBackground = Color(0xFFFAF9F6)
val LightSurface = Color(0xD9FFFFFF)
val LightSurface2 = Color(0xCCF5F6FA)
val LightSurface3 = Color(0xFFE5E7EF)
val LightForeground = Color(0xFF0A0A0D)
val LightMuted = Color(0xA60A0A0D) // Crisp 65% opacity secondary hierarchy
val LightBorder = Color(0x1C000000)
val CrimsonAccentLight = Color(0xFFD41820)
val CrimsonSoftLight = Color(0x1AD41820)

val SemanticRed = Color(0xFFFF5A5F)
val SemanticAmber = Color(0xFFFBBF24)
val SemanticBlue = Color(0xFF60A5FA)
val SemanticPurple = Color(0xFFC084FC)
val SemanticGreen = Color(0xFF34D399)
val SemanticOrange = Color(0xFFFB923C)
val SemanticIndigo = Color(0xFFA5B4FC)
val SemanticCyan = Color(0xFF38BDF8)
val SemanticRose = Color(0xFFFB7185)

@Immutable
data class VeeryaColors(
    val isDark: Boolean,
    val zenMode: Boolean = false,
    val background: Color,
    val surfaceGlass: Color,
    val surfaceElevated: Color,
    val surfaceField: Color,
    val foreground: Color,
    val muted: Color,
    val border: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val auraPrimary: Color,
    val auraSecondary: Color,
    val tabBarBackground: Color,
    val glassTop: Color,
    val glassBottom: Color,
    val glassSpecular: Color,
    val glassRimStart: Color,
    val glassRimEnd: Color,
    val glassIntensity: Float,
    val glassRefraction: Float = 0.50f,
    val glassDepth: Float = 0.20f,
    val glassDispersion: Float = 0.19f,
    val glassFrost: Float = 0.0f,
    val ambientGlowEnabled: Boolean = true,
    val minimalTextMode: Boolean = true,
    val dispersionCool: Color = Color(0xFF38BDF8),
    val dispersionWarm: Color = Color(0xFFFF4D6D),
    val cardCornerRadius: Dp,
    val compactDensity: Boolean,
    val hapticsEnabled: Boolean,
    val hapticLevel: String = AppCustomization.HAPTIC_CRISP,
    val soundsEnabled: Boolean,
    val accentKey: String,
    val customAccentHex: String = "#E50914",
    val dangerBg: Color,
    val dangerBorder: Color,
    val dangerText: Color,
    val red: Color = SemanticRed,
    val amber: Color = SemanticAmber,
    val blue: Color = SemanticBlue,
    val purple: Color = SemanticPurple,
    val green: Color = SemanticGreen,
    val orange: Color = SemanticOrange,
    val indigo: Color = SemanticIndigo,
    val cyan: Color = SemanticCyan,
    val rose: Color = SemanticRose,
    val onMedia: Color = ObsidianForeground,
    val mediaScrim: Color = ObsidianBackground,
    val mediaCanvas: Color = Color(0xFF050507),
    val shadow: Color = PureOledBlack,
    val gold: Color = TapasyaGold,
    val goldSoft: Color = TapasyaGold.copy(alpha = 0.16f),
    val meshDark: Color = Color(0xFF0E0E14),
    val meshLight: Color = Color(0xFFCBD5E1),
    val surfaceNeutralLight: Color = Color(0xFFE5E5EA),
    val surfaceNeutralDark: Color = Color(0xFF1C1C24),
    val cardAlt: Color = Color(0xFF131316),
    val hairline: Color = Color(0xFF1F1F24),
    val neutralBadgeBg: Color = Color(0xFF1F1F24),
    val onBrightSemantic: Color = Color(0xFF04140E),
    val goldHighlight: Color = Color(0xFFFFF3C4),
    val goldSunlit: Color = Color(0xFFF2C94C),
    val goldBurnished: Color = Color(0xFFB5821A),
    val goldDeepText: Color = Color(0xFF9E6F0C),
    val onGold: Color = Color(0xFF1C1400),
    val mannequinCapsuleTop: Color = Color(0xFF25262A),
    val mannequinCapsuleBottom: Color = Color(0xFF17181B),
    val mannequinCapsuleBorder: Color = Color(0xFF34363C),
    val mannequinInactiveLabel: Color = Color(0xFF96989E)
)

fun parseHexColorOrNull(hex: String?): Color? {
    val clean = AppCustomization.normalizeHexOrNull(hex) ?: return null
    val rgb = clean.removePrefix("#").toLongOrNull(16) ?: return null
    return Color((0xFF000000L or rgb).toInt())
}

fun contrastOnAccent(color: Color): Color {
    val luminance = 0.299f * color.red + 0.587f * color.green + 0.114f * color.blue
    return if (luminance > 0.58f) Color.Black else Color.White
}

/**
 * Ensures small-scale accent labels on pure #000000 OLED surfaces exceed WCAG AA (>= 4.5:1)
 * without altering primary CTA button fills, logos, or hairline borders.
 */
fun readableAccentText(accent: Color, isDark: Boolean): Color {
    if (!isDark) return accent
    val perceivedLuminance = 0.2126f * accent.red + 0.7152f * accent.green + 0.0722f * accent.blue
    return if (perceivedLuminance < 0.34f) {
        Color(
            red = (accent.red + (1f - accent.red) * 0.34f).coerceIn(0f, 1f),
            green = (accent.green + (1f - accent.green) * 0.34f).coerceIn(0f, 1f),
            blue = (accent.blue + (1f - accent.blue) * 0.34f).coerceIn(0f, 1f),
            alpha = accent.alpha
        )
    } else {
        accent
    }
}

fun colorToHexString(color: Color): String {
    val r = (color.red * 255f).toInt().coerceIn(0, 255)
    val g = (color.green * 255f).toInt().coerceIn(0, 255)
    val b = (color.blue * 255f).toInt().coerceIn(0, 255)
    return String.format(java.util.Locale.US, "#%02X%02X%02X", r, g, b)
}

fun resolveVeeryaColors(
    darkTheme: Boolean,
    customization: AppCustomization = AppCustomization()
): VeeryaColors {
    val zen = customization.zenMode
    val resolvedHapticLevel = customization.effectiveHapticLevel()
    val (accentColor, onAccentColor) = when (customization.accentKey) {
        AppCustomization.ACCENT_AMBER -> (if (darkTheme) Color(0xFFF59E0B) else Color(0xFFD97706)) to Color.Black
        AppCustomization.ACCENT_CYAN -> (if (darkTheme) Color(0xFF06B6D4) else Color(0xFF0891B2)) to Color.Black
        AppCustomization.ACCENT_EMERALD -> (if (darkTheme) Color(0xFF10B981) else Color(0xFF059669)) to Color.Black
        AppCustomization.ACCENT_PLATINUM -> (if (darkTheme) Color(0xFFE4E4EC) else Color(0xFF18181F)) to (if (darkTheme) Color.Black else Color.White)
        AppCustomization.ACCENT_CUSTOM -> {
            val parsed = parseHexColorOrNull(customization.customAccentHex)
                ?: (if (darkTheme) CrimsonAccent else CrimsonAccentLight)
            parsed to contrastOnAccent(parsed)
        }
        else -> (if (darkTheme) CrimsonAccent else CrimsonAccentLight) to Color.White
    }

    val glassIntensity = if (zen) {
        0f
    } else {
        when (customization.glassStyle) {
            AppCustomization.GLASS_MINIMAL -> 0.45f
            AppCustomization.GLASS_CRYSTAL -> 1.0f
            else -> 0.88f
        }
    }

    // Live user-tunable optical parameters (flattened to 0 in Zen Mode for ultra-minimal typography)
    val glassRefraction = if (zen) 0f else customization.glassRefraction.coerceIn(0f, 1f)
    val glassDepth = if (zen) 0f else customization.glassDepth.coerceIn(0f, 1f)
    val glassDispersion = if (zen) 0f else customization.glassDispersion.coerceIn(0f, 0.40f)
    val glassFrost = if (zen) 0f else customization.glassFrost.coerceIn(0f, 1f)

    val cardCorner = when (customization.cornerStyle) {
        AppCustomization.CORNER_BRUTAL -> 14.dp
        AppCustomization.CORNER_FLUID -> 30.dp
        else -> 22.dp
    }

    return if (darkTheme) {
        val baseTop = when (customization.glassStyle) {
            AppCustomization.GLASS_MINIMAL -> 0.88f
            AppCustomization.GLASS_CRYSTAL -> 0.72f
            else -> 0.80f
        }
        val baseBottom = when (customization.glassStyle) {
            AppCustomization.GLASS_MINIMAL -> 0.94f
            AppCustomization.GLASS_CRYSTAL -> 0.80f
            else -> 0.88f
        }
        val topAlpha = (baseTop + glassFrost * 0.16f).coerceIn(0.68f, 0.98f)
        val bottomAlpha = (baseBottom + glassFrost * 0.12f).coerceIn(0.76f, 0.98f)
        VeeryaColors(
            isDark = true,
            zenMode = zen,
            background = ObsidianBackground,
            surfaceGlass = if (zen) Color(0xFF0C0C10) else Color(0xFF101016).copy(alpha = topAlpha),
            surfaceElevated = if (zen) Color(0xFF16161E) else Color(0xFF181822).copy(alpha = (topAlpha + 0.08f).coerceAtMost(0.97f)),
            surfaceField = if (zen) Color(0xFF1B1B24) else Color(0xFF1E1E28).copy(alpha = (0.90f + glassFrost * 0.08f).coerceAtMost(0.98f)),
            foreground = ObsidianForeground,
            muted = ObsidianMuted,
            border = if (zen) Color.White.copy(alpha = 0.17f) else Color.White.copy(alpha = 0.17f + 0.14f * glassRefraction),
            accent = accentColor,
            accentSoft = accentColor.copy(alpha = if (zen) 0.16f else 0.20f),
            onAccent = onAccentColor,
            auraPrimary = if (zen) Color.Transparent else accentColor.copy(alpha = 0.15f * glassIntensity),
            auraSecondary = if (zen) Color.Transparent else Color(0xFF93C5FD).copy(alpha = 0.08f * glassIntensity),
            tabBarBackground = if (zen) Color(0xFF0C0C10) else Color(0xFF0D0D13).copy(alpha = (0.82f + glassFrost * 0.14f).coerceAtMost(0.96f)),
            glassTop = if (zen) Color(0xFF0E0E13) else Color(0xFF15161F).copy(alpha = topAlpha),
            glassBottom = if (zen) Color(0xFF09090D) else Color(0xFF09090E).copy(alpha = bottomAlpha),
            glassSpecular = if (zen) Color.Transparent else Color.White.copy(alpha = 0.24f + 0.24f * glassRefraction),
            glassRimStart = if (zen) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.36f + 0.28f * glassRefraction),
            glassRimEnd = if (zen) Color.White.copy(alpha = 0.16f) else accentColor.copy(alpha = 0.28f + 0.34f * glassDispersion),
            glassIntensity = glassIntensity,
            glassRefraction = glassRefraction,
            glassDepth = glassDepth,
            glassDispersion = glassDispersion,
            glassFrost = glassFrost,
            ambientGlowEnabled = !zen && customization.ambientGlowEnabled,
            minimalTextMode = customization.minimalTextMode,
            dispersionCool = Color(0xFF38BDF8),
            dispersionWarm = accentColor,
            cardCornerRadius = cardCorner,
            compactDensity = customization.compactDensity,
            hapticsEnabled = resolvedHapticLevel != AppCustomization.HAPTIC_OFF,
            hapticLevel = resolvedHapticLevel,
            soundsEnabled = customization.soundsEnabled,
            accentKey = customization.accentKey,
            customAccentHex = customization.customAccentHex,
            dangerBg = Color(0x26FF5A5F),
            dangerBorder = Color(0x66FF5A5F),
            dangerText = Color(0xFFFFB4B8),
            cardAlt = Color(0xFF131316),
            hairline = Color(0xFF1F1F24),
            neutralBadgeBg = Color(0xFF1F1F24)
        )
    } else {
        val isPaper = customization.themePresetKey == AppCustomization.PRESET_MONOCHROME_PAPER
        val lightBg = if (isPaper || zen) PaperLightBackground else LightBackground
        val topAlpha = (0.60f + glassFrost * 0.34f).coerceIn(0.42f, 0.96f)
        val bottomAlpha = (0.38f + glassFrost * 0.48f).coerceIn(0.26f, 0.94f)
        VeeryaColors(
            isDark = false,
            zenMode = zen,
            background = lightBg,
            surfaceGlass = if (zen) Color.White else Color.White.copy(alpha = topAlpha),
            surfaceElevated = if (zen) Color(0xFFF3F2EE) else Color(0xFFF8F9FD).copy(alpha = (topAlpha + 0.12f).coerceAtMost(0.96f)),
            surfaceField = if (isPaper || zen) Color(0xFFECEBE6) else LightSurface3,
            foreground = LightForeground,
            muted = LightMuted,
            border = if (zen) Color.Black.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f + 0.06f * glassRefraction),
            accent = accentColor,
            accentSoft = accentColor.copy(alpha = 0.11f),
            onAccent = onAccentColor,
            auraPrimary = if (zen || isPaper) Color.Transparent else accentColor.copy(alpha = 0.12f * glassIntensity),
            auraSecondary = if (zen || isPaper) Color.Transparent else Color(0xFF38BDF8).copy(alpha = 0.09f * glassIntensity),
            tabBarBackground = if (zen) Color.White else Color.White.copy(alpha = (0.72f + glassFrost * 0.22f).coerceAtMost(0.96f)),
            glassTop = if (zen) Color.White else Color.White.copy(alpha = topAlpha),
            glassBottom = if (zen) Color.White else Color(0xFFF4F6FC).copy(alpha = bottomAlpha),
            glassSpecular = if (zen) Color.Transparent else Color.White.copy(alpha = 0.92f),
            glassRimStart = if (zen) Color.Black.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.98f),
            glassRimEnd = if (zen) Color.Black.copy(alpha = 0.10f) else accentColor.copy(alpha = 0.26f + 0.30f * glassDispersion),
            glassIntensity = glassIntensity,
            glassRefraction = glassRefraction,
            glassDepth = glassDepth,
            glassDispersion = glassDispersion,
            glassFrost = glassFrost,
            ambientGlowEnabled = !zen && !isPaper && customization.ambientGlowEnabled,
            minimalTextMode = customization.minimalTextMode,
            dispersionCool = Color(0xFF0284C7),
            dispersionWarm = accentColor,
            cardCornerRadius = cardCorner,
            compactDensity = customization.compactDensity,
            hapticsEnabled = resolvedHapticLevel != AppCustomization.HAPTIC_OFF,
            hapticLevel = resolvedHapticLevel,
            soundsEnabled = customization.soundsEnabled,
            accentKey = customization.accentKey,
            customAccentHex = customization.customAccentHex,
            dangerBg = Color(0x14DC2626),
            dangerBorder = Color(0x33DC2626),
            dangerText = Color(0xFFB91C1C),
            cardAlt = Color(0xFFF7F7FA),
            hairline = Color(0xFFE2E2E6),
            neutralBadgeBg = Color(0xFFECECF1)
        )
    }
}

val DarkVeeryaColors = resolveVeeryaColors(darkTheme = true)
val LightVeeryaColors = resolveVeeryaColors(darkTheme = false)

val LocalVeeryaColors = staticCompositionLocalOf { DarkVeeryaColors }

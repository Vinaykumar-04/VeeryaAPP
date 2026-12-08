package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization

// Crisp Pure Black OLED & Veerya Liquid Glass Palette
val ObsidianBackground = Color(0xFF000000)
val ObsidianSurface = Color(0xBF121218)
val ObsidianSurface2 = Color(0xCC181820)
val ObsidianSurface3 = Color(0xFF1F1F28)
val ObsidianForeground = Color(0xFFFFFFFF)
val ObsidianMuted = Color(0xA6FFFFFF) // Crisp 65% opacity secondary hierarchy
val ObsidianBorder = Color(0x28FFFFFF)
val CrimsonAccent = Color(0xFFE81C25)
val CrimsonAccentBright = Color(0xFFFF3B44)
val CrimsonSoft = Color(0x24E81C25)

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

val SemanticRed = Color(0xFFEF4444)
val SemanticAmber = Color(0xFFF59E0B)
val SemanticBlue = Color(0xFF3B82F6)
val SemanticPurple = Color(0xFFA855F7)
val SemanticGreen = Color(0xFF22C55E)
val SemanticOrange = Color(0xFFF97316)
val SemanticIndigo = Color(0xFF818CF8)
val SemanticCyan = Color(0xFF22D3EE)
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
    val customAccentHex: String = "#E81C25",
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
    val rose: Color = SemanticRose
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
            AppCustomization.GLASS_MINIMAL -> 0.46f
            AppCustomization.GLASS_CRYSTAL -> 0.22f
            else -> 0.30f
        }
        val baseBottom = when (customization.glassStyle) {
            AppCustomization.GLASS_MINIMAL -> 0.60f
            AppCustomization.GLASS_CRYSTAL -> 0.14f
            else -> 0.20f
        }
        val topAlpha = (baseTop + glassFrost * 0.56f).coerceIn(0.16f, 0.92f)
        val bottomAlpha = (baseBottom + glassFrost * 0.62f).coerceIn(0.10f, 0.94f)
        VeeryaColors(
            isDark = true,
            zenMode = zen,
            background = ObsidianBackground,
            surfaceGlass = if (zen) Color(0xFF0A0A0D) else Color(0xFF0E0E14).copy(alpha = topAlpha),
            surfaceElevated = if (zen) Color(0xFF121216) else Color(0xFF14141D).copy(alpha = (topAlpha + 0.16f).coerceAtMost(0.90f)),
            surfaceField = if (zen) Color(0xFF141418) else Color(0xFF171722).copy(alpha = (0.68f + glassFrost * 0.24f).coerceAtMost(0.94f)),
            foreground = ObsidianForeground,
            muted = ObsidianMuted,
            border = if (zen) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.14f + 0.16f * glassRefraction),
            accent = accentColor,
            accentSoft = accentColor.copy(alpha = if (zen) 0.12f else 0.16f),
            onAccent = onAccentColor,
            auraPrimary = if (zen) Color.Transparent else accentColor.copy(alpha = 0.22f * glassIntensity),
            auraSecondary = if (zen) Color.Transparent else Color(0xFF93C5FD).copy(alpha = 0.10f * glassIntensity),
            tabBarBackground = if (zen) Color(0xFF0B0B0E) else Color(0xFF0A0A10).copy(alpha = (0.50f + glassFrost * 0.38f).coerceAtMost(0.92f)),
            glassTop = if (zen) Color(0xFF0A0A0D) else Color(0xFF181A26).copy(alpha = topAlpha),
            glassBottom = if (zen) Color(0xFF0A0A0D) else Color(0xFF06060A).copy(alpha = bottomAlpha),
            glassSpecular = if (zen) Color.Transparent else Color.White.copy(alpha = 0.34f + 0.36f * glassRefraction),
            glassRimStart = if (zen) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.42f + 0.34f * glassRefraction),
            glassRimEnd = if (zen) Color.White.copy(alpha = 0.11f) else accentColor.copy(alpha = 0.24f + 0.40f * glassDispersion),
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
            dangerBg = Color(0x1AEF4444),
            dangerBorder = Color(0x40EF4444),
            dangerText = Color(0xFFFCA5A5)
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
            dangerText = Color(0xFFB91C1C)
        )
    }
}

val DarkVeeryaColors = resolveVeeryaColors(darkTheme = true)
val LightVeeryaColors = resolveVeeryaColors(darkTheme = false)

val LocalVeeryaColors = staticCompositionLocalOf { DarkVeeryaColors }

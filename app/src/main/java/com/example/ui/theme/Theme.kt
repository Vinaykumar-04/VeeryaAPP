package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization

@Composable
fun VeeryaCharyaTheme(
    darkTheme: Boolean,
    customization: AppCustomization = AppCustomization(),
    content: @Composable () -> Unit
) {
    val extendedColors = remember(darkTheme, customization) {
        resolveVeeryaColors(darkTheme = darkTheme, customization = customization)
    }

    val colorScheme = remember(extendedColors) {
        if (extendedColors.isDark) {
            darkColorScheme(
                primary = extendedColors.accent,
                onPrimary = extendedColors.onAccent,
                primaryContainer = extendedColors.accentSoft,
                onPrimaryContainer = Color.White,
                secondary = SemanticAmber,
                onSecondary = Color.Black,
                background = extendedColors.background,
                onBackground = extendedColors.foreground,
                surface = ObsidianSurface,
                onSurface = extendedColors.foreground,
                surfaceVariant = ObsidianSurface2,
                onSurfaceVariant = extendedColors.muted,
                surfaceContainerLowest = PureOledBlack,
                surfaceContainerLow = ObsidianSurface,
                surfaceContainer = ObsidianSurface2,
                surfaceContainerHigh = ObsidianSurface3,
                surfaceContainerHighest = ObsidianSurface3,
                outline = extendedColors.border,
                outlineVariant = extendedColors.border.copy(alpha = 0.60f),
                error = SemanticRed,
                onError = Color.Black,
                errorContainer = extendedColors.dangerBg,
                onErrorContainer = extendedColors.dangerText
            )
        } else {
            lightColorScheme(
                primary = extendedColors.accent,
                onPrimary = extendedColors.onAccent,
                primaryContainer = extendedColors.accentSoft,
                onPrimaryContainer = extendedColors.accent,
                secondary = SemanticAmber,
                onSecondary = Color.White,
                background = extendedColors.background,
                onBackground = extendedColors.foreground,
                surface = LightSurface,
                onSurface = extendedColors.foreground,
                surfaceVariant = LightSurface2,
                onSurfaceVariant = extendedColors.muted,
                outline = extendedColors.border,
                error = SemanticRed,
                onError = Color.White
            )
        }
    }

    val shapes = remember(extendedColors.cardCornerRadius) {
        val base = extendedColors.cardCornerRadius
        Shapes(
            small = RoundedCornerShape((base * 0.5f).coerceAtLeast(8.dp)),
            medium = RoundedCornerShape((base * 0.72f).coerceAtLeast(10.dp)),
            large = RoundedCornerShape(base),
            extraLarge = RoundedCornerShape(base + 4.dp)
        )
    }

    val haptics = com.example.ui.haptics.rememberVeeryaHaptics(
        enabled = customization.effectiveHapticLevel() != AppCustomization.HAPTIC_OFF,
        hapticLevel = customization.effectiveHapticLevel(),
        soundsEnabled = customization.soundsEnabled
    )

    val typography = remember(customization.textScaleKey) {
        resolveVeeryaTypography(customization.textScaleKey)
    }

    CompositionLocalProvider(
        LocalVeeryaColors provides extendedColors,
        com.example.ui.haptics.LocalVeeryaHaptics provides haptics
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = shapes,
            content = content
        )
    }
}

object VeeryaTheme {
    val colors: VeeryaColors
        @Composable
        get() = LocalVeeryaColors.current
}

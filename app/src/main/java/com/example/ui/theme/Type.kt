package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Unified editorial serif header font (Claude-style bold serif using Source Serif 4).
 */
@OptIn(ExperimentalTextApi::class)
val ClaudeSerifFontFamily = FontFamily(
    Font(
        resId = R.font.source_serif_4,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.source_serif_4,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.source_serif_4,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        resId = R.font.source_serif_4,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        resId = R.font.source_serif_4,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800))
    )
)

val PlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

/**
 * Canonical header font alias referenced across screens.
 */
val LumaEditorialFont = ClaudeSerifFontFamily

/**
 * Strict top-down visual typography hierarchy:
 * L1 Main Heading (38sp) -> L2 Hero Metric (30sp) -> L3 Section (20sp) ->
 * L4 Card Title (15sp) -> L5 Data (13sp) -> L6 Micro-Label (10sp).
 */
fun resolveVeeryaTypography(textScaleKey: String = "standard"): Typography {
    val scale = when (textScaleKey) {
        "compact" -> 0.92f
        "editorial" -> 1.08f
        else -> 1.0f
    }
    fun s(base: Float) = (base * scale).sp

    return Typography(
        displayLarge = TextStyle(
            fontFamily = ClaudeSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(42f),
            lineHeight = s(46f),
            letterSpacing = (-0.7).sp
        ),
        displayMedium = TextStyle(
            fontFamily = ClaudeSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(38f),
            lineHeight = s(42f),
            letterSpacing = (-0.6).sp
        ),
        displaySmall = TextStyle(
            fontFamily = ClaudeSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(34f),
            lineHeight = s(38f),
            letterSpacing = (-0.5).sp
        ),
        headlineLarge = TextStyle(
            fontFamily = ClaudeSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(30f),
            lineHeight = s(34f),
            letterSpacing = (-0.4).sp
        ),
        headlineMedium = TextStyle(
            fontFamily = ClaudeSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(24f),
            lineHeight = s(29f),
            letterSpacing = (-0.3).sp
        ),
        headlineSmall = TextStyle(
            fontFamily = ClaudeSerifFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(20f),
            lineHeight = s(25f),
            letterSpacing = (-0.2).sp
        ),
        titleLarge = TextStyle(
            fontFamily = ClaudeSerifFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = s(18f),
            lineHeight = s(23f),
            letterSpacing = (-0.15).sp
        ),
        titleMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(15f),
            lineHeight = s(20f),
            letterSpacing = (-0.1).sp
        ),
        titleSmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(13f),
            lineHeight = s(18f)
        ),
        bodyLarge = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(14f),
            lineHeight = s(20f)
        ),
        bodyMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(13f),
            lineHeight = s(18f)
        ),
        bodySmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = s(11.5f),
            lineHeight = s(15f)
        ),
        labelLarge = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(12.5f),
            lineHeight = s(16f),
            letterSpacing = 0.sp
        ),
        labelMedium = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = s(10f),
            lineHeight = s(13f),
            letterSpacing = 1.15.sp
        ),
        labelSmall = TextStyle(
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = s(10.5f),
            lineHeight = s(13f),
            letterSpacing = 0.2.sp
        )
    )
}

val VeeryaTypography: Typography = resolveVeeryaTypography("standard")

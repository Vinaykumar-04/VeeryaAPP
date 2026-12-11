package com.example.ui.components

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Watch
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppCustomization
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import com.example.ui.theme.colorToHexString
import com.example.ui.theme.contrastOnAccent
import com.example.ui.theme.parseHexColorOrNull
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Interactive HSV Color Wheel + Brightness Slider + #RRGGBB Hex Editor.
 */
@Composable
fun InteractiveColorWheelStudio(
    currentHex: String,
    isCustomActive: Boolean,
    isPro: Boolean,
    onSelectHex: (String) -> Unit,
    onRequestPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    val initialColor = remember(currentHex) {
        parseHexColorOrNull(currentHex) ?: Color(0xFFE50914)
    }
    val initialHsv = remember(initialColor) {
        FloatArray(3).also { AndroidColor.colorToHSV(initialColor.toArgb(), it) }
    }

    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var saturation by remember { mutableFloatStateOf(initialHsv[1]) }
    var brightness by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.25f)) }
    var hexInput by remember(currentHex) { mutableStateOf(AppCustomization.normalizeHexOrDefault(currentHex)) }

    LaunchedEffect(currentHex) {
        val parsed = parseHexColorOrNull(currentHex) ?: return@LaunchedEffect
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(parsed.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        brightness = hsv[2].coerceAtLeast(0.2f)
        hexInput = AppCustomization.normalizeHexOrDefault(currentHex)
    }

    val previewColor = remember(hue, saturation, brightness) {
        Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness)))
    }
    val previewHex = remember(previewColor) { colorToHexString(previewColor) }

    fun commitHsv(nextH: Float, nextS: Float, nextV: Float) {
        if (!isPro) {
            onRequestPro()
            return
        }
        hue = ((nextH % 360f) + 360f) % 360f
        saturation = nextS.coerceIn(0f, 1f)
        brightness = nextV.coerceIn(0.18f, 1f)
        val hex = colorToHexString(Color(AndroidColor.HSVToColor(floatArrayOf(hue, saturation, brightness))))
        hexInput = hex
        onSelectHex(hex)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated.copy(alpha = if (vc.isDark) 0.45f else 0.72f))
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Palette,
                    contentDescription = "Color Wheel",
                    tint = previewColor,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Color Wheel & HEX",
                    style = MaterialTheme.typography.titleSmall,
                    color = vc.foreground
                )
                if (!isPro) ProBadgeChip()
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(previewColor)
                    .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (isCustomActive) previewHex else "CUSTOM",
                    style = MaterialTheme.typography.labelMedium,
                    color = contrastOnAccent(previewColor)
                )
            }
        }

        // Circular HSV Touch Wheel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp),
            contentAlignment = Alignment.Center
        ) {
            val hueSweep = remember {
                listOf(
                    Color(0xFFFF0000),
                    Color(0xFFFFFF00),
                    Color(0xFF00FF00),
                    Color(0xFF00FFFF),
                    Color(0xFF0000FF),
                    Color(0xFFFF00FF),
                    Color(0xFFFF0000)
                )
            }
            Canvas(
                modifier = Modifier
                    .size(168.dp)
                    .testTag("settings_color_wheel")
                    .pointerInput(isPro, brightness) {
                        fun updateFromOffset(offset: Offset) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = minOf(cx, cy).coerceAtLeast(1f)
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy).coerceAtMost(maxR)
                            val angleDeg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 360f) % 360f
                            val sat = (dist / maxR).coerceIn(0f, 1f)
                            commitHsv(angleDeg, sat, brightness)
                        }
                        detectTapGestures { pos ->
                            haptics.select()
                            updateFromOffset(pos)
                        }
                    }
                    .pointerInput(isPro, brightness) {
                        fun updateFromOffset(offset: Offset) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val maxR = minOf(cx, cy).coerceAtLeast(1f)
                            val dx = offset.x - cx
                            val dy = offset.y - cy
                            val dist = hypot(dx, dy).coerceAtMost(maxR)
                            val angleDeg = ((atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 360f) % 360f
                            val sat = (dist / maxR).coerceIn(0f, 1f)
                            commitHsv(angleDeg, sat, brightness)
                        }
                        detectDragGestures { change, _ ->
                            change.consume()
                            updateFromOffset(change.position)
                        }
                    }
            ) {
                val r = size.minDimension / 2f
                // Full 360 hue sweep
                drawCircle(
                    brush = Brush.sweepGradient(colors = hueSweep, center = center),
                    radius = r,
                    center = center
                )
                // Radial white saturation blend
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.Transparent),
                        center = center,
                        radius = r
                    ),
                    radius = r,
                    center = center
                )
                // Brightness darkening veil
                if (brightness < 0.99f) {
                    drawCircle(
                        color = Color.Black.copy(alpha = (1f - brightness).coerceIn(0f, 0.82f)),
                        radius = r,
                        center = center
                    )
                }
                // Crisp outer glass bezel
                drawCircle(
                    color = Color.White.copy(alpha = 0.35f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                // Active reticle thumb
                val rad = hue * (PI / 180.0)
                val thumbX = center.x + (cos(rad) * r * saturation).toFloat()
                val thumbY = center.y + (sin(rad) * r * saturation).toFloat()
                val thumbPos = Offset(thumbX, thumbY)
                drawCircle(
                    color = Color.Black.copy(alpha = 0.45f),
                    radius = 12.dp.toPx(),
                    center = thumbPos
                )
                drawCircle(
                    color = previewColor,
                    radius = 9.5.dp.toPx(),
                    center = thumbPos
                )
                drawCircle(
                    color = Color.White,
                    radius = 10.5.dp.toPx(),
                    center = thumbPos,
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        // Brightness slider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "LIGHT",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted
            )
            Slider(
                value = brightness,
                onValueChange = { commitHsv(hue, saturation, it) },
                valueRange = 0.22f..1.0f,
                colors = SliderDefaults.colors(
                    thumbColor = previewColor,
                    activeTrackColor = previewColor,
                    inactiveTrackColor = vc.surfaceField
                ),
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${(brightness * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelMedium,
                color = vc.foreground
            )
        }

        // Direct #HEX code input
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StyledTextField(
                value = hexInput,
                onValueChange = { raw ->
                    val filtered = raw.uppercase(Locale.US)
                        .filter { it == '#' || it in '0'..'9' || it in 'A'..'F' }
                        .take(7)
                    hexInput = filtered
                    val valid = AppCustomization.normalizeHexOrNull(filtered)
                    if (valid != null) {
                        if (!isPro) {
                            onRequestPro()
                        } else {
                            onSelectHex(valid)
                        }
                    }
                },
                label = "HEX",
                placeholder = "#E50914",
                modifier = Modifier
                    .weight(1f)
                    .testTag("settings_hex_input")
            )
            Surface(
                onClick = {
                    val valid = AppCustomization.normalizeHexOrNull(hexInput)
                    if (valid != null) {
                        haptics.success()
                        if (!isPro) onRequestPro() else onSelectHex(valid)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = previewColor,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("settings_hex_apply_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Apply HEX",
                        tint = contrastOnAccent(previewColor),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Live Optical Glass Sliders: Refraction, Depth, Dispersion, Frost + Ambient Glow toggle.
 */
@Composable
fun GlassOpticsLabSection(
    customization: AppCustomization,
    isPro: Boolean,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onRequestPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(vc.surfaceElevated.copy(alpha = if (vc.isDark) 0.45f else 0.72f))
            .border(BorderStroke(1.dp, vc.border), RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = "Glass Optics",
                    tint = vc.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Glass Optics",
                    style = MaterialTheme.typography.titleSmall,
                    color = vc.foreground
                )
                if (!isPro) ProBadgeChip()
            }
            Surface(
                onClick = {
                    haptics.select()
                    onUpdateCustomization {
                        it.copy(
                            glassStyle = AppCustomization.GLASS_LIQUID,
                            glassRefraction = 0.50f,
                            glassDepth = 0.20f,
                            glassDispersion = 0.19f,
                            glassFrost = 0.0f,
                            ambientGlowEnabled = true
                        )
                    }
                },
                shape = RoundedCornerShape(999.dp),
                color = vc.surfaceField,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier.testTag("settings_optics_reset_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reset Optics",
                        tint = vc.muted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "50/20/19/0",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.foreground
                    )
                }
            }
        }

        OpticsSliderRow(
            label = "REFRACTION",
            valueLabel = "${(customization.glassRefraction * 100).roundToInt()}%",
            value = customization.glassRefraction,
            range = 0f..1f,
            onChange = { next ->
                if (!isPro) onRequestPro()
                else onUpdateCustomization { it.copy(glassRefraction = next) }
            }
        )
        OpticsSliderRow(
            label = "DEPTH",
            valueLabel = "${(customization.glassDepth * 100).roundToInt()}%",
            value = customization.glassDepth,
            range = 0f..1f,
            onChange = { next ->
                if (!isPro) onRequestPro()
                else onUpdateCustomization { it.copy(glassDepth = next) }
            }
        )
        OpticsSliderRow(
            label = "DISPERSION",
            valueLabel = "${(customization.glassDispersion * 100).roundToInt()}",
            value = customization.glassDispersion,
            range = 0f..0.40f,
            onChange = { next ->
                if (!isPro) onRequestPro()
                else onUpdateCustomization { it.copy(glassDispersion = next) }
            }
        )
        OpticsSliderRow(
            label = "FROST",
            valueLabel = "${(customization.glassFrost * 100).roundToInt()}%",
            value = customization.glassFrost,
            range = 0f..1f,
            onChange = { next ->
                if (!isPro) onRequestPro()
                else onUpdateCustomization { it.copy(glassFrost = next) }
            }
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Ambient Caustic Glow",
                style = MaterialTheme.typography.titleSmall,
                color = vc.foreground
            )
            Switch(
                checked = customization.ambientGlowEnabled,
                onCheckedChange = { enabled ->
                    haptics.select()
                    onUpdateCustomization { it.copy(ambientGlowEnabled = enabled) }
                },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = vc.onAccent,
                    checkedTrackColor = vc.accent
                ),
                modifier = Modifier.testTag("settings_ambient_glow_switch")
            )
        }
    }
}

@Composable
private fun OpticsSliderRow(
    label: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val vc = VeeryaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, style = MaterialTheme.typography.labelMedium, color = vc.muted)
            Text(text = valueLabel, style = MaterialTheme.typography.labelMedium, color = vc.foreground)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = vc.accent,
                activeTrackColor = vc.accent,
                inactiveTrackColor = vc.surfaceField
            )
        )
    }
}

/**
 * Deep Custom Preferences Studio: Typography Scale, Minimal Text, Units, Clock,
 * Home Bento Visibility, and Smartwatch Biometric Baselines.
 */
@Composable
fun CustomPreferencesStudioCard(
    customization: AppCustomization,
    isPro: Boolean,
    onUpdateCustomization: ((AppCustomization) -> AppCustomization) -> Unit,
    onRequestPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. TYPOGRAPHY & DISPLAY STUDIO
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SectionHeading(title = "Display & Units")
            LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "TEXT SCALE",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                Spacer(modifier = Modifier.height(6.dp))
                val scaleOptions = listOf("Compact", "Standard", "Editorial")
                val selectedScale = when (customization.textScaleKey) {
                    AppCustomization.TEXT_SCALE_COMPACT -> "Compact"
                    AppCustomization.TEXT_SCALE_EDITORIAL -> "Editorial"
                    else -> "Standard"
                }
                IosSegmentedControl(
                    options = scaleOptions,
                    selectedOption = selectedScale,
                    onSelect = { label ->
                        haptics.select()
                        val key = when (label) {
                            "Compact" -> AppCustomization.TEXT_SCALE_COMPACT
                            "Editorial" -> AppCustomization.TEXT_SCALE_EDITORIAL
                            else -> AppCustomization.TEXT_SCALE_STANDARD
                        }
                        onUpdateCustomization { it.copy(textScaleKey = key) }
                    },
                    testTagPrefix = "settings_text_scale"
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Minimal Text",
                        style = MaterialTheme.typography.titleSmall,
                        color = vc.foreground
                    )
                    Switch(
                        checked = customization.minimalTextMode,
                        onCheckedChange = { enabled ->
                            haptics.select()
                            onUpdateCustomization { it.copy(minimalTextMode = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent
                        ),
                        modifier = Modifier.testTag("settings_minimal_text_switch")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "CLOCK", style = MaterialTheme.typography.labelMedium, color = vc.muted)
                        Spacer(modifier = Modifier.height(5.dp))
                        IosSegmentedControl(
                            options = listOf("12h", "24h"),
                            selectedOption = if (customization.use24HourClock) "24h" else "12h",
                            onSelect = { opt ->
                                haptics.select()
                                onUpdateCustomization { it.copy(use24HourClock = opt == "24h") }
                            },
                            testTagPrefix = "settings_clock"
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "WATER", style = MaterialTheme.typography.labelMedium, color = vc.muted)
                        Spacer(modifier = Modifier.height(5.dp))
                        IosSegmentedControl(
                            options = listOf("L", "oz"),
                            selectedOption = customization.hydrationUnit,
                            onSelect = { opt ->
                                haptics.select()
                                onUpdateCustomization { it.copy(hydrationUnit = opt) }
                            },
                            testTagPrefix = "settings_water_unit"
                        )
                    }
                }
            }
        }

        // 2. HOME BENTO LAYOUT & REORDER STUDIO
        HomeBentoReorderCard(
            customization = customization,
            onUpdateCustomization = onUpdateCustomization
        )

        // 3. WATCH & BIOMETRIC BASELINES (PRO)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SectionHeading(title = "Biometrics", modifier = Modifier.weight(1f))
                if (!isPro) ProBadgeChip()
            }
            LumaBentoCard(contentPadding = PaddingValues(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Watch,
                            contentDescription = "Auto Sync",
                            tint = vc.cyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Auto-Sync Watch",
                            style = MaterialTheme.typography.titleSmall,
                            color = vc.foreground
                        )
                    }
                    Switch(
                        checked = customization.autoSyncWatchVitals,
                        onCheckedChange = { enabled ->
                            haptics.select()
                            if (!isPro) onRequestPro()
                            else onUpdateCustomization { it.copy(autoSyncWatchVitals = enabled) }
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = vc.onAccent,
                            checkedTrackColor = vc.accent
                        ),
                        modifier = Modifier.testTag("settings_auto_sync_watch_switch")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                OpticsSliderRow(
                    label = "RESTING HR BASELINE",
                    valueLabel = "${customization.restingHrBaselineBpm} bpm",
                    value = customization.restingHrBaselineBpm.toFloat(),
                    range = 45f..90f,
                    onChange = { next ->
                        if (!isPro) onRequestPro()
                        else onUpdateCustomization { it.copy(restingHrBaselineBpm = next.roundToInt()) }
                    }
                )

                OpticsSliderRow(
                    label = "SLEEP GOAL",
                    valueLabel = String.format(Locale.US, "%.1fh", customization.sleepTargetHours),
                    value = customization.sleepTargetHours.toFloat(),
                    range = 5.5f..10.0f,
                    onChange = { next ->
                        val rounded = (next * 2f).roundToInt() / 2.0
                        onUpdateCustomization { it.copy(sleepTargetHours = rounded) }
                    }
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "DEFAULT POUR",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                Spacer(modifier = Modifier.height(6.dp))
                val pourOptions = listOf("200ml", "250ml", "350ml", "500ml")
                val selectedPour = "${customization.defaultWaterPourMl}ml"
                IosSegmentedControl(
                    options = pourOptions,
                    selectedOption = if (selectedPour in pourOptions) selectedPour else "250ml",
                    onSelect = { opt ->
                        haptics.select()
                        val ml = opt.removeSuffix("ml").toIntOrNull() ?: 250
                        onUpdateCustomization { it.copy(defaultWaterPourMl = ml) }
                    },
                    testTagPrefix = "settings_default_pour"
                )
            }
        }
    }
}

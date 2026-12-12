package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppCustomization
import com.example.data.WorkoutConstraints
import com.example.firebase.ProfileConstraints
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StyledTextField
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import java.util.Locale
import kotlin.math.roundToInt

private val WelcomeBg = Color(0xFF000000)
private val WelcomeCard = Color(0xFF0D0D0D)
private val WelcomeBorder = Color(0xFF1F1F1F)
private val WelcomeCrimson = Color(0xFFE50914)
private val WelcomeMuted = Color(0xFF8E8E93)

private data class WelcomeGoalOption(
    val key: String,
    val subtitle: String,
    val icon: ImageVector,
    val defaultSteps: Int,
    val defaultWaterL: Double
)

private val welcomeGoalOptions = listOf(
    WelcomeGoalOption("Discipline", "Daily rhythm & strength", Icons.Filled.VerifiedUser, 10_000, 3.0),
    WelcomeGoalOption("Cut", "Lean muscle definition", Icons.Filled.LocalFireDepartment, 10_000, 3.5),
    WelcomeGoalOption("Bulk", "Build size & power", Icons.Filled.FitnessCenter, 8_000, 3.5),
    WelcomeGoalOption("Fat Loss", "Steady caloric deficit", Icons.Filled.Bolt, 12_000, 3.5),
    WelcomeGoalOption("Maintenance", "Sustain peak energy", Icons.Filled.Scale, 8_000, 3.0)
)

/**
 * First-time post-login Welcome & Profile Setup flow.
 * Captures profile photo (zero-permission Android Photo Picker), Name, Gender,
 * Age, Height, Weight, Goal, plus auto-calibrated daily steps & hydration targets.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FirstLoginWelcomeScreen(
    initialDisplayName: String,
    initialGender: String,
    initialAgeYears: Int,
    initialHeightCm: Double,
    initialWeightKg: Double,
    initialWeightUnit: String,
    initialPrimaryGoal: String,
    initialStepTarget: Int,
    initialWaterTargetLiters: Double,
    profilePhotoPath: String,
    onSelectProfilePhoto: (Uri) -> Unit,
    onClearProfilePhoto: () -> Unit,
    onComplete: (
        displayName: String,
        gender: String,
        ageYears: Int?,
        heightCm: Double?,
        weightKg: Double?,
        weightUnit: String,
        primaryGoal: String,
        dailyStepTarget: Int,
        dailyWaterTargetLiters: Double
    ) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current

    var step by remember { mutableIntStateOf(0) } // 0 = Identity, 1 = Body, 2 = Goal

    var nameInput by remember(initialDisplayName) {
        mutableStateOf(
            initialDisplayName.takeIf {
                it.isNotBlank() && !it.equals("Warrior", ignoreCase = true) && !it.equals("Guest Warrior", ignoreCase = true)
            }.orEmpty()
        )
    }
    var selectedGender by remember(initialGender) {
        mutableStateOf(if (initialGender in AppCustomization.ALLOWED_GENDERS) initialGender else "Male")
    }
    var weightUnit by remember(initialWeightUnit) {
        mutableStateOf(if (initialWeightUnit == "lbs") "lbs" else "kg")
    }
    var ageInput by remember(initialAgeYears) {
        mutableStateOf(if (initialAgeYears in 13..100) initialAgeYears.toString() else "")
    }
    var heightInput by remember(initialHeightCm) {
        mutableStateOf(
            if (initialHeightCm in 100.0..250.0) {
                if (initialHeightCm % 1.0 == 0.0) initialHeightCm.toInt().toString()
                else String.format(Locale.US, "%.1f", initialHeightCm)
            } else ""
        )
    }
    var weightInput by remember(initialWeightKg, initialWeightUnit) {
        mutableStateOf(
            if (initialWeightKg in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG) {
                val display = if (initialWeightUnit == "lbs") initialWeightKg * 2.20462 else initialWeightKg
                String.format(Locale.US, "%.0f", display)
            } else ""
        )
    }
    var selectedGoal by remember(initialPrimaryGoal) {
        mutableStateOf(if (initialPrimaryGoal in ProfileConstraints.ALLOWED_GOALS) initialPrimaryGoal else "Discipline")
    }
    var selectedStepTarget by remember(initialStepTarget) {
        mutableIntStateOf(initialStepTarget.coerceIn(6_000, 14_000))
    }
    var selectedWaterTarget by remember(initialWaterTargetLiters) {
        mutableStateOf(initialWaterTargetLiters.coerceIn(2.0, 4.5))
    }

    // Zero-permission Android Photo Picker (Google Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            haptics.success()
            onSelectProfilePhoto(uri)
        }
    }

    val launchPhotoPicker: () -> Unit = {
        haptics.tap()
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    BackHandler(enabled = step > 0) {
        haptics.tap()
        step -= 1
    }

    val parsedAge = ageInput.toIntOrNull()?.takeIf { it in 13..100 }
    val parsedHeight = heightInput.toDoubleOrNull()?.takeIf { it.isFinite() && it in 100.0..250.0 }
    val parsedWeightRaw = weightInput.toDoubleOrNull()
    val parsedWeightKg = parsedWeightRaw
        ?.let { if (weightUnit == "lbs") it / 2.20462 else it }
        ?.takeIf { it.isFinite() && it in WorkoutConstraints.MIN_BODY_WEIGHT_KG..WorkoutConstraints.MAX_BODY_WEIGHT_KG }

    val ageInvalid = ageInput.isNotBlank() && parsedAge == null
    val heightInvalid = heightInput.isNotBlank() && parsedHeight == null
    val weightInvalid = weightInput.isNotBlank() && parsedWeightKg == null

    val estimatedCalories: Int? = remember(selectedGender, parsedAge, parsedHeight, parsedWeightKg, selectedGoal) {
        if (parsedAge == null || parsedHeight == null || parsedWeightKg == null) return@remember null
        val genderOffset = when (selectedGender) {
            "Male" -> 5.0
            "Female" -> -161.0
            else -> -78.0
        }
        val bmr = 10.0 * parsedWeightKg + 6.25 * parsedHeight - 5.0 * parsedAge + genderOffset
        val tdee = bmr * 1.45
        val adj = when (selectedGoal) {
            "Cut" -> -350.0
            "Fat Loss" -> -450.0
            "Bulk" -> 300.0
            else -> 0.0
        }
        (tdee + adj).roundToInt().coerceIn(1300, 4200)
    }

    val estimatedBmi: Double? = remember(parsedHeight, parsedWeightKg) {
        if (parsedHeight == null || parsedWeightKg == null) null
        else {
            val hMeters = parsedHeight / 100.0
            parsedWeightKg / (hMeters * hMeters)
        }
    }

    val finishOnboarding: () -> Unit = {
        haptics.milestone()
        onComplete(
            nameInput.trim().ifBlank { initialDisplayName.ifBlank { "Warrior" } },
            selectedGender,
            parsedAge,
            parsedHeight,
            parsedWeightKg,
            weightUnit,
            selectedGoal,
            selectedStepTarget,
            selectedWaterTarget
        )
    }

    val bgColor = if (vc.isDark) WelcomeBg else vc.background
    val cardColor = if (vc.isDark) WelcomeCard else vc.surfaceElevated
    val borderColor = if (vc.isDark) WelcomeBorder else vc.border
    val mutedColor = if (vc.isDark) WelcomeMuted else vc.muted
    val crimson = if (vc.isDark) WelcomeCrimson else vc.accent

    val auraTransition = rememberInfiniteTransition(label = "welcome_aura_pulse")
    val auraAlpha by auraTransition.animateFloat(
        initialValue = if (vc.isDark) 0.14f else 0.08f,
        targetValue = if (vc.isDark) 0.25f else 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "welcome_aura_alpha"
    )

    val avatarRingPalette = remember(crimson) {
        listOf(
            "Crimson" to crimson,
            "Gold" to Color(0xFFD4AF37),
            "Emerald" to Color(0xFF10B981),
            "Silver" to Color(0xFFE5E5EA)
        )
    }
    var selectedAvatarRingIndex by remember { mutableIntStateOf(0) }
    val activeAvatarRingColor = avatarRingPalette.getOrNull(selectedAvatarRingIndex)?.second ?: crimson
    val firstNamePreview = nameInput.trim().substringBefore(" ").ifBlank { "" }

    val estimatedProteinG: Int? = remember(parsedWeightKg, selectedGoal) {
        if (parsedWeightKg == null) null
        else {
            val factor = when (selectedGoal) {
                "Cut", "Fat Loss" -> 2.1
                "Bulk" -> 1.9
                else -> 1.8
            }
            (parsedWeightKg * factor).roundToInt().coerceIn(75, 260)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            crimson.copy(alpha = auraAlpha),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.08f),
                        radius = size.width * 0.96f
                    ),
                    radius = size.width * 0.96f,
                    center = Offset(size.width * 0.5f, size.height * 0.08f)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("first_login_welcome_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.TopCenter)
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top bar: Back button (steps 1..2), 3-segment crimson progress bar, Skip action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (step > 0) {
                    Surface(
                        onClick = {
                            haptics.tap()
                            step -= 1
                        },
                        shape = CircleShape,
                        color = cardColor,
                        border = BorderStroke(1.dp, borderColor),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("welcome_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = vc.foreground,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Segmented step bar
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    repeat(3) { idx ->
                        val active = idx <= step
                        val segColor by animateColorAsState(
                            targetValue = if (active) crimson else borderColor,
                            animationSpec = tween(220),
                            label = "welcome_step_seg_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(segColor)
                        )
                    }
                }

                Surface(
                    onClick = finishOnboarding,
                    shape = RoundedCornerShape(999.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("welcome_skip_button")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Skip",
                            style = MaterialTheme.typography.labelLarge,
                            color = mutedColor,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main scrollable step content
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = {
                        val forward = targetState > initialState
                        (slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
                        ) { width -> if (forward) width / 3 else -width / 3 } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(160)) { width -> if (forward) -width / 4 else width / 4 } + fadeOut(tween(140)))
                    },
                    label = "first_login_welcome_step"
                ) { activeStep ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        when (activeStep) {
                            0 -> {
                                // STEP 1: WELCOME IDENTITY + PROFILE PICTURE + NAME + GENDER
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "WELCOME TO VEERYA CHARYA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = crimson,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.6.sp
                                    )
                                    Text(
                                        text = "Set up your profile",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = vc.foreground
                                    )
                                    Text(
                                        text = "Personalize your daily Charya, workouts, and fuel targets.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mutedColor
                                    )
                                }

                                // Circular Profile Photo Medallion
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(116.dp)
                                            .testTag("welcome_profile_photo_picker"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(116.dp)
                                                .clip(CircleShape)
                                                .border(2.5.dp, activeAvatarRingColor, CircleShape)
                                                .background(cardColor)
                                                .clickable(onClick = launchPhotoPicker),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ProfileAvatar(
                                                photoPath = profilePhotoPath,
                                                displayName = nameInput.ifBlank { initialDisplayName.ifBlank { "V" } },
                                                size = 106.dp,
                                                borderColor = Color.Transparent,
                                                contentDescription = "Choose profile picture"
                                            )
                                        }

                                        // Floating camera badge
                                        Surface(
                                            onClick = launchPhotoPicker,
                                            shape = CircleShape,
                                            color = crimson,
                                            border = BorderStroke(2.dp, bgColor),
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(36.dp)
                                                .testTag("welcome_photo_camera_badge")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.AddAPhoto,
                                                    contentDescription = "Add profile photo",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            onClick = launchPhotoPicker,
                                            shape = RoundedCornerShape(999.dp),
                                            color = cardColor,
                                            border = BorderStroke(1.dp, borderColor),
                                            modifier = Modifier.heightIn(min = 36.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = if (profilePhotoPath.isNotBlank()) "Change photo" else "Add photo",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = vc.foreground,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }

                                        if (profilePhotoPath.isNotBlank()) {
                                            Surface(
                                                onClick = {
                                                    haptics.tap()
                                                    onClearProfilePhoto()
                                                },
                                                shape = RoundedCornerShape(999.dp),
                                                color = cardColor,
                                                border = BorderStroke(1.dp, borderColor),
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .testTag("welcome_remove_photo_button")
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Close,
                                                        contentDescription = "Remove photo",
                                                        tint = mutedColor,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                    Text(
                                                        text = "Remove",
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = mutedColor
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Profile Avatar Ring Customization Swatches
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        avatarRingPalette.forEachIndexed { idx, (label, color) ->
                                            val selected = selectedAvatarRingIndex == idx
                                            Box(
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(color.copy(alpha = if (selected) 1f else 0.45f))
                                                    .border(
                                                        width = if (selected) 2.dp else 1.dp,
                                                        color = if (selected) Color.White else borderColor,
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        haptics.select()
                                                        selectedAvatarRingIndex = idx
                                                    }
                                                    .testTag("welcome_avatar_ring_${label.lowercase()}")
                                            )
                                        }
                                    }
                                }

                                // Name & Gender obsidian card
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cardColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        StyledTextField(
                                            value = nameInput,
                                            onValueChange = { if (it.length <= 40) nameInput = it },
                                            label = "Your Name",
                                            placeholder = "Enter your name",
                                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("welcome_name_input")
                                        )

                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(
                                                text = "GENDER",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mutedColor,
                                                fontWeight = FontWeight.SemiBold,
                                                letterSpacing = 1.sp
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                AppCustomization.ALLOWED_GENDERS.forEach { option ->
                                                    val active = selectedGender == option
                                                    Surface(
                                                        onClick = {
                                                            haptics.select()
                                                            selectedGender = option
                                                        },
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = if (active) crimson.copy(alpha = 0.14f) else bgColor,
                                                        border = BorderStroke(
                                                            1.dp,
                                                            if (active) crimson else borderColor
                                                        ),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .heightIn(min = 48.dp)
                                                            .testTag("welcome_gender_${option.lowercase()}")
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Text(
                                                                text = option,
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = if (active) Color.White else mutedColor,
                                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> {
                                // STEP 2: BODY CALIBRATION (AGE · HEIGHT · WEIGHT)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "BODY CALIBRATION",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = crimson,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.6.sp
                                    )
                                    Text(
                                        text = "Your body metrics",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = vc.foreground
                                    )
                                    Text(
                                        text = "Used to calculate calorie burn and daily nutrition targets.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mutedColor
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = cardColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            StyledTextField(
                                                value = ageInput,
                                                onValueChange = { raw ->
                                                    val digits = raw.filter { it.isDigit() }.take(3)
                                                    ageInput = digits
                                                },
                                                label = "Age",
                                                placeholder = "25",
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("welcome_age_input")
                                            )
                                            StyledTextField(
                                                value = heightInput,
                                                onValueChange = { raw ->
                                                    heightInput = filterDecimalInput(raw, maxDigits = 3)
                                                },
                                                label = "Height (cm)",
                                                placeholder = "175",
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("welcome_height_input")
                                            )
                                        }

                                        if (parsedHeight != null) {
                                            val totalInches = (parsedHeight / 2.54).roundToInt()
                                            val ft = totalInches / 12
                                            val inches = totalInches % 12
                                            Text(
                                                text = "≈ ${ft}′${inches}″",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mutedColor
                                            )
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            StyledTextField(
                                                value = weightInput,
                                                onValueChange = { raw ->
                                                    weightInput = filterDecimalInput(raw, maxDigits = 3)
                                                },
                                                label = "Weight ($weightUnit)",
                                                placeholder = if (weightUnit == "lbs") "154" else "70",
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("welcome_weight_input")
                                            )

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                modifier = Modifier.padding(bottom = 2.dp)
                                            ) {
                                                listOf("kg", "lbs").forEach { unit ->
                                                    val active = weightUnit == unit
                                                    Surface(
                                                        onClick = {
                                                            if (weightUnit != unit) {
                                                                haptics.select()
                                                                val currentVal = weightInput.toDoubleOrNull()
                                                                if (currentVal != null && currentVal > 0.0) {
                                                                    val converted = if (unit == "lbs") currentVal * 2.20462 else currentVal / 2.20462
                                                                    weightInput = String.format(Locale.US, "%.0f", converted)
                                                                }
                                                                weightUnit = unit
                                                            }
                                                        },
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = if (active) crimson.copy(alpha = 0.16f) else bgColor,
                                                        border = BorderStroke(1.dp, if (active) crimson else borderColor),
                                                        modifier = Modifier
                                                            .heightIn(min = 48.dp)
                                                            .testTag("welcome_unit_$unit")
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(horizontal = 14.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text(
                                                                text = unit.uppercase(),
                                                                style = MaterialTheme.typography.labelMedium,
                                                                color = if (active) Color.White else mutedColor,
                                                                fontWeight = FontWeight.Bold
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        val errText = when {
                                            ageInvalid -> "Enter an age between 13 and 100."
                                            heightInvalid -> "Enter height between 100 and 250 cm."
                                            weightInvalid -> if (weightUnit == "lbs") "Enter weight between 66 and 550 lbs." else "Enter weight between 30 and 250 kg."
                                            else -> null
                                        }
                                        if (errText != null) {
                                            Text(
                                                text = errText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = crimson
                                            )
                                        }
                                    }
                                }

                                // Live Calibration Preview Card
                                if (estimatedCalories != null || estimatedBmi != null) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = crimson.copy(alpha = 0.09f),
                                        border = BorderStroke(1.dp, crimson.copy(alpha = 0.38f)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (estimatedCalories != null) {
                                                Column {
                                                    Text(
                                                        text = "DAILY FUEL",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = crimson,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "$estimatedCalories kcal",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = vc.foreground,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            if (estimatedProteinG != null) {
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "PROTEIN",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = mutedColor
                                                    )
                                                    Text(
                                                        text = "${estimatedProteinG}g",
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = vc.foreground,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            if (estimatedBmi != null) {
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = "BMI",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = mutedColor
                                                    )
                                                    Text(
                                                        text = String.format(Locale.US, "%.1f", estimatedBmi),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = vc.foreground,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {
                                // STEP 3: PRIMARY GOAL + DAILY TARGETS
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (firstNamePreview.isNotBlank()) "MISSION FOR ${firstNamePreview.uppercase()}" else "PRIMARY GOAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = crimson,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.6.sp
                                    )
                                    Text(
                                        text = "Choose your fitness goal",
                                        style = MaterialTheme.typography.headlineMedium.copy(
                                            fontSize = 30.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = vc.foreground
                                    )
                                    Text(
                                        text = "We'll calibrate your daily calories, steps, and hydration.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mutedColor
                                    )
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    welcomeGoalOptions.forEach { goal ->
                                        val active = selectedGoal == goal.key
                                        val checkScale by animateFloatAsState(
                                            targetValue = if (active) 1f else 0.85f,
                                            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                                            label = "goal_scale_${goal.key}"
                                        )
                                        Surface(
                                            onClick = {
                                                haptics.select()
                                                selectedGoal = goal.key
                                                selectedStepTarget = goal.defaultSteps
                                                selectedWaterTarget = goal.defaultWaterL
                                            },
                                            shape = RoundedCornerShape(18.dp),
                                            color = if (active) crimson.copy(alpha = 0.13f) else cardColor,
                                            border = BorderStroke(
                                                width = if (active) 1.5.dp else 1.dp,
                                                color = if (active) crimson else borderColor
                                            ),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 64.dp)
                                                .testTag("welcome_goal_${goal.key.lowercase().replace(" ", "_")}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(if (active) crimson else bgColor)
                                                        .border(
                                                            1.dp,
                                                            if (active) crimson else borderColor,
                                                            RoundedCornerShape(12.dp)
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = goal.icon,
                                                        contentDescription = null,
                                                        tint = if (active) Color.White else mutedColor,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = goal.key,
                                                        style = MaterialTheme.typography.titleMedium,
                                                        color = vc.foreground,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = goal.subtitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = mutedColor
                                                    )
                                                }

                                                Box(
                                                    modifier = Modifier
                                                        .size((24 * checkScale).dp)
                                                        .clip(CircleShape)
                                                        .background(if (active) crimson else Color.Transparent)
                                                        .border(
                                                            1.5.dp,
                                                            if (active) crimson else borderColor,
                                                            CircleShape
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    if (active) {
                                                        Icon(
                                                            imageVector = Icons.Filled.Check,
                                                            contentDescription = "Selected",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Smart extra targets (Steps & Water)
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = cardColor,
                                    border = BorderStroke(1.dp, borderColor),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "DAILY TARGETS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mutedColor,
                                            fontWeight = FontWeight.SemiBold,
                                            letterSpacing = 1.sp
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(6_000 to "6k steps", 8_000 to "8k steps", 10_000 to "10k steps", 12_000 to "12k steps").forEach { (steps, label) ->
                                                val active = selectedStepTarget == steps
                                                Surface(
                                                    onClick = {
                                                        haptics.select()
                                                        selectedStepTarget = steps
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (active) crimson.copy(alpha = 0.16f) else bgColor,
                                                    border = BorderStroke(1.dp, if (active) crimson else borderColor),
                                                    modifier = Modifier.heightIn(min = 40.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (active) Color.White else mutedColor,
                                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            listOf(2.5, 3.0, 3.5, 4.0).forEach { liters ->
                                                val active = kotlin.math.abs(selectedWaterTarget - liters) < 0.05
                                                Surface(
                                                    onClick = {
                                                        haptics.select()
                                                        selectedWaterTarget = liters
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (active) crimson.copy(alpha = 0.16f) else bgColor,
                                                    border = BorderStroke(1.dp, if (active) crimson else borderColor),
                                                    modifier = Modifier.heightIn(min = 40.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = String.format(Locale.US, "%.1fL water", liters),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = if (active) Color.White else mutedColor,
                                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Primary bottom CTA
            val canProceed = when (step) {
                0 -> true
                1 -> !ageInvalid && !heightInvalid && !weightInvalid
                else -> true
            }
            PrimaryAccentButton(
                text = if (step < 2) "Continue" else "Start My Charya",
                icon = if (step < 2) Icons.AutoMirrored.Filled.ArrowForward else Icons.Filled.Check,
                enabled = canProceed,
                onClick = {
                    if (step < 2) {
                        haptics.tap()
                        step += 1
                    } else {
                        finishOnboarding()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("welcome_primary_cta_button")
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Step ${step + 1} of 3 · Editable anytime in Profile",
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun filterDecimalInput(raw: String, maxDigits: Int): String {
    val sb = StringBuilder()
    var dotSeen = false
    var wholeCount = 0
    var fracCount = 0
    for (ch in raw) {
        when {
            ch.isDigit() -> {
                if (!dotSeen && wholeCount < maxDigits) {
                    sb.append(ch)
                    wholeCount++
                } else if (dotSeen && fracCount < 1) {
                    sb.append(ch)
                    fracCount++
                }
            }
            ch == '.' && !dotSeen && sb.isNotEmpty() -> {
                dotSeen = true
                sb.append(ch)
            }
        }
    }
    return sb.toString()
}

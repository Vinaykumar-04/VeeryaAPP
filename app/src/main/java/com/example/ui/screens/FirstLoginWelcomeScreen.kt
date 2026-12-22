package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppCustomization
import com.example.data.WorkoutConstraints
import com.example.firebase.ProfileConstraints
import com.example.ui.components.PrimaryAccentButton
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.StyledTextField
import com.example.ui.components.VerticalMeasureTape
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class WelcomeStep {
    HERO,
    IDENTITY,
    AGE,
    HEIGHT,
    WEIGHT,
    TARGET_WEIGHT,
    GOAL
}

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
 * First-time post-login Welcome Hero & Swipe-Up Interactive Questionnaire.
 * Starts with a full-bleed original Veerya V logo hero and main app line;
 * swiping up transitions into a minimal step-by-step setup featuring a tactile
 * vertical measuring-tape ruler along the left edge for Age, Height, Weight,
 * and Target Weight.
 */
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
    initialTargetWeightKg: Double = 0.0,
    onComplete: (
        displayName: String,
        gender: String,
        ageYears: Int?,
        heightCm: Double?,
        weightKg: Double?,
        weightUnit: String,
        primaryGoal: String,
        dailyStepTarget: Int,
        dailyWaterTargetLiters: Double,
        targetWeightKg: Double?
    ) -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val scope = rememberCoroutineScope()
    val heroSwipeThresholdPx = with(LocalDensity.current) { -72.dp.toPx() }

    var currentStep by remember { mutableStateOf(WelcomeStep.HERO) }

    var nameInput by remember(initialDisplayName) {
        mutableStateOf(
            initialDisplayName.takeIf {
                it.isNotBlank() &&
                    !it.equals("Warrior", ignoreCase = true) &&
                    !it.equals("Guest Warrior", ignoreCase = true)
            }.orEmpty()
        )
    }
    var selectedGender by remember(initialGender) {
        mutableStateOf(if (initialGender in AppCustomization.ALLOWED_GENDERS) initialGender else "Male")
    }
    var weightUnit by remember(initialWeightUnit) {
        mutableStateOf(if (initialWeightUnit == "lbs") "lbs" else "kg")
    }
    var heightUnit by remember { mutableStateOf("cm") }

    var ageYears by remember(initialAgeYears) {
        mutableIntStateOf(if (initialAgeYears in 13..100) initialAgeYears else 24)
    }
    var heightCm by remember(initialHeightCm) {
        mutableDoubleStateOf(if (initialHeightCm in 120.0..230.0) initialHeightCm else 174.0)
    }
    var weightKg by remember(initialWeightKg) {
        mutableDoubleStateOf(
            if (initialWeightKg in 35.0..180.0) (initialWeightKg * 2.0).roundToInt() / 2.0 else 72.0
        )
    }
    var targetWeightKg by remember(initialTargetWeightKg, initialWeightKg) {
        val seed = when {
            initialTargetWeightKg in 35.0..180.0 -> initialTargetWeightKg
            initialWeightKg in 35.0..180.0 -> (initialWeightKg - 4.0).coerceAtLeast(45.0)
            else -> 68.0
        }
        mutableDoubleStateOf((seed * 2.0).roundToInt() / 2.0)
    }
    var selectedGoal by remember(initialPrimaryGoal) {
        mutableStateOf(if (initialPrimaryGoal in ProfileConstraints.ALLOWED_GOALS) initialPrimaryGoal else "Discipline")
    }
    var hasManuallyPickedGoal by remember { mutableStateOf(false) }
    var selectedStepTarget by remember(initialStepTarget) {
        mutableIntStateOf(initialStepTarget.coerceIn(6_000, 14_000))
    }
    var selectedWaterTarget by remember(initialWaterTargetLiters) {
        mutableDoubleStateOf(initialWaterTargetLiters.coerceIn(2.0, 4.5))
    }
    val suggestedGoalKey = remember(weightKg, targetWeightKg) {
        val diff = targetWeightKg - weightKg
        when {
            diff <= -1.5 -> "Cut"
            diff >= 1.5 -> "Bulk"
            else -> "Maintenance"
        }
    }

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

    val stepList = remember { WelcomeStep.entries }
    val stepIndex = stepList.indexOf(currentStep)

    val goNext: () -> Unit = {
        haptics.select()
        val next = stepList.getOrNull(stepIndex + 1)
        if (next == WelcomeStep.GOAL && !hasManuallyPickedGoal) {
            selectedGoal = suggestedGoalKey
            welcomeGoalOptions.firstOrNull { it.key == suggestedGoalKey }?.let { opt ->
                selectedStepTarget = opt.defaultSteps
                selectedWaterTarget = opt.defaultWaterL
            }
        }
        if (next != null) currentStep = next
    }
    val goBack: () -> Unit = {
        haptics.tap()
        val prev = stepList.getOrNull(stepIndex - 1)
        if (prev != null) currentStep = prev
    }

    BackHandler(enabled = stepIndex > 0) {
        goBack()
    }

    val finishOnboarding: () -> Unit = {
        haptics.milestone()
        onComplete(
            nameInput.trim().ifBlank { initialDisplayName.ifBlank { "Warrior" } },
            selectedGender,
            ageYears.coerceIn(13, 100),
            heightCm.coerceIn(100.0, 250.0),
            weightKg.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG),
            weightUnit,
            selectedGoal,
            selectedStepTarget,
            selectedWaterTarget,
            targetWeightKg.coerceIn(WorkoutConstraints.MIN_BODY_WEIGHT_KG, WorkoutConstraints.MAX_BODY_WEIGHT_KG)
        )
    }

    val estimatedCalories: Int = remember(selectedGender, ageYears, heightCm, weightKg, selectedGoal) {
        val genderOffset = when (selectedGender) {
            "Male" -> 5.0
            "Female" -> -161.0
            else -> -78.0
        }
        val bmr = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears + genderOffset
        val tdee = bmr * 1.45
        val adj = when (selectedGoal) {
            "Cut" -> -350.0
            "Fat Loss" -> -450.0
            "Bulk" -> 300.0
            else -> 0.0
        }
        (tdee + adj).roundToInt().coerceIn(1300, 4200)
    }

    val estimatedProteinG: Int = remember(weightKg, selectedGoal) {
        val factor = when (selectedGoal) {
            "Cut", "Fat Loss" -> 2.1
            "Bulk" -> 1.9
            else -> 1.8
        }
        (weightKg * factor).roundToInt().coerceIn(75, 260)
    }

    val estimatedBmi: Double = remember(heightCm, weightKg) {
        val hm = (heightCm / 100.0).coerceAtLeast(1.0)
        weightKg / (hm * hm)
    }

    val bgColor = if (vc.isDark) PureOledBlack else vc.background
    val cardColor = vc.surfaceElevated
    val borderColor = vc.border
    val accent = vc.accent

    val auraTransition = rememberInfiniteTransition(label = "welcome_aura_pulse")
    val auraAlpha by auraTransition.animateFloat(
        initialValue = if (vc.isDark) 0.16f else 0.08f,
        targetValue = if (vc.isDark) 0.28f else 0.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "welcome_aura_alpha"
    )

    // Smooth vertical drag offset for Hero swipe-up feel
    val heroDragOffset = remember { Animatable(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .drawBehind {
                val centerY = if (currentStep == WelcomeStep.HERO) size.height * 0.36f else size.height * 0.12f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = auraAlpha), Color.Transparent),
                        center = Offset(size.width * 0.5f, centerY),
                        radius = size.width * 0.95f
                    ),
                    radius = size.width * 0.95f,
                    center = Offset(size.width * 0.5f, centerY)
                )
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("first_login_welcome_screen")
    ) {
        AnimatedContent(
            targetState = currentStep,
            transitionSpec = {
                val movingFromHero = initialState == WelcomeStep.HERO
                val movingToHero = targetState == WelcomeStep.HERO
                when {
                    movingFromHero -> {
                        (slideInVertically(tween(420, easing = FastOutSlowInEasing)) { it / 2 } + fadeIn(tween(320))) togetherWith
                            (slideOutVertically(tween(360, easing = FastOutSlowInEasing)) { -it / 2 } + fadeOut(tween(240)))
                    }
                    movingToHero -> {
                        (slideInVertically(tween(380, easing = FastOutSlowInEasing)) { -it / 2 } + fadeIn(tween(280))) togetherWith
                            (slideOutVertically(tween(340, easing = FastOutSlowInEasing)) { it / 2 } + fadeOut(tween(220)))
                    }
                    targetState.ordinal > initialState.ordinal -> {
                        (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { -it / 4 } + fadeOut(tween(180)))
                    }
                    else -> {
                        (slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { -it / 3 } + fadeIn(tween(220))) togetherWith
                            (slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { it / 4 } + fadeOut(tween(180)))
                    }
                }
            },
            label = "welcome_step_transition"
        ) { stage ->
            if (stage == WelcomeStep.HERO) {
                WelcomeBigLogoHero(
                    accent = accent,
                    dragOffsetY = heroDragOffset.value,
                    onDragDelta = { delta ->
                        scope.launch {
                            val next = (heroDragOffset.value + delta).coerceIn(-360f, 36f)
                            heroDragOffset.snapTo(next)
                        }
                    },
                    onDragRelease = {
                        scope.launch {
                            if (heroDragOffset.value < heroSwipeThresholdPx) {
                                heroDragOffset.snapTo(0f)
                                goNext()
                            } else {
                                heroDragOffset.animateTo(
                                    0f,
                                    spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium)
                                )
                            }
                        }
                    },
                    onStartClick = {
                        scope.launch { heroDragOffset.snapTo(0f) }
                        goNext()
                    },
                    onSkip = finishOnboarding
                )
            } else {
                // Questionnaire chrome: slim top bar + focused stage + bottom Next/Launch CTA
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp)
                        .align(Alignment.TopCenter)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            onClick = goBack,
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

                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val totalQ = stepList.size - 1
                            repeat(totalQ) { idx ->
                                val active = idx < stepIndex
                                val segColor by animateColorAsState(
                                    targetValue = if (active) accent else borderColor,
                                    animationSpec = tween(220),
                                    label = "welcome_prog_$idx"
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

                        Text(
                            text = "$stepIndex/${stepList.size - 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = vc.muted,
                            fontWeight = FontWeight.SemiBold
                        )

                        Surface(
                            onClick = finishOnboarding,
                            shape = RoundedCornerShape(999.dp),
                            color = Color.Transparent,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("welcome_skip_button")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Skip",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = vc.muted,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    // Active question stage
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        when (stage) {
                            WelcomeStep.IDENTITY -> IdentityQuestionStage(
                                nameInput = nameInput,
                                onNameChange = { nameInput = it },
                                selectedGender = selectedGender,
                                onGenderSelect = {
                                    haptics.select()
                                    selectedGender = it
                                },
                                profilePhotoPath = profilePhotoPath,
                                onPickPhoto = launchPhotoPicker,
                                onClearPhoto = {
                                    haptics.tap()
                                    onClearProfilePhoto()
                                }
                            )

                            WelcomeStep.AGE -> MeasureTapeQuestionStage(
                                eyebrow = "STEP 02",
                                question = "How old\nare you?",
                                bigValue = "$ageYears",
                                bigUnit = "yrs",
                                microLabel = "Calibrates recovery & metabolic rate",
                                tapeValue = ageYears.toFloat(),
                                minValue = 13f,
                                maxValue = 90f,
                                step = 1f,
                                majorStepInterval = 5,
                                onTapeChange = { ageYears = it.roundToInt().coerceIn(13, 90) },
                                onMinus = {
                                    haptics.sliderStep(0.3f)
                                    ageYears = (ageYears - 1).coerceAtLeast(13)
                                },
                                onPlus = {
                                    haptics.sliderStep(0.7f)
                                    ageYears = (ageYears + 1).coerceAtMost(90)
                                },
                                accessibilityLabel = "Age measuring tape"
                            )

                            WelcomeStep.HEIGHT -> {
                                val isInches = heightUnit == "ft"
                                val displayInches = (heightCm / 2.54).roundToInt().coerceIn(48, 88)
                                val feet = displayInches / 12
                                val remIn = displayInches % 12
                                MeasureTapeQuestionStage(
                                    eyebrow = "STEP 03",
                                    question = "How tall\nare you?",
                                    bigValue = if (isInches) "$feet′$remIn″" else "${heightCm.roundToInt()}",
                                    bigUnit = if (isInches) "" else "cm",
                                    microLabel = if (isInches) {
                                        "${heightCm.roundToInt()} cm"
                                    } else {
                                        val totalIn = (heightCm / 2.54).roundToInt()
                                        "${totalIn / 12}′ ${totalIn % 12}″"
                                    },
                                    unitLeft = "cm",
                                    unitRight = "ft",
                                    unitSelected = heightUnit,
                                    onUnitSelect = {
                                        haptics.select()
                                        heightUnit = it
                                    },
                                    tapeValue = if (isInches) displayInches.toFloat() else heightCm.toFloat(),
                                    minValue = if (isInches) 48f else 120f,
                                    maxValue = if (isInches) 88f else 225f,
                                    step = 1f,
                                    majorStepInterval = if (isInches) 6 else 10,
                                    labelFormatter = { v ->
                                        if (isInches) {
                                            val ti = v.roundToInt()
                                            "${ti / 12}′${ti % 12}″"
                                        } else {
                                            v.roundToInt().toString()
                                        }
                                    },
                                    onTapeChange = { v ->
                                        heightCm = if (isInches) (v * 2.54).roundToInt().toDouble() else v.roundToInt().toDouble()
                                    },
                                    onMinus = {
                                        haptics.sliderStep(0.3f)
                                        heightCm = if (isInches) {
                                            (((heightCm / 2.54).roundToInt() - 1).coerceAtLeast(48) * 2.54).roundToInt().toDouble()
                                        } else {
                                            (heightCm - 1.0).coerceAtLeast(120.0)
                                        }
                                    },
                                    onPlus = {
                                        haptics.sliderStep(0.7f)
                                        heightCm = if (isInches) {
                                            (((heightCm / 2.54).roundToInt() + 1).coerceAtMost(88) * 2.54).roundToInt().toDouble()
                                        } else {
                                            (heightCm + 1.0).coerceAtMost(225.0)
                                        }
                                    },
                                    accessibilityLabel = "Height measuring tape"
                                )
                            }

                            WelcomeStep.WEIGHT -> {
                                val isLbs = weightUnit == "lbs"
                                val shownVal = if (isLbs) (weightKg * 2.20462).roundToInt().toFloat() else weightKg.toFloat()
                                val bmiTag = when {
                                    estimatedBmi < 18.5 -> "Lean"
                                    estimatedBmi < 25.0 -> "Balanced"
                                    estimatedBmi < 30.0 -> "Athletic / Above"
                                    else -> "Recomp Focus"
                                }
                                MeasureTapeQuestionStage(
                                    eyebrow = "STEP 04",
                                    question = "Current\nweight?",
                                    bigValue = if (isLbs) "${shownVal.roundToInt()}" else formatWeightCompact(weightKg),
                                    bigUnit = weightUnit,
                                    microLabel = String.format(Locale.US, "BMI %.1f · %s", estimatedBmi, bmiTag),
                                    unitLeft = "kg",
                                    unitRight = "lbs",
                                    unitSelected = weightUnit,
                                    onUnitSelect = {
                                        haptics.select()
                                        weightUnit = it
                                    },
                                    tapeValue = shownVal,
                                    minValue = if (isLbs) 77f else 35f,
                                    maxValue = if (isLbs) 397f else 180f,
                                    step = if (isLbs) 1f else 0.5f,
                                    majorStepInterval = if (isLbs) 10 else 10,
                                    labelFormatter = { v -> v.roundToInt().toString() },
                                    onTapeChange = { v ->
                                        val nextKg = if (isLbs) v / 2.20462 else v.toDouble()
                                        weightKg = ((nextKg * 2.0).roundToInt() / 2.0).coerceIn(35.0, 180.0)
                                    },
                                    onMinus = {
                                        haptics.sliderStep(0.3f)
                                        val delta = if (isLbs) 1.0 / 2.20462 else 0.5
                                        weightKg = (((weightKg - delta) * 2.0).roundToInt() / 2.0).coerceAtLeast(35.0)
                                    },
                                    onPlus = {
                                        haptics.sliderStep(0.7f)
                                        val delta = if (isLbs) 1.0 / 2.20462 else 0.5
                                        weightKg = (((weightKg + delta) * 2.0).roundToInt() / 2.0).coerceAtMost(180.0)
                                    },
                                    accessibilityLabel = "Current weight measuring tape"
                                )
                            }

                            WelcomeStep.TARGET_WEIGHT -> {
                                val isLbs = weightUnit == "lbs"
                                val shownVal = if (isLbs) (targetWeightKg * 2.20462).roundToInt().toFloat() else targetWeightKg.toFloat()
                                val diffKg = targetWeightKg - weightKg
                                val currentDisplay = if (isLbs) "${(weightKg * 2.20462).roundToInt()} lbs" else "${formatWeightCompact(weightKg)} kg"
                                val deltaText = when {
                                    abs(diffKg) < 0.3 -> "Maintain · Current $currentDisplay"
                                    diffKg < 0 -> {
                                        val d = if (isLbs) "${(-diffKg * 2.20462).roundToInt()} lbs" else "${formatWeightCompact(-diffKg)} kg"
                                        "-$d to goal · Current $currentDisplay"
                                    }
                                    else -> {
                                        val d = if (isLbs) "${(diffKg * 2.20462).roundToInt()} lbs" else "${formatWeightCompact(diffKg)} kg"
                                        "+$d target · Current $currentDisplay"
                                    }
                                }
                                MeasureTapeQuestionStage(
                                    eyebrow = "STEP 05",
                                    question = "Target\nweight?",
                                    bigValue = if (isLbs) "${shownVal.roundToInt()}" else formatWeightCompact(targetWeightKg),
                                    bigUnit = weightUnit,
                                    microLabel = deltaText,
                                    unitLeft = "kg",
                                    unitRight = "lbs",
                                    unitSelected = weightUnit,
                                    onUnitSelect = {
                                        haptics.select()
                                        weightUnit = it
                                    },
                                    tapeValue = shownVal,
                                    minValue = if (isLbs) 77f else 35f,
                                    maxValue = if (isLbs) 397f else 180f,
                                    step = if (isLbs) 1f else 0.5f,
                                    majorStepInterval = 10,
                                    labelFormatter = { v -> v.roundToInt().toString() },
                                    onTapeChange = { v ->
                                        val nextKg = if (isLbs) v / 2.20462 else v.toDouble()
                                        targetWeightKg = ((nextKg * 2.0).roundToInt() / 2.0).coerceIn(35.0, 180.0)
                                    },
                                    onMinus = {
                                        haptics.sliderStep(0.3f)
                                        val delta = if (isLbs) 1.0 / 2.20462 else 0.5
                                        targetWeightKg = (((targetWeightKg - delta) * 2.0).roundToInt() / 2.0).coerceAtLeast(35.0)
                                    },
                                    onPlus = {
                                        haptics.sliderStep(0.7f)
                                        val delta = if (isLbs) 1.0 / 2.20462 else 0.5
                                        targetWeightKg = (((targetWeightKg + delta) * 2.0).roundToInt() / 2.0).coerceAtMost(180.0)
                                    },
                                    accessibilityLabel = "Target weight measuring tape"
                                )
                            }

                            WelcomeStep.GOAL -> GoalLaunchStage(
                                selectedGoal = selectedGoal,
                                suggestedGoalKey = suggestedGoalKey,
                                onSelectGoal = { option ->
                                    haptics.select()
                                    hasManuallyPickedGoal = true
                                    selectedGoal = option.key
                                    selectedStepTarget = option.defaultSteps
                                    selectedWaterTarget = option.defaultWaterL
                                },
                                estimatedCalories = estimatedCalories,
                                estimatedProteinG = estimatedProteinG,
                                stepTarget = selectedStepTarget,
                                waterTargetL = selectedWaterTarget
                            )

                            WelcomeStep.HERO -> Unit
                        }
                    }

                    // Bottom primary action bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        val isFinal = stage == WelcomeStep.GOAL
                        PrimaryAccentButton(
                            text = if (isFinal) "Start My Journey" else "Continue",
                            icon = if (isFinal) Icons.Filled.Check else Icons.AutoMirrored.Filled.ArrowForward,
                            onClick = if (isFinal) finishOnboarding else goNext,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(if (isFinal) "welcome_finish_button" else "welcome_next_button")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeBigLogoHero(
    accent: Color,
    dragOffsetY: Float,
    onDragDelta: (Float) -> Unit,
    onDragRelease: () -> Unit,
    onStartClick: () -> Unit,
    onSkip: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val infinite = rememberInfiniteTransition(label = "hero_cue")
    val cueOffset by infinite.animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_arrow_bob"
    )
    val logoBreath by infinite.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hero_logo_breath"
    )

    val fadeAlpha = (1f + dragOffsetY / 420f).coerceIn(0.25f, 1f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount)
                    },
                    onDragEnd = { onDragRelease() },
                    onDragCancel = { onDragRelease() }
                )
            }
    ) {
        // Subtle Skip at top right
        Surface(
            onClick = onSkip,
            shape = RoundedCornerShape(999.dp),
            color = Color.Transparent,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .height(48.dp)
                .testTag("welcome_hero_skip_button")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Skip",
                    style = MaterialTheme.typography.labelLarge,
                    color = vc.muted,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                .alpha(fadeAlpha)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Big Original Veerya V Emblem
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = logoBreath
                        scaleY = logoBreath
                    }
            ) {
                Image(
                    painter = painterResource(id = R.drawable.veerya_brand_app_icon_transparent),
                    contentDescription = "Veerya Charya Emblem",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithCache {
                            val gradient = Brush.linearGradient(
                                colors = listOf(vc.foreground, accent, accent.copy(alpha = 0.85f))
                            )
                            onDrawWithContent {
                                drawContent()
                                drawRect(brush = gradient, blendMode = BlendMode.SrcIn)
                            }
                        }
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = "Veerya Charya",
                fontFamily = ClaudeSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                lineHeight = 46.sp,
                letterSpacing = (-1.0).sp,
                color = vc.foreground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Discipline made visible.",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = vc.muted,
                textAlign = TextAlign.Center
            )
        }

        // Bottom pulsing Swipe Up cue (also tappable)
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 28.dp)
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onStartClick)
                .padding(horizontal = 24.dp, vertical = 12.dp)
                .testTag("welcome_swipe_up_cta"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.KeyboardArrowUp,
                contentDescription = "Swipe up to begin",
                tint = accent,
                modifier = Modifier
                    .size(28.dp)
                    .offset(y = cueOffset.dp)
            )
            Text(
                text = "Swipe up to begin",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                letterSpacing = 0.4.sp,
                color = vc.foreground
            )
        }
    }
}

@Composable
private fun IdentityQuestionStage(
    nameInput: String,
    onNameChange: (String) -> Unit,
    selectedGender: String,
    onGenderSelect: (String) -> Unit,
    profilePhotoPath: String,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "STEP 01",
                style = MaterialTheme.typography.labelSmall,
                color = vc.accent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            Text(
                text = "Who are\nwe training?",
                fontFamily = ClaudeSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 36.sp,
                lineHeight = 40.sp,
                color = vc.foreground
            )
            Text(
                text = "Personalizes your greeting, calibration, and share cards.",
                style = MaterialTheme.typography.bodyMedium,
                color = vc.muted
            )
        }

        // Optional Photo Picker Avatar
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .border(2.dp, vc.accent.copy(alpha = 0.8f), CircleShape)
                    .clickable(onClick = onPickPhoto)
                    .testTag("welcome_photo_picker"),
                contentAlignment = Alignment.Center
            ) {
                ProfileAvatar(
                    displayName = nameInput.ifBlank { "V" },
                    photoPath = profilePhotoPath,
                    size = 90.dp
                )
            }
            Surface(
                onClick = if (profilePhotoPath.isNotBlank()) onClearPhoto else onPickPhoto,
                shape = CircleShape,
                color = vc.surfaceElevated,
                border = BorderStroke(1.dp, vc.border),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (profilePhotoPath.isNotBlank()) Icons.Filled.Close else Icons.Filled.AddAPhoto,
                        contentDescription = if (profilePhotoPath.isNotBlank()) "Remove photo" else "Add photo",
                        tint = vc.foreground,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        StyledTextField(
            value = nameInput,
            onValueChange = { if (it.length <= 28) onNameChange(it) },
            label = "Name",
            placeholder = "Your first name",
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("welcome_name_input")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf("Male", "Female", "Other").forEach { gender ->
                val selected = selectedGender == gender
                Surface(
                    onClick = { onGenderSelect(gender) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) vc.accentSoft else vc.surfaceElevated,
                    border = BorderStroke(1.dp, if (selected) vc.accent else vc.border),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("welcome_gender_${gender.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = gender,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) vc.foreground else vc.muted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MeasureTapeQuestionStage(
    eyebrow: String,
    question: String,
    bigValue: String,
    bigUnit: String,
    microLabel: String,
    tapeValue: Float,
    minValue: Float,
    maxValue: Float,
    step: Float,
    majorStepInterval: Int,
    onTapeChange: (Float) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    accessibilityLabel: String,
    unitLeft: String? = null,
    unitRight: String? = null,
    unitSelected: String? = null,
    onUnitSelect: ((String) -> Unit)? = null,
    labelFormatter: (Float) -> String = { v ->
        if (abs(v - v.roundToInt()) < 0.01f) v.roundToInt().toString() else String.format(Locale.US, "%.1f", v)
    }
) {
    val vc = VeeryaTheme.colors

    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(end = 24.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left-side Vertical Measuring Tape (isolated per step so Weight/Target start fresh)
        key(eyebrow) {
            VerticalMeasureTape(
                value = tapeValue,
                minValue = minValue,
                maxValue = maxValue,
                step = step,
                majorStepInterval = majorStepInterval,
                onValueChange = onTapeChange,
                labelFormatter = labelFormatter,
                accessibilityLabel = accessibilityLabel,
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(vertical = 12.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        // Right-side spacious big display number stage
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .padding(vertical = 20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = eyebrow,
                    style = MaterialTheme.typography.labelSmall,
                    color = vc.accent,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp
                )
                Text(
                    text = question,
                    fontFamily = ClaudeSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    color = vc.foreground
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (unitLeft != null && unitRight != null && unitSelected != null && onUnitSelect != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(vc.surfaceElevated)
                            .border(1.dp, vc.border, RoundedCornerShape(999.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(unitLeft, unitRight).forEach { unit ->
                            val active = unitSelected == unit
                            Surface(
                                onClick = { onUnitSelect(unit) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (active) vc.accent else Color.Transparent,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = unit,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) vc.onAccent else vc.muted
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = bigValue,
                        fontFamily = PlusJakartaSansFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 68.sp,
                        lineHeight = 72.sp,
                        letterSpacing = (-2.0).sp,
                        color = vc.foreground,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                    )
                    if (bigUnit.isNotEmpty()) {
                        Text(
                            text = bigUnit,
                            fontFamily = PlusJakartaSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = vc.accent,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }
                }

                Text(
                    text = microLabel,
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp,
                    color = vc.muted
                )
            }

            // Accessible fine-adjust stepper pair
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    onClick = onMinus,
                    shape = CircleShape,
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Decrease value",
                            tint = vc.foreground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Surface(
                    onClick = onPlus,
                    shape = CircleShape,
                    color = vc.surfaceElevated,
                    border = BorderStroke(1.dp, vc.border),
                    modifier = Modifier.size(52.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Increase value",
                            tint = vc.foreground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalLaunchStage(
    selectedGoal: String,
    suggestedGoalKey: String,
    onSelectGoal: (WelcomeGoalOption) -> Unit,
    estimatedCalories: Int,
    estimatedProteinG: Int,
    stepTarget: Int,
    waterTargetL: Double
) {
    val vc = VeeryaTheme.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "FINAL STEP",
                style = MaterialTheme.typography.labelSmall,
                color = vc.accent,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.6.sp
            )
            Text(
                text = "Pick your focus.",
                fontFamily = ClaudeSerifFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 34.sp,
                lineHeight = 38.sp,
                color = vc.foreground
            )
        }

        // Compact live daily target preview strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(vc.surfaceElevated)
                .border(1.dp, vc.border, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TargetMiniPill("KCAL", "$estimatedCalories")
            TargetMiniPill("PROTEIN", "${estimatedProteinG}g")
            TargetMiniPill("STEPS", "${stepTarget / 1000}k")
            TargetMiniPill("WATER", String.format(Locale.US, "%.1fL", waterTargetL))
        }

        welcomeGoalOptions.forEach { option ->
            val selected = selectedGoal == option.key
            val isSuggested = option.key == suggestedGoalKey
            Surface(
                onClick = { onSelectGoal(option) },
                shape = RoundedCornerShape(18.dp),
                color = if (selected) vc.accentSoft else vc.surfaceElevated,
                border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) vc.accent else vc.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("welcome_goal_${option.key.lowercase().replace(' ', '_')}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (selected) vc.accent else vc.surfaceField),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = option.icon,
                            contentDescription = option.key,
                            tint = if (selected) vc.onAccent else vc.foreground,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = option.key,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = vc.foreground
                            )
                            if (isSuggested) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = vc.accentSoft,
                                    border = BorderStroke(0.5.dp, vc.accent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = "Suggested",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = vc.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = option.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = vc.muted
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Selected",
                            tint = vc.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TargetMiniPill(label: String, value: String) {
    val vc = VeeryaTheme.colors
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = vc.muted,
            fontSize = 10.sp,
            letterSpacing = 0.8.sp
        )
        Text(
            text = value,
            fontFamily = PlusJakartaSansFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = vc.foreground
        )
    }
}

private fun formatWeightCompact(kg: Double): String {
    return if (abs(kg - kg.roundToInt()) < 0.05) {
        kg.roundToInt().toString()
    } else {
        String.format(Locale.US, "%.1f", kg)
    }
}

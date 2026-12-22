package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AmbientBackground
import com.example.ui.components.LinearAccentProgress
import com.example.ui.components.LumaArcGauge
import com.example.ui.components.LumaSegmentedProgressBar
import com.example.ui.components.TactileTickBadge
import com.example.ui.components.VeeryaFullScreen3DStage
import com.example.ui.components.rememberTactileTickMotion
import com.example.ui.components.triggerTactileTickHaptic
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonAccentBright
import com.example.ui.theme.ObsidianForeground
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.PureOledBlack
import com.example.ui.theme.StudioPalette
import com.example.ui.theme.SwatchAmber
import com.example.ui.theme.VeeryaTheme
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private enum class WelcomeStagePage {
    Monolith,
    InteractiveSystem
}

private enum class PreviewSystemModule(val code: String, val label: String) {
    CHARYA("01", "CHARYA"),
    TRAIN("02", "TRAIN"),
    FUEL("03", "FUEL"),
    STEPS("04", "STEPS")
}

private data class PreviewExercise(
    val name: String,
    val volume: String,
    val cue: String
)

private data class PreviewMeal(
    val title: String,
    val kcal: Int,
    val proteinG: Int,
    val carbsG: Int,
    val fatsG: Int
)

private val BrutalPageEasing = CubicBezierEasing(0.16f, 0.94f, 0.25f, 1.0f)

/**
 * Two-page interactive brutalist Welcome experience for Veerya Charya:
 * - Page 01 (Monolith): Razor-sharp CNC-machined 3D V+Leaf emblem stage with live 360° drag,
 *   finish selector (FORGED / CRIMSON / STEALTH), slam replay, and direct account actions.
 * - Page 02 (Interactive System): Hands-on interactive playground letting users test
 *   discipline rituals, AI training splits, meal macro calculations, and live step telemetry.
 */
@Composable
fun WelcomeExperienceScreen(
    isCheckingSession: Boolean,
    onGoToCreateAccount: () -> Unit,
    onGoToLogin: () -> Unit
) {
    val haptics = LocalVeeryaHaptics.current
    var currentPage by remember { mutableStateOf(WelcomeStagePage.Monolith) }
    var replayKey by remember { mutableIntStateOf(0) }
    var introSettled by remember { mutableStateOf(false) }

    BackHandler(enabled = currentPage == WelcomeStagePage.InteractiveSystem) {
        haptics.tap()
        currentPage = WelcomeStagePage.Monolith
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentPage,
            transitionSpec = {
                if (targetState == WelcomeStagePage.InteractiveSystem) {
                    (slideInHorizontally(
                        animationSpec = tween(320, easing = BrutalPageEasing),
                        initialOffsetX = { it / 3 }
                    ) + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(260, easing = BrutalPageEasing),
                            targetOffsetX = { -it / 4 }
                        ) + fadeOut(tween(180)))
                } else {
                    (slideInHorizontally(
                        animationSpec = tween(320, easing = BrutalPageEasing),
                        initialOffsetX = { -it / 3 }
                    ) + fadeIn(tween(240))) togetherWith
                        (slideOutHorizontally(
                            animationSpec = tween(260, easing = BrutalPageEasing),
                            targetOffsetX = { it / 4 }
                        ) + fadeOut(tween(180)))
                }
            },
            label = "welcome_stage_page_transition"
        ) { stage ->
            when (stage) {
                WelcomeStagePage.Monolith -> WelcomeMonolithPage(
                    isCheckingSession = isCheckingSession,
                    replayKey = replayKey,
                    introSettled = introSettled,
                    onRevealComplete = { introSettled = true },
                    onReplay = {
                        haptics.select()
                        introSettled = false
                        replayKey += 1
                    },
                    onOpenSystemPage = {
                        haptics.select()
                        currentPage = WelcomeStagePage.InteractiveSystem
                    },
                    onGoToCreateAccount = {
                        haptics.tap()
                        onGoToCreateAccount()
                    },
                    onGoToLogin = {
                        haptics.tap()
                        onGoToLogin()
                    }
                )

                WelcomeStagePage.InteractiveSystem -> Box(modifier = Modifier.fillMaxSize()) {
                    AmbientBackground()
                    WelcomeInteractiveSystemPage(
                        onBackToMonolith = {
                            haptics.tap()
                            currentPage = WelcomeStagePage.Monolith
                        },
                        onGoToCreateAccount = {
                            haptics.tap()
                            onGoToCreateAccount()
                        },
                        onGoToLogin = {
                            haptics.tap()
                            onGoToLogin()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomeMonolithPage(
    isCheckingSession: Boolean,
    replayKey: Int,
    introSettled: Boolean,
    onRevealComplete: () -> Unit,
    onReplay: () -> Unit,
    onOpenSystemPage: () -> Unit,
    onGoToCreateAccount: () -> Unit,
    onGoToLogin: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val contentAlpha by animateFloatAsState(
        targetValue = if (introSettled) 1f else 0.25f,
        animationSpec = tween(durationMillis = 420, easing = BrutalPageEasing),
        label = "monolith_content_alpha"
    )
    val contentShift by animateFloatAsState(
        targetValue = if (introSettled) 0f else 18f,
        animationSpec = tween(durationMillis = 420, easing = BrutalPageEasing),
        label = "monolith_content_shift"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // FULL-SCREEN EDGE-TO-EDGE BORDERLESS INTERACTIVE 3D STAGE
        VeeryaFullScreen3DStage(
            replayKey = replayKey,
            onRevealComplete = onRevealComplete,
            modifier = Modifier
                .fillMaxSize()
                .testTag("welcome_3d_logo_stage")
        )

        // SOFT BOTTOM ATMOSPHERIC FADE FOR EDITORIAL LEGIBILITY (NO BOX)
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(340.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            StudioPalette.BlackScrim72,
                            StudioPalette.BlackScrim96
                        )
                    )
                )
        )

        // FLOATING TOP HUD BAR
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioPalette.StageOverlay)
                    .border(BorderStroke(1.dp, StudioPalette.WhiteAlpha12), RoundedCornerShape(10.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(CrimsonAccent)
                        .testTag("welcome_page_01_tab")
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "01",
                        style = MaterialTheme.typography.labelMedium,
                        color = ObsidianForeground,
                        fontWeight = FontWeight.Bold
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(onClick = onOpenSystemPage)
                        .testTag("welcome_page_02_tab")
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "02",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.muted,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isCheckingSession) SwatchAmber else CrimsonAccentBright)
                    )
                    Text(
                        text = if (isCheckingSession) "SYNCING" else "LIVE",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted,
                        letterSpacing = 1.sp
                    )
                }
            }

            val glassRim = Brush.linearGradient(colors = listOf(vc.glassRimStart, vc.border, vc.glassRimEnd))
            Surface(
                onClick = onReplay,
                shape = RoundedCornerShape(10.dp),
                color = StudioPalette.StageOverlay,
                border = BorderStroke(1.dp, glassRim),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("welcome_replay_3d_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Replay brand reveal",
                        tint = CrimsonAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "REPLAY",
                        style = MaterialTheme.typography.labelMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // FLOATING BOTTOM EDITORIAL TITLE & COMMAND DOCK
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp)
                .graphicsLayer {
                    alpha = contentAlpha
                    translationY = contentShift
                },
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height(2.dp)
                            .background(CrimsonAccent)
                    )
                    Text(
                        text = "DISCIPLINE · STRENGTH · METRICS",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonAccentBright,
                        letterSpacing = 1.6.sp
                    )
                }

                Text(
                    text = "Forge Your\nDaily Charya.",
                    fontFamily = ClaudeSerifFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    lineHeight = 40.sp,
                    letterSpacing = (-0.6).sp,
                    color = vc.foreground
                )
            }
                // Inverted Pure White Brutalist Primary Action -> Advances to Interactive System Page 02
                Button(
                    onClick = onOpenSystemPage,
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianForeground,
                        contentColor = PureOledBlack
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("welcome_explore_system_button")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "INTERACT WITH THE SYSTEM",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = PureOledBlack
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "02",
                                style = MaterialTheme.typography.labelMedium,
                                color = CrimsonAccent,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = PureOledBlack,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Direct Auth Row (Create Account + Sign In always 1 tap away)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onGoToCreateAccount,
                        shape = RoundedCornerShape(12.dp),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = ObsidianForeground
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .heightIn(min = 52.dp)
                            .testTag("welcome_create_account_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "CREATE ACCOUNT",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Button(
                        onClick = onGoToLogin,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StudioPalette.WhiteAlpha15),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StudioPalette.StageCardDark,
                            contentColor = ObsidianForeground
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = 52.dp)
                            .testTag("welcome_sign_in_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Login,
                            contentDescription = null,
                            tint = CrimsonAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SIGN IN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ObsidianForeground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

@Composable
private fun WelcomeInteractiveSystemPage(
    onBackToMonolith: () -> Unit,
    onGoToCreateAccount: () -> Unit,
    onGoToLogin: () -> Unit
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalHapticFeedback.current
    var activeModule by remember { mutableStateOf(PreviewSystemModule.CHARYA) }
    val glassRim = Brush.linearGradient(colors = listOf(vc.glassRimStart, vc.border, vc.glassRimEnd))

    // Interactive state across all 4 live preview modules
    val habitStates = remember { mutableStateListOf(true, true, false) }
    var selectedSplit by remember { mutableStateOf("PUSH") }
    var selectedMealIdx by remember { mutableIntStateOf(0) }
    var stepTargetFloat by remember { mutableFloatStateOf(10000f) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .heightIn(min = viewportHeight)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP LIQUID GLASS NAV BAR
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onBackToMonolith,
                        shape = RoundedCornerShape(10.dp),
                        color = vc.glassTop,
                        border = BorderStroke(1.dp, glassRim),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("welcome_back_to_monolith_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 8.dp, end = 12.dp, top = 9.dp, bottom = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                contentDescription = "Back to 3D monolith",
                                tint = vc.foreground,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "01 MONOLITH",
                                style = MaterialTheme.typography.labelMedium,
                                color = vc.foreground,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(CrimsonAccent.copy(alpha = 0.16f))
                            .border(BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.4f)), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "02 / 02",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonAccentBright,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // BRUTALIST HEADER
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "02 // LIVE SYSTEM SANDBOX",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonAccentBright,
                        letterSpacing = 1.6.sp
                    )
                    Text(
                        text = "Live Preview",
                        fontFamily = ClaudeSerifFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        letterSpacing = (-0.5).sp,
                        color = vc.foreground
                    )
                }

                // 4-MODULE BRUTALIST MATRIX TABS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewSystemModule.entries.forEach { module ->
                        val selected = module == activeModule
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) CrimsonAccent else StudioPalette.StageCardDark)
                                .border(
                                    BorderStroke(1.dp, if (selected) CrimsonAccent else StudioPalette.WhiteAlpha12),
                                    RoundedCornerShape(10.dp)
                                )
                                .testTag("welcome_module_${module.name.lowercase()}")
                                .clickable {
                                    activeModule = module
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = module.code,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) ObsidianForeground.copy(alpha = 0.78f) else vc.muted,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = module.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) ObsidianForeground else vc.foreground,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // LIVE INTERACTIVE LIQUID GLASS SANDBOX FRAME
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(Brush.verticalGradient(listOf(vc.glassTop, vc.glassBottom)))
                        .border(BorderStroke(1.dp, glassRim), RoundedCornerShape(18.dp))
                        .padding(18.dp)
                ) {
                    AnimatedContent(
                        targetState = activeModule,
                        transitionSpec = {
                            fadeIn(tween(200)) togetherWith fadeOut(tween(150))
                        },
                        label = "welcome_sandbox_module"
                    ) { module ->
                        when (module) {
                            PreviewSystemModule.CHARYA -> CharyaInteractivePreview(
                                habitStates = habitStates,
                                onToggleHabit = { index ->
                                    habitStates[index] = !habitStates[index]
                                }
                            )

                            PreviewSystemModule.TRAIN -> TrainInteractivePreview(
                                selectedSplit = selectedSplit,
                                onSelectSplit = { split ->
                                    selectedSplit = split
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            )

                            PreviewSystemModule.FUEL -> FuelInteractivePreview(
                                selectedMealIdx = selectedMealIdx,
                                onSelectMeal = { idx ->
                                    selectedMealIdx = idx
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            )

                            PreviewSystemModule.STEPS -> StepsInteractivePreview(
                                stepTarget = stepTargetFloat,
                                onStepTargetChange = { stepTargetFloat = it }
                            )
                        }
                    }
                }
            }

            // BOTTOM BRUTALIST AUTH DOCK
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 20.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGoToCreateAccount,
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAccent,
                        contentColor = ObsidianForeground
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 15.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("welcome_page2_create_account_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "CREATE YOUR ACCOUNT",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = ObsidianForeground
                    )
                }

                Button(
                    onClick = onGoToLogin,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, StudioPalette.WhiteAlpha15),
                    elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioPalette.StageCardDark,
                        contentColor = ObsidianForeground
                    ),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("welcome_page2_sign_in_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Login,
                        contentDescription = null,
                        tint = CrimsonAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SIGN IN WITH EXISTING ACCOUNT",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = ObsidianForeground
                    )
                }
            }
        }
    }
}

@Composable
private fun CharyaInteractivePreview(
    habitStates: List<Boolean>,
    onToggleHabit: (Int) -> Unit
) {
    val vc = VeeryaTheme.colors
    val veeryaHaptics = LocalVeeryaHaptics.current
    val platformHaptics = LocalHapticFeedback.current
    val habits = remember {
        listOf(
            "05:30 Cold Exposure" to "NERVOUS SYSTEM RESET",
            "60m Heavy Strength" to "PROGRESSIVE OVERLOAD",
            "Zero Sugar Protocol" to "METABOLIC DISCIPLINE"
        )
    }
    val completedCount = habitStates.count { it }
    val scorePct by animateIntAsState(
        targetValue = ((completedCount.toFloat() / habits.size) * 100f).roundToInt(),
        animationSpec = tween(300),
        label = "preview_charya_pct"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = "DAILY DISCIPLINE INDEX",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                Text(
                    text = "TAP RITUALS TO LOG",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonAccentBright
                )
            }
            Text(
                text = "$scorePct%",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 32.sp,
                color = if (completedCount == habits.size) CrimsonAccentBright else vc.foreground
            )
        }

        LumaSegmentedProgressBar(
            completed = completedCount,
            total = habits.size,
            activeColor = CrimsonAccent
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            habits.forEachIndexed { idx, (title, tag) ->
                val done = habitStates.getOrElse(idx) { false }
                val tickMotion = rememberTactileTickMotion(
                    checked = done,
                    dimmedAlpha = 0.64f,
                    label = "welcome_habit_$idx"
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .graphicsLayer {
                            scaleX = tickMotion.rowScale
                            scaleY = tickMotion.rowScale
                        }
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (done) StudioPalette.StageCrimsonDeep else StudioPalette.StageSlateDeep)
                        .border(
                            BorderStroke(1.dp, if (done) CrimsonAccent.copy(alpha = 0.55f) else StudioPalette.WhiteAlpha09),
                            RoundedCornerShape(12.dp)
                        )
                        .testTag("welcome_preview_habit_$idx")
                        .clickable {
                            val nowChecked = !done
                            triggerTactileTickHaptic(
                                haptics = veeryaHaptics,
                                platformHaptics = platformHaptics,
                                nowChecked = nowChecked,
                                isMilestone = nowChecked && (completedCount + 1) >= habits.size
                            )
                            onToggleHabit(idx)
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer { alpha = tickMotion.contentAlpha }
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (done) vc.foreground else vc.foreground.copy(alpha = 0.88f),
                            fontWeight = FontWeight.Bold,
                            textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) CrimsonAccentBright else vc.muted
                        )
                    }

                    TactileTickBadge(
                        checked = done,
                        motion = tickMotion,
                        checkedContainerColor = CrimsonAccent,
                        uncheckedContainerColor = Color.Transparent,
                        checkedBorderColor = CrimsonAccent,
                        uncheckedBorderColor = StudioPalette.WhiteAlpha25,
                        checkedIconTint = ObsidianForeground,
                        badgeSize = 26.dp,
                        haloContainerSize = 36.dp,
                        iconSize = 16.dp,
                        borderWidth = 1.5.dp,
                        shape = RoundedCornerShape(7.dp),
                        contentDescription = if (done) "Completed" else "Complete $title"
                    )
                }
            }
        }
    }
}

@Composable
private fun TrainInteractivePreview(
    selectedSplit: String,
    onSelectSplit: (String) -> Unit
) {
    val vc = VeeryaTheme.colors
    val splits = remember {
        mapOf(
            "PUSH" to listOf(
                PreviewExercise("Incline Barbell Press", "4 × 6", "RPE 8.5"),
                PreviewExercise("Weighted Parallel Dips", "3 × 8", "90S REST"),
                PreviewExercise("Cable Lateral Raise", "3 × 15", "DROP SET")
            ),
            "PULL" to listOf(
                PreviewExercise("Weighted Pull-Ups", "4 × 6", "FULL ROM"),
                PreviewExercise("Chest-Supported Row", "4 × 10", "2S PAUSE"),
                PreviewExercise("Rear Delt Face Pull", "3 × 16", "CONTROL")
            ),
            "LEGS" to listOf(
                PreviewExercise("Back Squat", "4 × 5", "RPE 8.0"),
                PreviewExercise("Romanian Deadlift", "3 × 8", "3S ECC"),
                PreviewExercise("Bulgarian Split Squat", "3 × 10", "EACH LEG")
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = CrimsonAccentBright,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "STRENGTH BLUEPRINT",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
            }
            Text(
                text = "SMART FORGED",
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonAccentBright,
                fontWeight = FontWeight.Bold
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("PUSH", "PULL", "LEGS").forEach { split ->
                val active = split == selectedSplit
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) ObsidianForeground else StudioPalette.StageSlateDeep)
                        .border(
                            BorderStroke(1.dp, if (active) ObsidianForeground else StudioPalette.WhiteAlpha12),
                            RoundedCornerShape(10.dp)
                        )
                        .testTag("welcome_preview_split_${split.lowercase()}")
                        .clickable { onSelectSplit(split) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = split,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (active) PureOledBlack else vc.muted,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(StudioPalette.StageCardInk)
                .border(BorderStroke(1.dp, StudioPalette.WhiteAlpha09), RoundedCornerShape(12.dp))
        ) {
            val exercises = splits[selectedSplit].orEmpty()
            exercises.forEachIndexed { idx, ex ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ex.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = vc.foreground,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = ex.cue,
                            style = MaterialTheme.typography.labelSmall,
                            color = vc.muted
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(CrimsonAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = ex.volume,
                            style = MaterialTheme.typography.labelMedium,
                            color = CrimsonAccentBright,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                if (idx < exercises.lastIndex) {
                    HorizontalDivider(thickness = 0.75.dp, color = StudioPalette.WhiteAlpha08)
                }
            }
        }
    }
}

@Composable
private fun FuelInteractivePreview(
    selectedMealIdx: Int,
    onSelectMeal: (Int) -> Unit
) {
    val vc = VeeryaTheme.colors
    val meals = remember {
        listOf(
            PreviewMeal("Steak & Rice", kcal = 740, proteinG = 58, carbsG = 68, fatsG = 24),
            PreviewMeal("4 Eggs + Oats", kcal = 560, proteinG = 34, carbsG = 52, fatsG = 22),
            PreviewMeal("Whey + Berries", kcal = 340, proteinG = 42, carbsG = 32, fatsG = 4)
        )
    }
    val current = meals.getOrElse(selectedMealIdx) { meals.first() }
    val animKcal by animateIntAsState(
        targetValue = current.kcal,
        animationSpec = tween(320),
        label = "preview_kcal"
    )

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = "NATURAL MEAL PARSER",
                    style = MaterialTheme.typography.labelMedium,
                    color = vc.muted
                )
                Text(
                    text = "TAP A MEAL TO ANALYZE",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonAccentBright
                )
            }
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$animKcal",
                    fontFamily = PlusJakartaSansFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 30.sp,
                    color = vc.foreground
                )
                Text(
                    text = "KCAL",
                    style = MaterialTheme.typography.labelSmall,
                    color = CrimsonAccentBright,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 5.dp)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            meals.forEachIndexed { idx, meal ->
                val active = idx == selectedMealIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (active) ObsidianForeground else StudioPalette.StageSlateDeep)
                        .border(
                            BorderStroke(1.dp, if (active) ObsidianForeground else StudioPalette.WhiteAlpha12),
                            RoundedCornerShape(10.dp)
                        )
                        .testTag("welcome_preview_meal_$idx")
                        .clickable { onSelectMeal(idx) }
                        .padding(horizontal = 6.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = meal.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) PureOledBlack else vc.foreground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PreviewMacroRow(
                label = "PROTEIN",
                grams = current.proteinG,
                fraction = (current.proteinG / 70f).coerceIn(0f, 1f),
                barColor = CrimsonAccent
            )
            PreviewMacroRow(
                label = "CARBS",
                grams = current.carbsG,
                fraction = (current.carbsG / 80f).coerceIn(0f, 1f),
                barColor = ObsidianForeground
            )
            PreviewMacroRow(
                label = "FATS",
                grams = current.fatsG,
                fraction = (current.fatsG / 35f).coerceIn(0f, 1f),
                barColor = StudioPalette.TextMutedZinc
            )
        }
    }
}

@Composable
private fun PreviewMacroRow(
    label: String,
    grams: Int,
    fraction: Float,
    barColor: Color
) {
    val vc = VeeryaTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = vc.muted,
                letterSpacing = 1.sp
            )
            Text(
                text = "${grams}g",
                style = MaterialTheme.typography.labelMedium,
                color = vc.foreground,
                fontWeight = FontWeight.Bold
            )
        }
        LinearAccentProgress(
            progressFraction = fraction,
            color = barColor,
            height = 6.dp
        )
    }
}

@Composable
private fun StepsInteractivePreview(
    stepTarget: Float,
    onStepTargetChange: (Float) -> Unit
) {
    val vc = VeeryaTheme.colors
    val numberFmt = remember { NumberFormat.getIntegerInstance(Locale.US) }
    val stepsInt = (stepTarget / 500f).roundToInt() * 500
    val distanceKm = String.format(Locale.US, "%.1f KM", stepsInt * 0.00076)
    val activeKcal = (stepsInt * 0.041).roundToInt()

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "HARDWARE STEP TARGET",
                style = MaterialTheme.typography.labelMedium,
                color = vc.muted
            )
            Text(
                text = "SENSOR CALIBRATION",
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonAccentBright,
                fontWeight = FontWeight.Bold
            )
        }

        LumaArcGauge(
            progressFraction = ((stepsInt - 4000f) / 14000f).coerceIn(0.12f, 1f),
            scoreText = numberFmt.format(stepsInt),
            caption = "STEPS / DAY",
            accentColor = CrimsonAccent,
            size = 156.dp
        )

        Slider(
            value = stepTarget,
            onValueChange = onStepTargetChange,
            valueRange = 6000f..16000f,
            steps = 19,
            colors = SliderDefaults.colors(
                thumbColor = ObsidianForeground,
                activeTrackColor = CrimsonAccent,
                inactiveTrackColor = StudioPalette.StageTrackDark,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("welcome_preview_steps_slider")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioPalette.StageSlateDeep)
                    .border(BorderStroke(1.dp, StudioPalette.WhiteAlpha09), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = "EST. DISTANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                    Text(
                        text = distanceKm,
                        style = MaterialTheme.typography.titleMedium,
                        color = vc.foreground,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioPalette.StageSlateDeep)
                    .border(BorderStroke(1.dp, StudioPalette.WhiteAlpha09), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Column {
                    Text(
                        text = "ACTIVE BURN",
                        style = MaterialTheme.typography.labelSmall,
                        color = vc.muted
                    )
                    Text(
                        text = "~$activeKcal KCAL",
                        style = MaterialTheme.typography.titleMedium,
                        color = CrimsonAccentBright,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

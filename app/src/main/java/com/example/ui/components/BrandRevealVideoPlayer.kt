package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.data.MahabharataQuotes
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.haptics.rememberVeeryaHaptics
import com.example.ui.theme.ClaudeSerifFontFamily
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonAccentBright
import com.example.ui.theme.PlusJakartaSansFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sign
import kotlin.math.sin

private val RevealObsidian = com.example.ui.theme.StudioPalette.DeepVoid
private val StageEasing = CubicBezierEasing(0.16f, 0.94f, 0.25f, 1.0f)

/**
 * Flicker-free TextureView + MediaPlayer video surface for bundled R.raw.brand_reveal_short.
 * Computes an exact aspect-preserving matrix (center-crop or center-fit) and safely releases
 * MediaPlayer + Surface resources on disposal or error.
 */
@Composable
fun BrandRevealVideoSurface(
    replayKey: Int = 0,
    centerCrop: Boolean = true,
    onFirstFrame: () -> Unit = {},
    onFinished: () -> Unit = {},
    onError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentOnFirstFrame by rememberUpdatedState(onFirstFrame)
    val currentOnFinished by rememberUpdatedState(onFinished)
    val currentOnError by rememberUpdatedState(onError)

    val playerHolder = remember { arrayOfNulls<MediaPlayer>(1) }
    val surfaceHolder = remember { arrayOfNulls<Surface>(1) }

    LaunchedEffect(replayKey) {
        if (replayKey > 0) {
            val mp = playerHolder[0]
            if (mp != null) {
                try {
                    mp.seekTo(0)
                    mp.start()
                } catch (_: Exception) {
                    currentOnError()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            try {
                playerHolder[0]?.stop()
            } catch (_: Exception) {
            }
            try {
                playerHolder[0]?.release()
            } catch (_: Exception) {
            }
            playerHolder[0] = null
            try {
                surfaceHolder[0]?.release()
            } catch (_: Exception) {
            }
            surfaceHolder[0] = null
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            TextureView(ctx).apply {
                val textureView = this
                isOpaque = true

                fun applyScaleMatrix(viewW: Int, viewH: Int, videoW: Int, videoH: Int) {
                    if (viewW <= 0 || viewH <= 0 || videoW <= 0 || videoH <= 0) return
                    val viewRatio = viewW.toFloat() / viewH.toFloat()
                    val videoRatio = videoW.toFloat() / videoH.toFloat()
                    val scaleX: Float
                    val scaleY: Float
                    if (centerCrop) {
                        if (videoRatio > viewRatio) {
                            scaleX = videoRatio / viewRatio
                            scaleY = 1f
                        } else {
                            scaleX = 1f
                            scaleY = viewRatio / videoRatio
                        }
                    } else {
                        if (videoRatio > viewRatio) {
                            scaleX = 1f
                            scaleY = viewRatio / videoRatio
                        } else {
                            scaleX = videoRatio / viewRatio
                            scaleY = 1f
                        }
                    }
                    val matrix = Matrix().apply {
                        setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
                    }
                    textureView.setTransform(matrix)
                }

                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        st: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        try {
                            val surface = Surface(st)
                            surfaceHolder[0] = surface
                            val afd = ctx.resources.openRawResourceFd(R.raw.brand_reveal_short)
                            val mp = MediaPlayer().apply {
                                setSurface(surface)
                                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                                afd.close()
                                isLooping = false
                                setVolume(0f, 0f)
                                setOnVideoSizeChangedListener { _, vw, vh ->
                                    applyScaleMatrix(textureView.width, textureView.height, vw, vh)
                                }
                                setOnInfoListener { _, what, _ ->
                                    if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) {
                                        currentOnFirstFrame()
                                    }
                                    false
                                }
                                setOnPreparedListener { prepared ->
                                    applyScaleMatrix(
                                        textureView.width,
                                        textureView.height,
                                        prepared.videoWidth,
                                        prepared.videoHeight
                                    )
                                    prepared.start()
                                }
                                setOnCompletionListener {
                                    currentOnFinished()
                                }
                                setOnErrorListener { _, _, _ ->
                                    currentOnError()
                                    true
                                }
                                prepareAsync()
                            }
                            playerHolder[0] = mp
                        } catch (_: Exception) {
                            currentOnError()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(
                        st: SurfaceTexture,
                        width: Int,
                        height: Int
                    ) {
                        val mp = playerHolder[0] ?: return
                        try {
                            applyScaleMatrix(width, height, mp.videoWidth, mp.videoHeight)
                        } catch (_: Exception) {
                        }
                    }

                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        try {
                            playerHolder[0]?.stop()
                        } catch (_: Exception) {
                        }
                        try {
                            playerHolder[0]?.release()
                        } catch (_: Exception) {
                        }
                        playerHolder[0] = null
                        try {
                            surfaceHolder[0]?.release()
                        } catch (_: Exception) {
                        }
                        surfaceHolder[0] = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                }
            }
        }
    )
}

/**
 * Ultra-minimal obsidian launch reveal showcasing the Crimson V Veerya Charya brand mark.
 * Smoothly breathes in on pure #000000 canvas with a whisper-thin crimson progress line and tap-to-skip.
 */
@Composable
fun VeeryaLaunchRevealOverlay(
    visible: Boolean,
    onFinished: () -> Unit,
    customization: com.example.data.AppCustomization = com.example.data.AppCustomization(),
    tapasyaUnlocked: Boolean = false,
    modifier: Modifier = Modifier
) {
    val haptics = rememberVeeryaHaptics(enabled = true, soundsEnabled = false)
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.93f) }
    val lineProgress = remember { Animatable(0f) }
    val warriorQuote = remember(visible) { MahabharataQuotes.randomQuote() }
    val resolvedThemeAccent = remember(customization) {
        com.example.ui.theme.resolveVeeryaColors(darkTheme = true, customization = customization).accent
    }
    val logoPalette = remember(customization, resolvedThemeAccent, tapasyaUnlocked) {
        resolveBrandLogoPalette(
            customization = customization,
            themeAccent = resolvedThemeAccent,
            tapasyaUnlocked = tapasyaUnlocked,
            isDarkSurface = true
        )
    }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        logoAlpha.snapTo(0f)
        logoScale.snapTo(0.93f)
        lineProgress.snapTo(0f)

        launch {
            logoAlpha.animateTo(1f, tween(durationMillis = 540, easing = StageEasing))
        }
        launch {
            logoScale.animateTo(1f, tween(durationMillis = 720, easing = StageEasing))
        }
        launch {
            delay(180L)
            lineProgress.animateTo(1f, tween(durationMillis = 1280, easing = StageEasing))
        }

        delay(480L)
        if (visible) {
            haptics.tap()
        }
        delay(1320L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(420)),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(com.example.ui.theme.PureOledBlack)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptics.tap()
                        onFinished()
                    }
                )
                .testTag("launch_brand_reveal_overlay"),
            contentAlignment = Alignment.Center
        ) {
            // Whisper-soft Tapasya Gold / Custom HSV atmospheric aura behind the centered mark
            if (customization.brandLogoGlowEnabled) {
                Box(
                    modifier = Modifier
                        .size(320.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    logoPalette.primaryGlowColor.copy(alpha = 0.18f * logoAlpha.value),
                                    logoPalette.secondaryGlowColor.copy(alpha = 0.06f * logoAlpha.value),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                VeeryaCenteredBrandLogo(
                    customization = customization,
                    tapasyaUnlocked = tapasyaUnlocked,
                    size = 168.dp,
                    forceDarkSurface = true,
                    contentDescription = "Veerya Charya",
                    modifier = Modifier.graphicsLayer {
                        alpha = logoAlpha.value
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    }
                )

                Spacer(modifier = Modifier.height(22.dp))

                // Ultra-thin precision theme-matched loading hairline
                Box(
                    modifier = Modifier
                        .width(88.dp)
                        .height(1.5.dp)
                        .background(com.example.ui.theme.ObsidianForeground.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(lineProgress.value.coerceIn(0f, 1f))
                            .height(1.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        logoPalette.primaryGlowColor.copy(alpha = 0.38f),
                                        logoPalette.secondaryGlowColor
                                    )
                                )
                            )
                    )
                }

                // Minimal Mahabharata warrior quote — launch loading screen only
                Spacer(modifier = Modifier.height(18.dp))
                Text(
                    text = "“${warriorQuote.text}”",
                    fontFamily = ClaudeSerifFontFamily,
                    fontStyle = FontStyle.Italic,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.46f * logoAlpha.value),
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .padding(horizontal = 36.dp)
                        .testTag("launch_warrior_quote")
                )
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = warriorQuote.source.uppercase(Locale.US),
                    fontSize = 8.5.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.Medium,
                    color = logoPalette.secondaryGlowColor.copy(alpha = 0.62f * logoAlpha.value),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Full-screen, borderless, interactive 3D Veerya Charya Brand Stage.
 * - Zero box or card frame: floats edge-to-edge in deep obsidian 3D space.
 * - Real-time 16-layer 3D extruded sculpture matching the exact off-white V + crimson wing mark.
 * - Drag anywhere to orbit in 3D with parallax rings, dynamic specular sheen, and haptic center detent.
 * - Tap for an expanding crimson shockwave pulse; double-tap for a full 360° 3D spin.
 * - Replaying plays the full-screen brand reveal video seamlessly before crossfading back into 3D.
 */
@Composable
fun VeeryaFullScreen3DStage(
    replayKey: Int,
    onRevealComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = LocalVeeryaHaptics.current

    // When replayKey > 0, play the full-screen reveal short video once before settling back to 3D
    var playingReplayVideo by remember(replayKey) { mutableStateOf(replayKey > 0) }
    var videoFailed by remember(replayKey) { mutableStateOf(false) }

    val entryAnim = remember { Animatable(0f) }
    val pulseAnim = remember { Animatable(1f) }
    val spinAnim = remember { Animatable(0f) }

    // Interactive 3D drag state
    var dragRotY by remember { mutableFloatStateOf(0f) }
    var dragRotX by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var lastSignY by remember { mutableFloatStateOf(0f) }
    val springRotY = remember { Animatable(0f) }
    val springRotX = remember { Animatable(0f) }

    LaunchedEffect(replayKey) {
        if (replayKey == 0) {
            entryAnim.snapTo(0f)
            entryAnim.animateTo(1f, tween(durationMillis = 720, easing = StageEasing))
            onRevealComplete()
        } else {
            playingReplayVideo = true
            videoFailed = false
            delay(2850L)
            if (playingReplayVideo) {
                playingReplayVideo = false
                entryAnim.snapTo(0.85f)
                entryAnim.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow))
                onRevealComplete()
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "veerya_fullscreen_3d")
    val orbitPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orbit_phase"
    )
    val sheenSweep by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "metallic_sheen"
    )
    val auraPulse by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    val ambientRotY = sin(orbitPhase) * 9.5f
    val ambientRotX = cos(orbitPhase * 0.7f) * 5.0f
    val floatY = sin(orbitPhase * 1.2f) * 8f

    val liveRotY = (if (isDragging) 0f else ambientRotY) + dragRotY + springRotY.value + spinAnim.value
    val liveRotX = ((if (isDragging) 0f else ambientRotX) + dragRotX + springRotX.value + (1f - entryAnim.value) * 26f)
        .coerceIn(-30f, 30f)

    val videoAlpha by animateFloatAsState(
        targetValue = if (playingReplayVideo && !videoFailed) 1f else 0f,
        animationSpec = tween(durationMillis = 380),
        label = "replay_video_alpha"
    )
    val stage3DAlpha by animateFloatAsState(
        targetValue = if (!playingReplayVideo || videoFailed) 1f else 0f,
        animationSpec = tween(durationMillis = 420),
        label = "stage_3d_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(RevealObsidian)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = {
                        haptics.select()
                        scope.launch {
                            pulseAnim.snapTo(0f)
                            pulseAnim.animateTo(
                                1f,
                                tween(durationMillis = 680, easing = StageEasing)
                            )
                        }
                    },
                    onDoubleTap = {
                        haptics.success()
                        scope.launch {
                            pulseAnim.snapTo(0f)
                            launch {
                                pulseAnim.animateTo(1f, tween(760, easing = StageEasing))
                            }
                            spinAnim.snapTo(0f)
                            spinAnim.animateTo(
                                360f,
                                spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessLow)
                            )
                            spinAnim.snapTo(0f)
                        }
                    }
                )
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = {
                        isDragging = true
                        lastSignY = sign(dragRotY)
                        haptics.tap()
                    },
                    onDragEnd = {
                        isDragging = false
                        val startY = dragRotY
                        val startX = dragRotX
                        dragRotY = 0f
                        dragRotX = 0f
                        scope.launch {
                            springRotY.snapTo(startY)
                            springRotY.animateTo(
                                0f,
                                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                        scope.launch {
                            springRotX.snapTo(startX)
                            springRotX.animateTo(
                                0f,
                                spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
                            )
                        }
                    },
                    onDragCancel = {
                        isDragging = false
                        dragRotY = 0f
                        dragRotX = 0f
                    }
                ) { change, dragAmount ->
                    change.consume()
                    val nextY = (dragRotY + dragAmount.x * 0.28f).coerceIn(-42f, 42f)
                    val nextX = (dragRotX - dragAmount.y * 0.22f).coerceIn(-28f, 28f)
                    val newSign = sign(nextY)
                    if (lastSignY != 0f && newSign != 0f && newSign != lastSignY) {
                        haptics.sliderStep(0.5f)
                    }
                    if (abs(nextY) > 1.5f) lastSignY = newSign
                    dragRotY = nextY
                    dragRotX = nextX
                }
            }
            .testTag("brand_fullscreen_3d_stage")
    ) {
        // LAYER 1: Full-screen atmospheric 3D space (crimson glow, parallax depth rings, orbital particles, shockwave)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = stage3DAlpha }
        ) {
            drawFullScreen3DSpace(
                rotY = liveRotY,
                rotX = liveRotX,
                orbitPhase = orbitPhase,
                auraPulse = auraPulse,
                shockwave = pulseAnim.value,
                isInteracting = isDragging
            )
        }

        // LAYER 2: Floating, borderless 3D Veerya V + Crimson Wing Sculpture & Wordmark
        // Positioned cleanly in the upper-center viewport so bottom title & buttons have generous space
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(bottom = 148.dp)
                .graphicsLayer {
                    alpha = stage3DAlpha * entryAnim.value.coerceIn(0f, 1f)
                    cameraDistance = 13f * density.density
                    rotationY = liveRotY
                    rotationX = liveRotX
                    translationY = floatY + (1f - entryAnim.value) * 32f
                    val scale = 0.86f + 0.14f * entryAnim.value + (if (isDragging) 0.04f else 0f)
                    scaleX = scale
                    scaleY = scale
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            VeeryaBrandSculpture3D(
                rotY = liveRotY,
                rotX = liveRotX,
                sheenProgress = sheenSweep,
                isInteracting = isDragging,
                modifier = Modifier.size(168.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "V E E R Y A C H A R Y A",
                fontFamily = PlusJakartaSansFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                letterSpacing = 5.5.sp,
                color = com.example.ui.theme.StudioPalette.BrandIvory,
                maxLines = 1,
                modifier = Modifier.graphicsLayer {
                    translationX = -liveRotY * 0.22f
                    translationY = liveRotX * 0.16f
                }
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .width(if (isDragging) 68.dp else 54.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                CrimsonAccentBright,
                                CrimsonAccent,
                                Color.Transparent
                            )
                        )
                    )
            )
        }

        // LAYER 3: Full-screen edge-to-edge brand reveal video on REPLAY (zero box!)
        if (playingReplayVideo && !videoFailed) {
            BrandRevealVideoSurface(
                replayKey = replayKey,
                centerCrop = true,
                onFinished = {
                    playingReplayVideo = false
                    scope.launch {
                        entryAnim.snapTo(0.88f)
                        entryAnim.animateTo(
                            1f,
                            spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                    onRevealComplete()
                },
                onError = {
                    videoFailed = true
                    playingReplayVideo = false
                    onRevealComplete()
                },
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = videoAlpha }
            )
        }
    }
}

/**
 * 16-layer real-time 3D extruded metallic sculpture of the exact uploaded Veerya Charya
 * off-white V blade + crimson right wing silhouette.
 */
@Composable
private fun VeeryaBrandSculpture3D(
    rotY: Float,
    rotX: Float,
    sheenProgress: Float,
    isInteracting: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val vPath = buildBrandMainVPath(w, h)
        val vBevelRight = buildBrandMainVInnerFacet(w, h)
        val wingPath = buildBrandCrimsonWingPath(w, h)

        val clampedYaw = rotY.coerceIn(-42f, 42f)
        val clampedPitch = rotX.coerceIn(-28f, 28f)
        val lightBias = (clampedYaw / 40f).coerceIn(-1f, 1f)

        // 1. Soft crimson atmospheric backlight behind the V apex
        val glowCenter = Offset(w * (0.52f + lightBias * 0.10f), h * 0.44f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CrimsonAccent.copy(alpha = if (isInteracting) 0.34f else 0.22f),
                    Color.Transparent
                ),
                center = glowCenter,
                radius = w * 0.68f
            ),
            radius = w * 0.68f,
            center = glowCenter
        )

        // 2. Grounded 3D drop shadow shifting opposite tilt
        val baseDropY = 12.dp.toPx()
        withTransform({
            translate(
                left = -clampedYaw * 0.42f,
                top = baseDropY + clampedPitch * 0.28f
            )
        }) {
            drawPath(vPath, color = com.example.ui.theme.PureOledBlack.copy(alpha = 0.72f))
            drawPath(wingPath, color = com.example.ui.theme.PureOledBlack.copy(alpha = 0.68f))
        }

        // 3. 16-layer precision 3D metallic depth extrusion
        val layers = 16
        val stepX = (-clampedYaw / 30f) * 1.15.dp.toPx() - 0.14.dp.toPx()
        val stepY = (clampedPitch / 24f) * 0.90.dp.toPx() + 0.32.dp.toPx()

        for (i in layers downTo 1) {
            val ratio = i.toFloat() / layers.toFloat()
            val vShade = Color(
                red = (0.38f - ratio * 0.20f).coerceIn(0.10f, 0.45f),
                green = (0.38f - ratio * 0.20f).coerceIn(0.10f, 0.45f),
                blue = (0.40f - ratio * 0.20f).coerceIn(0.12f, 0.48f),
                alpha = 0.96f - ratio * 0.32f
            )
            val wingShade = Color(
                red = (0.52f - ratio * 0.26f).coerceIn(0.18f, 0.56f),
                green = 0.04f,
                blue = 0.08f,
                alpha = 0.96f - ratio * 0.30f
            )
            withTransform({ translate(left = stepX * i, top = stepY * i) }) {
                drawPath(path = vPath, color = vShade)
                drawPath(path = wingPath, color = wingShade)
            }
        }

        // 4. Front brushed off-white ivory-titanium V blade face
        val vFaceBrush = Brush.linearGradient(
            colors = listOf(
                com.example.ui.theme.StudioPalette.BrandIvoryLight,
                com.example.ui.theme.StudioPalette.BrandIvoryMid,
                com.example.ui.theme.StudioPalette.BrandIvoryPeak
            ),
            start = Offset(w * (0.12f + lightBias * 0.26f), h * 0.08f),
            end = Offset(w * 0.64f, h * 0.92f)
        )
        drawPath(path = vPath, brush = vFaceBrush)

        // Subtle chiseled right bevel facet inside the V blade
        clipPath(vPath) {
            drawPath(
                path = vBevelRight,
                color = com.example.ui.theme.PureOledBlack.copy(alpha = (0.14f - lightBias * 0.07f).coerceIn(0.05f, 0.22f))
            )
            // Sweeping razor metallic specular glint
            val bandX = w * sheenProgress
            val glintBrush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    com.example.ui.theme.ObsidianForeground.copy(alpha = if (isInteracting) 0.55f else 0.38f),
                    Color.Transparent
                ),
                start = Offset(bandX - w * 0.20f, 0f),
                end = Offset(bandX + w * 0.20f, h)
            )
            drawRect(brush = glintBrush)
        }

        drawPath(
            path = vPath,
            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.55f),
            style = Stroke(width = 0.9.dp.toPx(), join = StrokeJoin.Miter)
        )

        // 5. Front sculpted crimson right wing
        val wingBrush = Brush.linearGradient(
            colors = listOf(
                com.example.ui.theme.StudioPalette.BrandCrimsonLight,
                com.example.ui.theme.StudioPalette.BrandCrimsonMid,
                com.example.ui.theme.StudioPalette.BrandCrimsonDeep
            ),
            start = Offset(w * (0.58f + lightBias * 0.14f), h * 0.12f),
            end = Offset(w * 0.88f, h * 0.42f)
        )
        drawPath(path = wingPath, brush = wingBrush)

        clipPath(wingPath) {
            val bandX = w * sheenProgress
            val wingGlint = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    com.example.ui.theme.ObsidianForeground.copy(alpha = 0.42f),
                    Color.Transparent
                ),
                start = Offset(bandX - w * 0.18f, 0f),
                end = Offset(bandX + w * 0.18f, h)
            )
            drawRect(brush = wingGlint)
        }

        drawPath(
            path = wingPath,
            color = CrimsonAccentBright.copy(alpha = 0.65f),
            style = Stroke(width = 0.85.dp.toPx(), join = StrokeJoin.Miter)
        )
    }
}

/** Exact silhouette of the off-white V blade from AppIcon_c35cd6c8.png / Main_0fffd007.png. */
private fun buildBrandMainVPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.13f, h * 0.14f)
    lineTo(w * 0.485f, h * 0.14f)
    quadraticTo(w * 0.445f, h * 0.185f, w * 0.435f, h * 0.235f)
    lineTo(w * 0.585f, h * 0.625f)
    lineTo(w * 0.485f, h * 0.855f)
    close()
}

private fun buildBrandMainVInnerFacet(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.34f, h * 0.14f)
    lineTo(w * 0.485f, h * 0.14f)
    quadraticTo(w * 0.445f, h * 0.185f, w * 0.435f, h * 0.235f)
    lineTo(w * 0.585f, h * 0.625f)
    lineTo(w * 0.485f, h * 0.855f)
    lineTo(w * 0.45f, h * 0.64f)
    close()
}

/** Exact silhouette of the floating crimson wing wedge from AppIcon_c35cd6c8.png / Main_0fffd007.png. */
private fun buildBrandCrimsonWingPath(w: Float, h: Float): Path = Path().apply {
    moveTo(w * 0.60f, h * 0.14f)
    lineTo(w * 0.88f, h * 0.14f)
    quadraticTo(w * 0.74f, h * 0.22f, w * 0.685f, h * 0.365f)
    close()
}

/**
 * Full-screen atmospheric obsidian 3D space:
 * parallax crimson nebula, elliptical 3D orbital rings that tilt with drag, drifting depth sparks,
 * and tap-triggered full-screen shockwave ring.
 */
private fun DrawScope.drawFullScreen3DSpace(
    rotY: Float,
    rotX: Float,
    orbitPhase: Float,
    auraPulse: Float,
    shockwave: Float,
    isInteracting: Boolean
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.40f
    val shiftX = -rotY * 1.45f
    val shiftY = rotX * 1.15f

    // 1. Deep radial crimson ambient atmosphere following 3D tilt
    val auraCenter = Offset(cx + shiftX * 0.7f, cy + shiftY * 0.7f)
    val auraRadius = size.width * 0.88f * auraPulse
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                CrimsonAccent.copy(alpha = if (isInteracting) 0.24f else 0.15f),
                CrimsonAccent.copy(alpha = 0.04f),
                Color.Transparent
            ),
            center = auraCenter,
            radius = auraRadius
        ),
        radius = auraRadius,
        center = auraCenter
    )

    // 2. Subtle precision horizontal crimson horizon hairline (nods to reveal short frame 00:00)
    val horizonY = cy + shiftY * 0.35f
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                CrimsonAccent.copy(alpha = if (isInteracting) 0.35f else 0.18f),
                Color.Transparent
            )
        ),
        start = Offset(0f, horizonY),
        end = Offset(size.width, horizonY),
        strokeWidth = 1.dp.toPx()
    )

    // 3. Tilted 3D elliptical orbital rings around the floating sculpture
    val ring1Rx = size.width * 0.40f
    val ring1Ry = size.width * (0.14f + abs(rotX) * 0.0025f)
    withTransform({
        translate(left = cx + shiftX * 0.45f, top = cy + shiftY * 0.45f)
        rotate(degrees = -14f + rotY * 0.25f, pivot = Offset.Zero)
    }) {
        drawOval(
            color = com.example.ui.theme.ObsidianForeground.copy(alpha = if (isInteracting) 0.14f else 0.07f),
            topLeft = Offset(-ring1Rx, -ring1Ry),
            size = androidx.compose.ui.geometry.Size(ring1Rx * 2f, ring1Ry * 2f),
            style = Stroke(width = 1.dp.toPx())
        )
        // Bright orbiting crimson spark on ring 1
        val px = cos(orbitPhase) * ring1Rx
        val py = sin(orbitPhase) * ring1Ry
        drawCircle(
            color = CrimsonAccentBright.copy(alpha = 0.85f),
            radius = 3.dp.toPx(),
            center = Offset(px, py)
        )
        drawCircle(
            color = CrimsonAccent.copy(alpha = 0.26f),
            radius = 9.dp.toPx(),
            center = Offset(px, py)
        )
    }

    val ring2Rx = size.width * 0.52f
    val ring2Ry = size.width * (0.19f + abs(rotY) * 0.0018f)
    withTransform({
        translate(left = cx + shiftX * 0.25f, top = cy + shiftY * 0.25f)
        rotate(degrees = 18f - rotY * 0.18f, pivot = Offset.Zero)
    }) {
        drawOval(
            color = CrimsonAccent.copy(alpha = if (isInteracting) 0.20f else 0.10f),
            topLeft = Offset(-ring2Rx, -ring2Ry),
            size = androidx.compose.ui.geometry.Size(ring2Rx * 2f, ring2Ry * 2f),
            style = Stroke(width = 1.dp.toPx())
        )
        val px2 = cos(-orbitPhase * 0.7f + 1.4f) * ring2Rx
        val py2 = sin(-orbitPhase * 0.7f + 1.4f) * ring2Ry
        drawCircle(
            color = com.example.ui.theme.ObsidianForeground.copy(alpha = 0.65f),
            radius = 2.2.dp.toPx(),
            center = Offset(px2, py2)
        )
    }

    // 4. Parallax 3D floating depth particles across full screen
    for (i in 0 until 18) {
        val seedAngle = i * 2.39996f + orbitPhase * (0.06f + (i % 3) * 0.03f)
        val depth = 0.35f + (i % 5) * 0.16f
        val radius = size.width * (0.18f + (i % 7) * 0.085f)
        val x = cx + cos(seedAngle) * radius + shiftX * depth
        val y = cy + sin(seedAngle) * radius * 1.15f + shiftY * depth
        val dotColor = if (i % 4 == 0) CrimsonAccentBright else com.example.ui.theme.ObsidianForeground
        drawCircle(
            color = dotColor.copy(alpha = 0.14f + depth * 0.22f),
            radius = (1.1f + depth * 1.3f).dp.toPx(),
            center = Offset(x, y)
        )
    }

    // 5. Tap / double-tap expanding full-screen crimson shockwave ring
    if (shockwave in 0.01f..0.99f) {
        val maxR = size.height * 0.56f
        val r = 24.dp.toPx() + maxR * shockwave
        val alpha = (1f - shockwave).coerceIn(0f, 1f)
        drawCircle(
            color = CrimsonAccentBright.copy(alpha = alpha * 0.65f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (2.5f * alpha + 0.6f).dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

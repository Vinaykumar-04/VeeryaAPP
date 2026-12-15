package com.example.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.haptics.LocalVeeryaHaptics
import com.example.ui.theme.VeeryaTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

private object ProfileHeroBitmapCache {
    private val cache = ConcurrentHashMap<String, ImageBitmap>()

    fun get(key: String): ImageBitmap? = cache[key]

    fun put(key: String, bitmap: ImageBitmap) {
        if (cache.size > 4) {
            cache.clear()
        }
        cache[key] = bitmap
    }
}

/**
 * Decodes and caches the user's local profile photo off the main thread so scrolling
 * and tab switches run at a locked 60/120fps with zero bitmap decode stalls.
 */
@Composable
internal fun rememberDecodedProfileBitmap(photoPath: String): ImageBitmap? {
    val fileStamp = remember(photoPath) {
        if (photoPath.isBlank()) {
            ""
        } else {
            val file = File(photoPath)
            if (file.exists()) "${file.absolutePath}:${file.lastModified()}:${file.length()}" else ""
        }
    }
    val cached = remember(fileStamp) {
        if (fileStamp.isBlank()) null else ProfileHeroBitmapCache.get(fileStamp)
    }
    val decoded by produceState<ImageBitmap?>(initialValue = cached, key1 = fileStamp) {
        if (fileStamp.isBlank()) {
            value = null
            return@produceState
        }
        ProfileHeroBitmapCache.get(fileStamp)?.let {
            value = it
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(photoPath)
                if (!file.exists() || file.length() <= 0L) return@runCatching null
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, boundsOpts)
                var sampleSize = 1
                val maxEdge = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
                while (maxEdge / sampleSize > 1440) {
                    sampleSize *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                BitmapFactory.decodeFile(file.absolutePath, decodeOpts)?.asImageBitmap()?.also {
                    ProfileHeroBitmapCache.put(fileStamp, it)
                }
            }.getOrNull()
        }
    }
    return decoded
}

/**
 * Pinned top utility bar for the Home screen:
 * - Reads scroll collapse progress strictly inside Modifier.graphicsLayer lambdas (zero recomposition per frame).
 * - Smoothly cross-fades & scales the 40dp circular Profile Avatar as the fixed-height full-bleed Hero photo recedes.
 */
@Composable
fun HomeUtilityTopBar(
    compactTitle: String,
    collapseProgressProvider: () -> Float,
    profilePhotoPath: String,
    displayName: String,
    aacharyaWaitlist: Boolean,
    onOpenExplore: () -> Unit,
    onOpenAacharya: () -> Unit,
    onOpenProfile: () -> Unit,
    tapasyaTapCount: Int = 0,
    tapasyaUnlocked: Boolean = false,
    onTapGeometricEmblem: () -> Unit = {},
    customization: com.example.data.AppCustomization = com.example.data.AppCustomization(),
    isPro: Boolean = false,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val haptics = LocalVeeryaHaptics.current
    val cachedBitmap = rememberDecodedProfileBitmap(profilePhotoPath)
    val hasPhoto = cachedBitmap != null

    Box(modifier = modifier.fillMaxWidth()) {
        // Subtle header backdrop fading in only in the GPU render phase once hero collapses
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    val p = collapseProgressProvider().coerceIn(0f, 1f)
                    alpha = ((p - 0.48f) / 0.42f).coerceIn(0f, 1f)
                }
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            vc.background.copy(alpha = 0.94f),
                            vc.background.copy(alpha = 0.80f),
                            Color.Transparent
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            val showCompactAacharyaIcon = maxWidth < 380.dp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    GeometricVeeryaEmblem(
                        tapProgress = tapasyaTapCount,
                        tapasyaUnlocked = tapasyaUnlocked,
                        onTap = onTapGeometricEmblem,
                        customization = customization
                    )
                    Text(
                        text = compactTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = vc.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .graphicsLayer {
                                val p = collapseProgressProvider().coerceIn(0f, 1f)
                                val titleAlpha = ((p - 0.52f) / 0.44f).coerceIn(0f, 1f)
                                alpha = titleAlpha
                                translationY = (1f - titleAlpha) * 14f
                            }
                            .testTag("home_compact_inline_title")
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExploreHeaderPill(
                        onClick = {
                            haptics.tap()
                            onOpenExplore()
                        }
                    )

                    if (!showCompactAacharyaIcon) {
                        AacharyaHeaderPill(
                            isJoined = aacharyaWaitlist,
                            onClick = {
                                haptics.tap()
                                onOpenAacharya()
                            }
                        )
                    } else {
                        IconButton(
                            onClick = {
                                haptics.tap()
                                onOpenAacharya()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_aacharya_button")
                        ) {
                            AacharyaEmblem(
                                size = 38.dp,
                                accentColor = vc.accent,
                                zenMode = vc.zenMode
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.tap()
                            onOpenProfile()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_profile_button")
                    ) {
                        ProGoldRingFrame(
                            isPro = isPro,
                            size = 40.dp,
                            ringWidth = 2.25.dp,
                            innerGap = 1.5.dp,
                            defaultBorderColor = if (hasPhoto) vc.accent.copy(alpha = 0.55f) else vc.border,
                            modifier = if (isPro) Modifier.testTag("home_profile_pro_gold_ring") else Modifier
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .background(
                                        if (hasPhoto) vc.background.copy(alpha = 0.42f) else vc.glassTop
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cachedBitmap != null) {
                                    // Subtle icon hint while full 16:9 hero photo is expanded (scroll = 0)
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = null,
                                        tint = vc.foreground.copy(alpha = 0.85f),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .graphicsLayer {
                                                val p = collapseProgressProvider().coerceIn(0f, 1f)
                                                val morph = ((p - 0.12f) / 0.65f).coerceIn(0f, 1f)
                                                alpha = (1f - morph * 1.45f).coerceIn(0f, 1f)
                                            }
                                    )
                                    // Morphed 40dp circular Profile Avatar driven purely in GPU render phase
                                    Image(
                                        bitmap = cachedBitmap,
                                        contentDescription = "Profile & Settings for $displayName",
                                        contentScale = ContentScale.Crop,
                                        alignment = BiasAlignment(0f, -0.2f),
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                            .graphicsLayer {
                                                val p = collapseProgressProvider().coerceIn(0f, 1f)
                                                val morph = ((p - 0.12f) / 0.65f).coerceIn(0f, 1f)
                                                alpha = morph
                                                val morphScale = 0.72f + (0.28f * morph)
                                                scaleX = morphScale
                                                scaleY = morphScale
                                            }
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Person,
                                        contentDescription = "Profile & Settings",
                                        tint = if (isPro) ProGoldRingTokens.RoyalGold else vc.foreground,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Fixed-height editorial Welcome Hero background layer with zero mid-scroll layout resizing.
 * All parallax, fade, and scale transitions are evaluated exclusively inside Modifier.graphicsLayer
 * from LazyColumn scroll offset providers for locked 60/120fps scrolling without jitter.
 */
@Composable
fun CollapsingWelcomeHero(
    greetingTwoLine: String,
    heroDisplayName: String,
    subtitleMotto: String,
    heroHeightDp: Dp,
    scrollOffsetPxProvider: () -> Float,
    collapseProgressProvider: () -> Float,
    profilePhotoPath: String = "",
    topInsetDp: Dp = 60.dp,
    onTapGreeting: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val vc = VeeryaTheme.colors
    val density = LocalDensity.current
    val slideDistancePx = remember(density) { with(density) { 26.dp.toPx() } }
    val heroBitmap = rememberDecodedProfileBitmap(profilePhotoPath)
    val hasHeroPhoto = heroBitmap != null

    val greetingReveal = remember { Animatable(0f) }
    val nameReveal = remember { Animatable(0f) }
    val mottoReveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            greetingReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 520, delayMillis = 50, easing = FastOutSlowInEasing)
            )
        }
        launch {
            nameReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, delayMillis = 160, easing = FastOutSlowInEasing)
            )
        }
        launch {
            mottoReveal.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 560, delayMillis = 270, easing = FastOutSlowInEasing)
            )
        }
    }

    val primaryHeroColor = vc.foreground
    val greetingColor = vc.foreground.copy(alpha = if (hasHeroPhoto) 0.86f else 0.60f)
    val mottoColor = vc.foreground.copy(alpha = if (hasHeroPhoto) 0.88f else 0.68f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(heroHeightDp)
            .clipToBounds()
            .testTag("home_welcome_hero_canvas")
    ) {
        if (heroBitmap != null) {
            // Full 16:9 Profile Photo Hero canvas with upper-center focal bias & GPU parallax
            Image(
                bitmap = heroBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(0f, -0.2f),
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val offset = scrollOffsetPxProvider()
                        val p = collapseProgressProvider().coerceIn(0f, 1f)
                        translationY = -offset * 0.35f
                        alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                        val subtleZoom = 1.0f + (p * 0.05f)
                        scaleX = subtleZoom
                        scaleY = subtleZoom
                    }
                    .testTag("home_hero_photo_background")
            )

            // Smooth theme-bound bottom gradient scrim keeping greeting typography razor-sharp
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = collapseProgressProvider().coerceIn(0f, 1f)
                        alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                    }
                    .background(
                        Brush.verticalGradient(
                            0.0f to vc.background.copy(alpha = 0.22f),
                            0.46f to vc.background.copy(alpha = 0.56f),
                            0.84f to vc.background.copy(alpha = 0.90f),
                            1.0f to vc.background
                        )
                    )
            )
        } else if (!vc.zenMode) {
            // #HEX obsidian radial glow fallback when no profile photo is uploaded
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = collapseProgressProvider().coerceIn(0f, 1f)
                        alpha = (1f - p * 1.15f).coerceIn(0f, 1f)
                    }
            ) {
                val radius = size.width * 0.78f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            vc.accent.copy(alpha = if (vc.isDark) 0.16f else 0.09f),
                            vc.accent.copy(alpha = if (vc.isDark) 0.05f else 0.02f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.18f, size.height * 0.42f),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(size.width * 0.18f, size.height * 0.42f)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topInsetDp, bottom = 14.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        val offset = scrollOffsetPxProvider()
                        val p = collapseProgressProvider().coerceIn(0f, 1f)
                        val heroScale = 1.0f - (0.12f * p)
                        scaleX = heroScale
                        scaleY = heroScale
                        alpha = (1f - p * 1.35f).coerceIn(0f, 1f)
                        translationY = -offset * 0.48f
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    },
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val greetingInteraction = remember { MutableInteractionSource() }
                Text(
                    text = greetingTwoLine.replace("\n", " "),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = (-0.3).sp
                    ),
                    color = greetingColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = greetingReveal.value
                            translationY = (1f - greetingReveal.value) * slideDistancePx
                        }
                        .then(
                            if (onTapGreeting != null) {
                                Modifier.clickable(
                                    interactionSource = greetingInteraction,
                                    indication = null,
                                    onClick = onTapGreeting
                                )
                            } else {
                                Modifier
                            }
                        )
                        .testTag("home_hero_greeting")
                )

                Text(
                    text = heroDisplayName,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.8).sp
                    ),
                    color = primaryHeroColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .graphicsLayer {
                            alpha = nameReveal.value
                            translationY = (1f - nameReveal.value) * slideDistancePx
                        }
                        .testTag("home_workspace_title")
                )

                if (subtitleMotto.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = mottoReveal.value
                                translationY = (1f - mottoReveal.value) * (slideDistancePx * 0.85f)
                            }
                    ) {
                        Box(
                            modifier = Modifier
                                .width(20.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(vc.accent.copy(alpha = 0.88f))
                        )
                        Text(
                            text = subtitleMotto,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.Normal
                            ),
                            color = mottoColor,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("home_workspace_motto")
                        )
                    }
                }
            }
        }
    }
}

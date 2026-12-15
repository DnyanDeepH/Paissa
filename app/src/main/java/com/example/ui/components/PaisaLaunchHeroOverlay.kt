package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.sin

/**
 * Shared coordinate anchor connecting the hero Paisa emblem to the exact measured
 * position and size of either the Top Bar's left Brand Capsule emblem or AppLockScreen's emblem.
 * Null once the flight finishes so normal runtime incurs zero tracking overhead.
 */
class LaunchHeroAnchorState {
    @Volatile
    var targetCenterInRoot: Offset? = null

    @Volatile
    var targetSizePx: Float = 0f

    var overlayCoversEmblem by mutableStateOf(true)
}

enum class HeroFlightMode {
    COLD_LAUNCH_TO_TOP_BAR,
    COLD_LAUNCH_TO_LOCK_SCREEN,
    UNLOCK_TO_TOP_BAR
}

// Use compositionLocalOf (not static) so clearing the anchor after launch only updates the
// emblem reader instead of recomposing the entire PaisaApp / AppLockScreen subtree.
val LocalLaunchHeroAnchor = compositionLocalOf<LaunchHeroAnchorState?> { null }

// Expo-style Apple ease-out curve: brisk lift-off with an ultra-silky, long deceleration tail
private val HeroFlightEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val BackdropFadeEasing = CubicBezierEasing(0.33f, 0f, 0.2f, 1f)
private val GlintSweepEasing = CubicBezierEasing(0.25f, 0.1f, 0.25f, 1f)
private val HeroBackdropColor = Color(0xFF0B0F17)

/**
 * Unified Hero Fly-In Overlay for both standard launch and Fingerprint/PIN App Lock flows:
 * - COLD_LAUNCH_TO_TOP_BAR: Single round splash logo pulses with Liquid Glass glint, then glides
 *   directly into the Top-Left Brand Capsule of the Top Bar while Overview fades in underneath.
 * - COLD_LAUNCH_TO_LOCK_SCREEN: Same single round splash logo pulses with Liquid Glass glint,
 *   then glides directly into AppLockScreen's round emblem before the biometric prompt appears.
 * - UNLOCK_TO_TOP_BAR: Right after Fingerprint/Device PIN/App PIN succeeds, the exact same round
 *   emblem lifts from AppLockScreen with a Liquid Glass glint and glides directly into the
 *   Top-Left Brand Capsule while the live app fades in underneath.
 */
@Composable
fun PaisaLaunchHeroOverlay(
    heroAnchor: LaunchHeroAnchorState,
    isContentReady: Boolean,
    isSplashDismissed: Boolean,
    measuredStartSizePx: Float?,
    measuredStartCenter: Offset?,
    flightMode: HeroFlightMode,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val defaultStartSizeDp = if (flightMode == HeroFlightMode.UNLOCK_TO_TOP_BAR) 76.dp else 92.dp
    val defaultStartSizePx = with(density) { defaultStartSizeDp.toPx() }
    val resolvedStartSizePx = (measuredStartSizePx?.takeIf { it > 1f }) ?: defaultStartSizePx
    val resolvedStartSizeDp = with(density) { resolvedStartSizePx.toDp() }
    val arcLiftPx = with(density) {
        when (flightMode) {
            HeroFlightMode.COLD_LAUNCH_TO_TOP_BAR -> 14.dp.toPx()
            HeroFlightMode.UNLOCK_TO_TOP_BAR -> 10.dp.toPx()
            HeroFlightMode.COLD_LAUNCH_TO_LOCK_SCREEN -> 0f
        }
    }
    val wordmarkOffsetPx = resolvedStartSizePx * 0.5f + with(density) { 22.dp.toPx() }

    val latestContentReady by rememberUpdatedState(isContentReady)
    val latestSplashDismissed by rememberUpdatedState(isSplashDismissed)
    val latestFlightMode by rememberUpdatedState(flightMode)

    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    val pulseScale = remember { Animatable(1f) }
    val flightProgress = remember { Animatable(0f) }
    val glintProgress = remember { Animatable(-0.85f) }
    val haloAlpha = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val backdropAlpha = remember { Animatable(1f) }
    val heroAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        // 1. Wait for Android 12+ system splash handoff on cold launches (already exact 1:1 logo)
        if (latestFlightMode != HeroFlightMode.UNLOCK_TO_TOP_BAR && !latestSplashDismissed) {
            withTimeoutOrNull(180L) {
                snapshotFlow { latestSplashDismissed }.first { it }
            }
        }

        // 2. Let target screen (PaisaApp or AppLockScreen) finish initial composition & emblem
        //    anchor measurement underneath so ZERO layout work competes with animation frames.
        if (!latestContentReady) {
            snapshotFlow { latestContentReady }.first { it }
        }
        // Two settled frames ensure layout, first Room snapshot, and GPU pipeline are warm
        withFrameNanos { }
        withFrameNanos { }

        // Wait briefly if target emblem measurement arrives one frame later (e.g., first unlock)
        if (heroAnchor.targetCenterInRoot == null) {
            val deadlineNanos = System.nanoTime() + 240_000_000L
            while (heroAnchor.targetCenterInRoot == null && System.nanoTime() < deadlineNanos) {
                withFrameNanos { }
            }
        }

        val resolvedMode = latestFlightMode
        if (heroAnchor.targetCenterInRoot == null) {
            // Graceful fallback dissolve if no target anchor is mounted
            heroAnchor.overlayCoversEmblem = false
            coroutineScope {
                launch {
                    haloAlpha.animateTo(1f, tween(160, easing = FastOutSlowInEasing))
                    haloAlpha.animateTo(0f, tween(200, easing = FastOutSlowInEasing))
                }
                launch {
                    glintProgress.animateTo(1.85f, tween(280, easing = GlintSweepEasing))
                }
                launch {
                    pulseScale.animateTo(1.06f, tween(260, easing = HeroFlightEasing))
                }
                launch {
                    delay(120L)
                    backdropAlpha.animateTo(0f, tween(280, easing = BackdropFadeEasing))
                }
                launch {
                    delay(140L)
                    heroAlpha.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
                }
            }
            onFinished()
            return@LaunchedEffect
        }

        // 3. Single continuous, overlapping GPU choreography tailored to each seamless phase
        when (resolvedMode) {
            HeroFlightMode.COLD_LAUNCH_TO_TOP_BAR -> {
                coroutineScope {
                    launch {
                        pulseScale.animateTo(
                            targetValue = 1.055f,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing)
                        )
                        pulseScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 340f)
                        )
                    }
                    launch {
                        glintProgress.animateTo(
                            targetValue = 1.85f,
                            animationSpec = tween(durationMillis = 320, easing = GlintSweepEasing)
                        )
                    }
                    launch {
                        haloAlpha.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
                        delay(40L)
                        haloAlpha.animateTo(0f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
                    }
                    launch {
                        wordmarkAlpha.animateTo(1f, tween(durationMillis = 170, easing = FastOutSlowInEasing))
                        delay(70L)
                        wordmarkAlpha.animateTo(0f, tween(durationMillis = 150, easing = FastOutSlowInEasing))
                    }
                    launch {
                        delay(240L)
                        flightProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 460, easing = HeroFlightEasing)
                        )
                    }
                    launch {
                        delay(280L)
                        backdropAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 350, easing = BackdropFadeEasing)
                        )
                    }
                    launch {
                        delay(620L)
                        heroAnchor.overlayCoversEmblem = false
                        heroAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 110, easing = LinearOutSlowInEasing)
                        )
                    }
                }
            }

            HeroFlightMode.COLD_LAUNCH_TO_LOCK_SCREEN -> {
                // Crisp, silky launch into AppLockScreen's round emblem so biometrics trigger promptly
                coroutineScope {
                    launch {
                        pulseScale.animateTo(
                            targetValue = 1.05f,
                            animationSpec = tween(durationMillis = 130, easing = FastOutSlowInEasing)
                        )
                        pulseScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.84f, stiffness = 380f)
                        )
                    }
                    launch {
                        glintProgress.animateTo(
                            targetValue = 1.85f,
                            animationSpec = tween(durationMillis = 280, easing = GlintSweepEasing)
                        )
                    }
                    launch {
                        haloAlpha.animateTo(1f, tween(durationMillis = 160, easing = FastOutSlowInEasing))
                        delay(30L)
                        haloAlpha.animateTo(0f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
                    }
                    launch {
                        wordmarkAlpha.animateTo(1f, tween(durationMillis = 140, easing = FastOutSlowInEasing))
                        delay(40L)
                        wordmarkAlpha.animateTo(0f, tween(durationMillis = 120, easing = FastOutSlowInEasing))
                    }
                    launch {
                        delay(170L)
                        flightProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 360, easing = HeroFlightEasing)
                        )
                    }
                    launch {
                        delay(200L)
                        backdropAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 280, easing = BackdropFadeEasing)
                        )
                    }
                    launch {
                        delay(470L)
                        heroAnchor.overlayCoversEmblem = false
                        heroAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 90, easing = LinearOutSlowInEasing)
                        )
                    }
                }
            }

            HeroFlightMode.UNLOCK_TO_TOP_BAR -> {
                // Same signature glint + spring lift + silky glide directly into Top-Left Brand Capsule
                coroutineScope {
                    launch {
                        pulseScale.animateTo(
                            targetValue = 1.06f,
                            animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing)
                        )
                        pulseScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = 360f)
                        )
                    }
                    launch {
                        glintProgress.animateTo(
                            targetValue = 1.85f,
                            animationSpec = tween(durationMillis = 280, easing = GlintSweepEasing)
                        )
                    }
                    launch {
                        haloAlpha.animateTo(1f, tween(durationMillis = 170, easing = FastOutSlowInEasing))
                        delay(30L)
                        haloAlpha.animateTo(0f, tween(durationMillis = 210, easing = FastOutSlowInEasing))
                    }
                    launch {
                        delay(150L)
                        flightProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 420, easing = HeroFlightEasing)
                        )
                    }
                    launch {
                        delay(190L)
                        backdropAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 320, easing = BackdropFadeEasing)
                        )
                    }
                    launch {
                        delay(500L)
                        heroAnchor.overlayCoversEmblem = false
                        heroAlpha.animateTo(
                            targetValue = 0f,
                            animationSpec = tween(durationMillis = 100, easing = LinearOutSlowInEasing)
                        )
                    }
                }
            }
        }

        // Wait one clean frame after reaching 0 alpha before unmounting
        withFrameNanos { }
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it },
        contentAlignment = Alignment.Center
    ) {
        // Midnight Slate backdrop that smoothly fades to reveal the live screen underneath
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = backdropAlpha.value }
                .background(HeroBackdropColor)
        )

        // Subtle sky-blue Liquid Glass radial halo behind starting emblem position
        Box(
            modifier = Modifier
                .size(196.dp)
                .graphicsLayer {
                    val h = haloAlpha.value
                    alpha = h
                    val s = 0.80f + 0.24f * h
                    scaleX = s
                    scaleY = s
                    val w = containerSize.width.toFloat()
                    val hh = containerSize.height.toFloat()
                    if (measuredStartCenter != null && w > 0f && hh > 0f) {
                        translationX = measuredStartCenter.x - w * 0.5f
                        translationY = measuredStartCenter.y - hh * 0.5f
                    }
                }
                .drawWithCache {
                    val haloBrush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.00f to Color(0xFF38BDF8).copy(alpha = 0.26f),
                            0.45f to Color(0xFF0284C7).copy(alpha = 0.11f),
                            0.78f to Color(0xFF38BDF8).copy(alpha = 0.03f),
                            1.00f to Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.5f
                    )
                    onDrawBehind {
                        drawCircle(brush = haloBrush)
                    }
                }
        )

        // Soft minimal "Paisa" wordmark beneath centered logo during cold launch Beat 1
        if (flightMode != HeroFlightMode.UNLOCK_TO_TOP_BAR) {
            Text(
                text = "Paisa",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 20.sp,
                    letterSpacing = (-0.3).sp
                ),
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                modifier = Modifier.graphicsLayer {
                    alpha = wordmarkAlpha.value
                    val w = containerSize.width.toFloat()
                    val hh = containerSize.height.toFloat()
                    val baseX = if (measuredStartCenter != null && w > 0f) measuredStartCenter.x - w * 0.5f else 0f
                    val baseY = if (measuredStartCenter != null && hh > 0f) measuredStartCenter.y - hh * 0.5f else 0f
                    translationX = baseX
                    translationY = baseY + wordmarkOffsetPx + (1f - wordmarkAlpha.value) * 12f
                }
            )
        }

        // Single continuous Hero Brand Emblem matching start size/position to the exact pixel
        Box(
            modifier = Modifier
                .size(resolvedStartSizeDp)
                .graphicsLayer {
                    val t = flightProgress.value
                    val targetCenter = heroAnchor.targetCenterInRoot
                    val targetPx = heroAnchor.targetSizePx
                    val w = containerSize.width.toFloat()
                    val h = containerSize.height.toFloat()

                    val targetScale = if (targetPx > 1f) {
                        (targetPx / resolvedStartSizePx).coerceIn(0.2f, 1.5f)
                    } else {
                        0.37f
                    }
                    val currentScale = (1f + (targetScale - 1f) * t) * pulseScale.value
                    scaleX = currentScale
                    scaleY = currentScale

                    if (w > 0f && h > 0f) {
                        val startX = measuredStartCenter?.x ?: (w * 0.5f)
                        val startY = measuredStartCenter?.y ?: (h * 0.5f)
                        val baseOffsetX = startX - w * 0.5f
                        val baseOffsetY = startY - h * 0.5f
                        if (targetCenter != null) {
                            val dx = targetCenter.x - startX
                            val dy = targetCenter.y - startY
                            val arcOffset = -sin(t * Math.PI).toFloat() * arcLiftPx
                            translationX = baseOffsetX + dx * t
                            translationY = baseOffsetY + dy * t + arcOffset
                        } else {
                            translationX = baseOffsetX
                            translationY = baseOffsetY
                        }
                    }
                    alpha = heroAlpha.value
                }
                .clip(CircleShape)
                .drawWithCache {
                    // Cache the diagonal glint shader once so every animation frame does zero allocations
                    val bandWidth = size.width * 0.84f
                    val cachedGlintBrush = Brush.linearGradient(
                        colorStops = arrayOf(
                            0.00f to Color.Transparent,
                            0.44f to Color.White.copy(alpha = 0.28f),
                            0.56f to Color(0xFFD8ECFF).copy(alpha = 0.16f),
                            1.00f to Color.Transparent
                        ),
                        start = Offset(0f, 0f),
                        end = Offset(bandWidth, size.height)
                    )
                    val glintRectSize = Size(bandWidth, size.height)
                    onDrawWithContent {
                        drawContent()
                        val g = glintProgress.value
                        if (g > -0.80f && g < 1.80f && flightProgress.value < 0.35f) {
                            val offsetX = (g * size.width) - (bandWidth * 0.5f)
                            translate(left = offsetX) {
                                drawRect(
                                    brush = cachedGlintBrush,
                                    size = glintRectSize
                                )
                            }
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_paisa_hero_emblem),
                contentDescription = "Paisa",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

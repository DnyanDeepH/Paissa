package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.PaisaTab
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

private data class NavItem(
    val tab: PaisaTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val label: String
)

private fun applyRubberBand(value: Float, minVal: Float, maxVal: Float): Float {
    return when {
        value < minVal -> (minVal - (minVal - value) * 0.24f).coerceAtLeast(minVal - 0.14f)
        value > maxVal -> (maxVal + (value - maxVal) * 0.24f).coerceAtMost(maxVal + 0.14f)
        else -> value
    }
}

private const val CENTER_SLOT_WEIGHT = 1.24f
private const val TOTAL_SLOT_WEIGHT = 4f + CENTER_SLOT_WEIGHT

/**
 * Open path tracing only the curved U-shaped cradle rim (plus short wing lead-ins)
 * used to animate a smooth traveling light pulse beneath the centered '+' button.
 */
private fun buildCradleRimCurvePath(
    width: Float,
    height: Float,
    cradleRadiusPx: Float,
    shoulderRadiusPx: Float,
    cradleCenterYPx: Float,
    wingLeadPx: Float,
    insetPx: Float = 0f
): Path {
    val w = (width - insetPx * 2f).coerceAtLeast(2f)
    val h = (height - insetPx * 2f).coerceAtLeast(2f)
    val cornerR = (h / 2f).coerceAtLeast(1f)
    val cx = insetPx + w / 2f

    val effectiveCradleR = (cradleRadiusPx + insetPx).coerceAtLeast(4f)
    val effectiveShoulderR = (shoulderRadiusPx - insetPx).coerceAtLeast(4f)
    val effectiveCenterY = insetPx + cradleCenterYPx

    val sumR = effectiveCradleR + effectiveShoulderR
    val dy = effectiveShoulderR - cradleCenterYPx
    val dx = sqrt((sumR * sumR - dy * dy).coerceAtLeast(1f))

    val leftShoulderCenterX = cx - dx
    val rightShoulderCenterX = cx + dx
    val shoulderCenterY = insetPx + effectiveShoulderR

    return Path().apply {
        if (leftShoulderCenterX <= insetPx + cornerR + 2f || width <= height) {
            moveTo(insetPx + cornerR, insetPx)
            lineTo(width - insetPx - cornerR, insetPx)
            return@apply
        }

        val startX = (leftShoulderCenterX - wingLeadPx).coerceAtLeast(insetPx + cornerR)
        val endX = (rightShoulderCenterX + wingLeadPx).coerceAtMost(width - insetPx - cornerR)

        moveTo(startX, insetPx)
        lineTo(leftShoulderCenterX, insetPx)

        val leftEndAngleDeg = Math.toDegrees(
            atan2((effectiveCenterY - shoulderCenterY).toDouble(), dx.toDouble())
        ).toFloat()
        val leftSweepDeg = leftEndAngleDeg - (-90f)
        arcTo(
            rect = Rect(
                left = leftShoulderCenterX - effectiveShoulderR,
                top = insetPx,
                right = leftShoulderCenterX + effectiveShoulderR,
                bottom = insetPx + effectiveShoulderR * 2f
            ),
            startAngleDegrees = -90f,
            sweepAngleDegrees = leftSweepDeg,
            forceMoveTo = false
        )

        val cradleStartDeg = Math.toDegrees(
            atan2((shoulderCenterY - effectiveCenterY).toDouble(), (-dx).toDouble())
        ).toFloat()
        val cradleEndDeg = Math.toDegrees(
            atan2((shoulderCenterY - effectiveCenterY).toDouble(), dx.toDouble())
        ).toFloat()
        val cradleSweepDeg = -(cradleStartDeg - cradleEndDeg)
        arcTo(
            rect = Rect(
                left = cx - effectiveCradleR,
                top = effectiveCenterY - effectiveCradleR,
                right = cx + effectiveCradleR,
                bottom = effectiveCenterY + effectiveCradleR
            ),
            startAngleDegrees = cradleStartDeg,
            sweepAngleDegrees = cradleSweepDeg,
            forceMoveTo = false
        )

        val rightStartDeg = Math.toDegrees(
            atan2((effectiveCenterY - shoulderCenterY).toDouble(), (-dx).toDouble())
        ).toFloat()
        val rightSweepDeg = 270f - rightStartDeg
        arcTo(
            rect = Rect(
                left = rightShoulderCenterX - effectiveShoulderR,
                top = insetPx,
                right = rightShoulderCenterX + effectiveShoulderR,
                bottom = insetPx + effectiveShoulderR * 2f
            ),
            startAngleDegrees = rightStartDeg,
            sweepAngleDegrees = rightSweepDeg,
            forceMoveTo = false
        )

        lineTo(endX, insetPx)
    }
}

/**
 * Builds a G1 tangent-continuous capsule path with a smooth curved U-shaped top cradle
 * centered horizontally to nestle the floating circular '+' / Add Person button.
 */
private fun buildCradledNavTrackPath(
    width: Float,
    height: Float,
    cradleRadiusPx: Float,
    shoulderRadiusPx: Float,
    cradleCenterYPx: Float,
    insetPx: Float = 0f
): Path {
    val w = (width - insetPx * 2f).coerceAtLeast(2f)
    val h = (height - insetPx * 2f).coerceAtLeast(2f)
    val cornerR = (h / 2f).coerceAtLeast(1f)
    val cx = insetPx + w / 2f

    val effectiveCradleR = (cradleRadiusPx + insetPx).coerceAtLeast(4f)
    val effectiveShoulderR = (shoulderRadiusPx - insetPx).coerceAtLeast(4f)
    val effectiveCenterY = insetPx + cradleCenterYPx

    val sumR = effectiveCradleR + effectiveShoulderR
    val dy = effectiveShoulderR - cradleCenterYPx
    val dx = sqrt((sumR * sumR - dy * dy).coerceAtLeast(1f))

    val leftShoulderCenterX = cx - dx
    val rightShoulderCenterX = cx + dx
    val shoulderCenterY = insetPx + effectiveShoulderR

    return Path().apply {
        if (leftShoulderCenterX <= insetPx + cornerR + 2f || width <= height) {
            // Fallback capsule path for ultra-narrow preview containers
            addRoundRect(
                androidx.compose.ui.geometry.RoundRect(
                    left = insetPx,
                    top = insetPx,
                    right = width - insetPx,
                    bottom = height - insetPx,
                    cornerRadius = CornerRadius(cornerR, cornerR)
                )
            )
            return@apply
        }

        // Start on flat top edge after left pill semicircle
        moveTo(insetPx + cornerR, insetPx)
        lineTo(leftShoulderCenterX, insetPx)

        // Left rounded shoulder fillet curving smoothly into the cradle arc
        val leftEndAngleDeg = Math.toDegrees(
            atan2((effectiveCenterY - shoulderCenterY).toDouble(), dx.toDouble())
        ).toFloat()
        val leftSweepDeg = leftEndAngleDeg - (-90f)
        arcTo(
            rect = Rect(
                left = leftShoulderCenterX - effectiveShoulderR,
                top = insetPx,
                right = leftShoulderCenterX + effectiveShoulderR,
                bottom = insetPx + effectiveShoulderR * 2f
            ),
            startAngleDegrees = -90f,
            sweepAngleDegrees = leftSweepDeg,
            forceMoveTo = false
        )

        // Smooth U-shaped center cradle arc dipping beneath the floating circle
        val cradleStartDeg = Math.toDegrees(
            atan2((shoulderCenterY - effectiveCenterY).toDouble(), (-dx).toDouble())
        ).toFloat()
        val cradleEndDeg = Math.toDegrees(
            atan2((shoulderCenterY - effectiveCenterY).toDouble(), dx.toDouble())
        ).toFloat()
        val cradleSweepDeg = -(cradleStartDeg - cradleEndDeg)
        arcTo(
            rect = Rect(
                left = cx - effectiveCradleR,
                top = effectiveCenterY - effectiveCradleR,
                right = cx + effectiveCradleR,
                bottom = effectiveCenterY + effectiveCradleR
            ),
            startAngleDegrees = cradleStartDeg,
            sweepAngleDegrees = cradleSweepDeg,
            forceMoveTo = false
        )

        // Right rounded shoulder fillet curving smoothly back onto the flat top edge
        val rightStartDeg = Math.toDegrees(
            atan2((effectiveCenterY - shoulderCenterY).toDouble(), (-dx).toDouble())
        ).toFloat()
        val rightSweepDeg = 270f - rightStartDeg
        arcTo(
            rect = Rect(
                left = rightShoulderCenterX - effectiveShoulderR,
                top = insetPx,
                right = rightShoulderCenterX + effectiveShoulderR,
                bottom = insetPx + effectiveShoulderR * 2f
            ),
            startAngleDegrees = rightStartDeg,
            sweepAngleDegrees = rightSweepDeg,
            forceMoveTo = false
        )

        lineTo(width - insetPx - cornerR, insetPx)

        // Right capsule semicircle
        arcTo(
            rect = Rect(
                left = width - insetPx - h,
                top = insetPx,
                right = width - insetPx,
                bottom = height - insetPx
            ),
            startAngleDegrees = -90f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )

        lineTo(insetPx + cornerR, height - insetPx)

        // Left capsule semicircle
        arcTo(
            rect = Rect(
                left = insetPx,
                top = insetPx,
                right = insetPx + h,
                bottom = height - insetPx
            ),
            startAngleDegrees = 90f,
            sweepAngleDegrees = 180f,
            forceMoveTo = false
        )

        close()
    }
}

private class CradledNavTrackShape(
    private val cradleRadius: Dp,
    private val shoulderRadius: Dp,
    private val cradleCenterYOffset: Dp
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = with(density) {
            buildCradledNavTrackPath(
                width = size.width,
                height = size.height,
                cradleRadiusPx = cradleRadius.toPx(),
                shoulderRadiusPx = shoulderRadius.toPx(),
                cradleCenterYPx = cradleCenterYOffset.toPx()
            )
        }
        return Outline.Generic(path)
    }
}

@Composable
fun PaisaBottomNav(
    selectedTab: PaisaTab,
    onTabSelected: (PaisaTab) -> Unit,
    onAddActionClick: () -> Unit = {},
    isVisibleProvider: () -> Boolean = { true },
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            NavItem(
                tab = PaisaTab.OVERVIEW,
                selectedIcon = Icons.Filled.Dashboard,
                unselectedIcon = Icons.Outlined.Dashboard,
                label = "Overview"
            ),
            NavItem(
                tab = PaisaTab.ANALYTICS,
                selectedIcon = Icons.Filled.PieChart,
                unselectedIcon = Icons.Outlined.PieChart,
                label = "Analytics"
            ),
            NavItem(
                tab = PaisaTab.PEOPLE,
                selectedIcon = Icons.Filled.People,
                unselectedIcon = Icons.Outlined.People,
                label = "People"
            ),
            NavItem(
                tab = PaisaTab.ACCOUNTS,
                selectedIcon = Icons.Filled.AccountBalanceWallet,
                unselectedIcon = Icons.Outlined.AccountBalanceWallet,
                label = "Accounts"
            )
        )
    }

    val selectedIndex = items.indexOfFirst { it.tab == selectedTab }.coerceAtLeast(0)
    var previousIndex by remember { mutableIntStateOf(selectedIndex) }

    // Interactive press-hold & slide scrubbing state
    var isDragging by remember { mutableStateOf(false) }
    var isHoldingLens by remember { mutableStateOf(false) }
    var dragHoveredIndex by remember { mutableIntStateOf(selectedIndex) }
    var pressedTabIndex by remember { mutableIntStateOf(-1) }

    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // Smooth auto-hide animation applied to the full nav bar + center circle:
    // A single near-critically-damped spring drives translation, subtle depth scale, and soft alpha melt
    // in complete lockstep so scroll hide/reveal feels fluid with zero bounce or mid-air cutoffs.
    val isBarVisible = isVisibleProvider()
    val barVisibilityState = animateFloatAsState(
        targetValue = if (isBarVisible) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.98f,
            stiffness = if (isBarVisible) 245f else 190f
        ),
        label = "auto_hide_nav_visibility"
    )
    val barTuckPx = with(density) { 120.dp.toPx() }

    // Unified continuous pill position [0..3]: drives smooth fluid gliding AND live Glow Transfer
    // cross-fade + curved rim pulse without recompositions or shader rebuilds.
    val pillPos = remember { Animatable(selectedIndex.toFloat()) }
    // Subtle droplet rebound impulse (positive = wider/flatter, negative = narrower/plumper on settle)
    val liquidRebound = remember { Animatable(0f) }
    var liveDragPos by remember { mutableFloatStateOf(selectedIndex.toFloat()) }
    var liveDragStretch by remember { mutableFloatStateOf(0f) }
    var dragVelocitySlotsPerSec by remember { mutableFloatStateOf(0f) }
    var isFirstSelectionEffect by remember { mutableStateOf(true) }

    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val currentHaptic by rememberUpdatedState(haptic)
    val currentIsVisible by rememberUpdatedState(isBarVisible)

    // Frame-rate-independent liquid relaxation while holding still mid-drag (identical on 60/90/120Hz)
    LaunchedEffect(isDragging) {
        if (!isDragging) return@LaunchedEffect
        var lastFrameNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                val dtSec = if (lastFrameNanos == 0L) {
                    0.016f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos
                val decay = exp(-dtSec * 14f)
                val v = dragVelocitySlotsPerSec * decay
                dragVelocitySlotsPerSec = if (abs(v) < 0.02f) 0f else v
                val s = liveDragStretch * decay
                liveDragStretch = if (abs(s) < 0.001f) 0f else s
            }
        }
    }

    LaunchedEffect(selectedIndex) {
        if (isFirstSelectionEffect) {
            isFirstSelectionEffect = false
            return@LaunchedEffect
        }
        if (isDragging) return@LaunchedEffect

        val target = selectedIndex.toFloat()
        val prevIdx = previousIndex
        val crossesCenter = (prevIdx <= 1 && selectedIndex >= 2) || (prevIdx >= 2 && selectedIndex <= 1)
        previousIndex = selectedIndex
        dragHoveredIndex = selectedIndex

        // Carry live momentum on rapid taps; trigger a subtle Apple liquid droplet settle
        val launchVel = pillPos.velocity
        val span = abs(target - pillPos.value)
        val springSpec = if (crossesCenter) {
            spring<Float>(
                dampingRatio = 0.78f,
                stiffness = when {
                    span >= 2.2f -> 235f
                    span >= 1.4f -> 260f
                    else -> 285f
                }
            )
        } else {
            spring<Float>(
                dampingRatio = 0.71f,
                stiffness = 315f
            )
        }

        if (span > 0.08f) {
            launch {
                liquidRebound.animateTo(
                    targetValue = -0.026f,
                    animationSpec = tween(durationMillis = 55)
                )
                liquidRebound.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = 0.56f,
                        stiffness = 390f
                    )
                )
            }
        }

        pillPos.animateTo(
            targetValue = target,
            animationSpec = springSpec,
            initialVelocity = launchVel
        )
    }

    // Live active tab index responds immediately while sliding the glass pill across the track
    val activeVisualIndex = if (isDragging) dragHoveredIndex else selectedIndex

    // Plush Apple Liquid Glass swell / lift when holding or sliding the pill (read only in graphicsLayer)
    val liftAmountState: State<Float> = animateFloatAsState(
        targetValue = if (isDragging || isHoldingLens) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 340f
        ),
        label = "liquid_lens_lift"
    )

    val backgroundColor = MaterialTheme.colorScheme.background
    val fabSize = 60.dp
    val trackHeight = 58.dp
    val totalBarHeight = 80.dp // 60.dp circle at top rises 22.dp above the 58.dp cradled track
    val cradleRadius = 35.5.dp // 30.dp circle radius + 5.5.dp clean cradle gap
    val shoulderRadius = 9.5.dp
    val cradleCenterYOffset = 8.dp // 30.dp circle radius - 22.dp protrusion above track top

    val cradledTrackShape = remember {
        CradledNavTrackShape(
            cradleRadius = cradleRadius,
            shoulderRadius = shoulderRadius,
            cradleCenterYOffset = cradleCenterYOffset
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                val vignetteBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        backgroundColor.copy(alpha = 0.24f),
                        backgroundColor.copy(alpha = 0.56f)
                    ),
                    startY = size.height * 0.20f,
                    endY = size.height
                )
                onDrawBehind {
                    val v = barVisibilityState.value.coerceIn(0f, 1f)
                    if (v > 0.002f) {
                        drawRect(brush = vignetteBrush, alpha = v)
                    }
                }
            }
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("paisa_bottom_nav"),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(totalBarHeight)
                .graphicsLayer {
                    val v = barVisibilityState.value.coerceIn(0f, 1f)
                    val hideT = 1f - v
                    val fadeU = ((v - 0.04f) / 0.96f).coerceIn(0f, 1f)
                    val s = 1f - 0.06f * hideT
                    transformOrigin = TransformOrigin(0.5f, 0.9f)
                    scaleX = s
                    scaleY = s
                    translationY = hideT * barTuckPx
                    alpha = fadeU * (2f - fadeU)
                }
        ) {
            val containerWidth = maxWidth
            val horizontalTrackPadding = 5.dp
            val slotsWidth = (containerWidth - horizontalTrackPadding * 2).coerceAtLeast(1.dp)
            val unitWidth = slotsWidth / TOTAL_SLOT_WEIGHT

            val paddingPx by rememberUpdatedState(with(density) { horizontalTrackPadding.toPx() })
            val unitWidthPx by rememberUpdatedState(with(density) { unitWidth.toPx().coerceAtLeast(1f) })
            val dragThresholdPx by rememberUpdatedState(with(density) { 5.dp.toPx() })

            // 1. Soft convex hardware-accelerated drop shadow behind the cradled track
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .align(Alignment.BottomCenter)
                    .shadow(
                        elevation = 12.dp,
                        shape = RoundedCornerShape(trackHeight / 2f),
                        ambientColor = Color.Black.copy(alpha = 0.62f),
                        spotColor = Color.Black.copy(alpha = 0.74f)
                    )
            )

            // 2. Cradled Frosted Obsidian Track + Gliding Liquid Glass Lens + 4 Tab Items
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(trackHeight)
                    .align(Alignment.BottomCenter)
                    .clip(cradledTrackShape)
                    .pointerInput(items.size) {
                        val lastTabIndex = items.lastIndex

                        fun xToContinuousTabIndex(x: Float): Float {
                            val rawUnit = ((x - paddingPx) / unitWidthPx) - 0.5f
                            val rightWingStart = 1f + (1f + CENTER_SLOT_WEIGHT)
                            val rawTab = when {
                                rawUnit <= 1f -> rawUnit
                                rawUnit >= rightWingStart -> rawUnit - CENTER_SLOT_WEIGHT
                                else -> 1f + (rawUnit - 1f) / (1f + CENTER_SLOT_WEIGHT)
                            }
                            return applyRubberBand(rawTab, 0f, lastTabIndex.toFloat())
                        }

                        fun xToTabIndexOrNull(x: Float): Int? {
                            val unitPos = ((x - paddingPx) / unitWidthPx).coerceIn(0f, TOTAL_SLOT_WEIGHT)
                            return when {
                                unitPos < 1f -> 0
                                unitPos < 2f -> 1
                                unitPos < 2f + CENTER_SLOT_WEIGHT -> null // Center cradle slot
                                unitPos < 3f + CENTER_SLOT_WEIGHT -> 2
                                else -> 3
                            }
                        }

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            if (!currentIsVisible) return@awaitEachGesture

                            val downTabIndex = xToTabIndexOrNull(down.position.x) ?: return@awaitEachGesture
                            pressedTabIndex = downTabIndex

                            var didDrag = false
                            var lastX = down.position.x
                            var lastTimeMs = down.uptimeMillis
                            var hovered = currentSelectedIndex

                            // If pressing & holding on the active pill, gently lift it after 110ms
                            val holdJob: Job = coroutineScope.launch {
                                delay(110L)
                                if (!didDrag && downTabIndex == currentSelectedIndex) {
                                    isHoldingLens = true
                                    currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break

                                    if (!change.pressed) {
                                        if (didDrag) {
                                            change.consume()
                                        }
                                        break
                                    }

                                    val totalDx = change.position.x - down.position.x
                                    val stepDx = change.position.x - lastX
                                    val nowMs = change.uptimeMillis
                                    val dtSec = ((nowMs - lastTimeMs).coerceIn(1L, 80L)) / 1000f
                                    lastX = change.position.x
                                    lastTimeMs = nowMs

                                    if (!didDrag && (abs(totalDx) > dragThresholdPx || isHoldingLens)) {
                                        if (abs(totalDx) > dragThresholdPx) {
                                            didDrag = true
                                            liveDragPos = xToContinuousTabIndex(change.position.x)
                                            liveDragStretch = 0f
                                            dragVelocitySlotsPerSec = 0f
                                            isDragging = true
                                            isHoldingLens = true
                                            holdJob.cancel()
                                            pressedTabIndex = -1
                                            hovered = liveDragPos.roundToInt().coerceIn(0, lastTabIndex)
                                            dragHoveredIndex = hovered
                                        }
                                    }

                                    if (didDrag) {
                                        change.consume()

                                        val targetFloat = xToContinuousTabIndex(change.position.x)
                                        val instVel = (stepDx / unitWidthPx) / dtSec
                                        val smoothAlpha = (1f - exp(-dtSec * 22f)).coerceIn(0.18f, 0.85f)
                                        dragVelocitySlotsPerSec = (
                                            dragVelocitySlotsPerSec * (1f - smoothAlpha) +
                                                instVel * smoothAlpha
                                            ).coerceIn(-16f, 16f)
                                        val targetStretch = tanh(dragVelocitySlotsPerSec * 0.082f) * 0.21f
                                        liveDragStretch = liveDragStretch * (1f - smoothAlpha) +
                                            targetStretch * smoothAlpha
                                        liveDragPos = targetFloat

                                        val newHovered = targetFloat.roundToInt().coerceIn(0, lastTabIndex)
                                        if (newHovered != hovered) {
                                            hovered = newHovered
                                            dragHoveredIndex = newHovered
                                            currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                }
                            } finally {
                                holdJob.cancel()
                                pressedTabIndex = -1

                                if (didDrag) {
                                    val finalIndex = hovered.coerceIn(0, lastTabIndex)
                                    previousIndex = finalIndex
                                    val releasePos = liveDragPos
                                    val releaseVel = dragVelocitySlotsPerSec.coerceIn(-8f, 8f)
                                    dragVelocitySlotsPerSec = 0f

                                    coroutineScope.launch(start = CoroutineStart.UNDISPATCHED) {
                                        pillPos.snapTo(releasePos)
                                        isDragging = false
                                        isHoldingLens = false
                                        liveDragStretch = 0f
                                        val crosses = (releasePos <= 1f && finalIndex >= 2) ||
                                            (releasePos >= 2f && finalIndex <= 1)
                                        val settleSpec = if (crosses) {
                                            spring<Float>(dampingRatio = 0.78f, stiffness = 275f)
                                        } else {
                                            spring<Float>(dampingRatio = 0.70f, stiffness = 325f)
                                        }
                                        launch {
                                            liquidRebound.animateTo(
                                                targetValue = 0.028f,
                                                animationSpec = tween(durationMillis = 50)
                                            )
                                            liquidRebound.animateTo(
                                                targetValue = 0f,
                                                animationSpec = spring(
                                                    dampingRatio = 0.54f,
                                                    stiffness = 380f
                                                )
                                            )
                                        }
                                        pillPos.animateTo(
                                            targetValue = finalIndex.toFloat(),
                                            animationSpec = settleSpec,
                                            initialVelocity = releaseVel
                                        )
                                    }

                                    currentOnTabSelected(items[finalIndex].tab)
                                } else {
                                    isHoldingLens = false
                                    dragVelocitySlotsPerSec = 0f
                                    if (downTabIndex != currentSelectedIndex) {
                                        currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    currentOnTabSelected(items[downTabIndex].tab)
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // 1a. Translucent Frosted Obsidian Track surface
                LiquidGlassTrackSurface(
                    modifier = Modifier.fillMaxSize()
                )

                // 1b. Zero-recomposition GPU-driven Soft Cross-Fading Liquid Glass Optical Lens Indicators
                // Both wing lenses stay composed with fixed shader caches; position, stretch, lift,
                // and cross-fade run purely inside graphicsLayer for locked 60/120fps gliding.
                val horizontalInset = 3.dp
                val lensWidth = (unitWidth - horizontalInset * 2).coerceAtLeast(48.dp)
                val lensHeight = 48.dp
                val lensCornerRadius = 24.dp

                val insetPx = with(density) { horizontalInset.toPx() }
                val minXPx = paddingPx + insetPx
                val maxXPx = with(density) {
                    (containerWidth - horizontalTrackPadding - horizontalInset - lensWidth)
                        .toPx()
                        .coerceAtLeast(minXPx)
                }

                val lastTabIdxFloat = items.lastIndex.toFloat()

                // Left Wing Pill (Overview / Analytics)
                LiquidGlassLens(
                    width = lensWidth,
                    height = lensHeight,
                    cornerRadius = lensCornerRadius,
                    specularShiftProvider = {
                        val deform = if (isDragging) {
                            liveDragStretch
                        } else {
                            tanh(pillPos.velocity * 0.068f) * 0.21f
                        }
                        (deform / 0.21f).coerceIn(-1f, 1f)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            val pos = if (isDragging) liveDragPos else pillPos.value
                            val signedDeform = if (isDragging) {
                                liveDragStretch
                            } else {
                                tanh(pillPos.velocity * 0.068f) * 0.21f
                            }
                            val crossT = (pos - 1f).coerceIn(0f, 1f)
                            val fadeOutU = (crossT / 0.72f).coerceIn(0f, 1f)
                            val leftAlpha = 1f - fadeOutU * fadeOutU * (3f - 2f * fadeOutU)

                            val leftTabX = pos.coerceAtMost(1.10f)
                            val targetX = (paddingPx + unitWidthPx * leftTabX + insetPx).coerceIn(minXPx, maxXPx)
                            val lift = if (pos < 1.5f) liftAmountState.value else 0f
                            val baseScale = (0.91f + 0.09f * leftAlpha) * (1f + 0.065f * lift)

                            // Elastic wall rubber-band elongation when pulling left past Overview
                            val leftEdgePull = (-pos).coerceIn(0f, 0.14f)
                            val rebound = liquidRebound.value * leftAlpha
                            val velocityStretch = (abs(signedDeform) * 0.85f + leftEdgePull * 0.72f)
                                .coerceIn(0f, 0.20f)
                            val rawScaleX = (1f + velocityStretch + rebound).coerceAtLeast(0.88f)
                            // Volume-preserving liquid squash: widens horizontally, thins subtly vertically
                            val rawScaleY = (1f / sqrt(rawScaleX)).coerceIn(0.88f, 1.08f)

                            val dragPivotX = (0.5f + tanh(signedDeform * 3.0f) * 0.14f).coerceIn(0.32f, 0.68f)
                            val edgeBlend = (leftEdgePull / 0.05f).coerceIn(0f, 1f)
                            val pivotX = dragPivotX * (1f - edgeBlend) + 0.10f * edgeBlend
                            transformOrigin = TransformOrigin(pivotX, 0.5f)
                            translationX = targetX
                            scaleX = baseScale * rawScaleX
                            scaleY = baseScale * rawScaleY
                            alpha = leftAlpha
                        }
                )

                // Right Wing Pill (People / Accounts)
                LiquidGlassLens(
                    width = lensWidth,
                    height = lensHeight,
                    cornerRadius = lensCornerRadius,
                    specularShiftProvider = {
                        val deform = if (isDragging) {
                            liveDragStretch
                        } else {
                            tanh(pillPos.velocity * 0.068f) * 0.21f
                        }
                        (deform / 0.21f).coerceIn(-1f, 1f)
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            val pos = if (isDragging) liveDragPos else pillPos.value
                            val signedDeform = if (isDragging) {
                                liveDragStretch
                            } else {
                                tanh(pillPos.velocity * 0.068f) * 0.21f
                            }
                            val crossT = (pos - 1f).coerceIn(0f, 1f)
                            val fadeInU = ((crossT - 0.28f) / 0.72f).coerceIn(0f, 1f)
                            val rightAlpha = fadeInU * fadeInU * (3f - 2f * fadeInU)

                            val rightTabX = pos.coerceAtLeast(1.90f) + CENTER_SLOT_WEIGHT
                            val targetX = (paddingPx + unitWidthPx * rightTabX + insetPx).coerceIn(minXPx, maxXPx)
                            val lift = if (pos >= 1.5f) liftAmountState.value else 0f
                            val baseScale = (0.91f + 0.09f * rightAlpha) * (1f + 0.065f * lift)

                            // Elastic wall rubber-band elongation when pulling right past Accounts
                            val rightEdgePull = (pos - lastTabIdxFloat).coerceIn(0f, 0.14f)
                            val rebound = liquidRebound.value * rightAlpha
                            val velocityStretch = (abs(signedDeform) * 0.85f + rightEdgePull * 0.72f)
                                .coerceIn(0f, 0.20f)
                            val rawScaleX = (1f + velocityStretch + rebound).coerceAtLeast(0.88f)
                            // Volume-preserving liquid squash: widens horizontally, thins subtly vertically
                            val rawScaleY = (1f / sqrt(rawScaleX)).coerceIn(0.88f, 1.08f)

                            val dragPivotX = (0.5f + tanh(signedDeform * 3.0f) * 0.14f).coerceIn(0.32f, 0.68f)
                            val edgeBlend = (rightEdgePull / 0.05f).coerceIn(0f, 1f)
                            val pivotX = dragPivotX * (1f - edgeBlend) + 0.90f * edgeBlend
                            transformOrigin = TransformOrigin(pivotX, 0.5f)
                            translationX = targetX
                            scaleX = baseScale * rawScaleX
                            scaleY = baseScale * rawScaleY
                            alpha = rightAlpha
                        }
                )

                // 1c. Crisp continuous glass rim highlight + live gliding light pulse along the curved cradle rim
                CradledTrackRimOverlay(
                    cradleRadius = cradleRadius,
                    shoulderRadius = shoulderRadius,
                    cradleCenterYOffset = cradleCenterYOffset,
                    pulseProgressProvider = {
                        val pos = if (isDragging) liveDragPos else pillPos.value
                        if (pos > 1.005f && pos < 1.995f) pos - 1f else 0f
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // 1d. Tab Items (2 on left, center slot reserved for cradled circle, 2 on right)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalTrackPadding),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    @Composable
                    fun NavTabSlot(index: Int, item: NavItem) {
                        val isSelected = activeVisualIndex == index
                        val isPressed = pressedTabIndex == index && !isDragging

                        val pressScale by animateFloatAsState(
                            targetValue = if (isPressed) 0.93f else 1f,
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = 480f
                            ),
                            label = "nav_press_scale"
                        )

                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.02f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = 0.68f,
                                stiffness = 400f
                            ),
                            label = "nav_icon_scale"
                        )

                        val iconGlowAlpha by animateFloatAsState(
                            targetValue = if (isSelected) 1f else 0f,
                            animationSpec = tween(durationMillis = 200),
                            label = "nav_icon_glow"
                        )

                        val iconTint by animateColorAsState(
                            targetValue = if (isSelected) {
                                Color.White
                            } else {
                                Color(0xFF7B8596)
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "nav_icon_tint"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .minimumInteractiveComponentSize()
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                }
                                .semantics(mergeDescendants = true) {
                                    role = Role.Tab
                                    selected = selectedTab == item.tab
                                    onClick(label = item.label) {
                                        if (currentIsVisible) {
                                            onTabSelected(item.tab)
                                        }
                                        true
                                    }
                                }
                                .testTag("nav_item_${item.tab.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    if (iconGlowAlpha > 0.01f) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .graphicsLayer { alpha = iconGlowAlpha }
                                                .drawWithCache {
                                                    val glowBrush = Brush.radialGradient(
                                                        colors = listOf(
                                                            Color.White.copy(alpha = 0.30f),
                                                            Color(0xFFC8E4FF).copy(alpha = 0.10f),
                                                            Color.Transparent
                                                        ),
                                                        radius = size.minDimension * 0.68f
                                                    )
                                                    onDrawBehind {
                                                        drawCircle(brush = glowBrush)
                                                    }
                                                }
                                        )
                                    }

                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label,
                                        tint = iconTint,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = iconScale
                                                scaleY = iconScale
                                            }
                                    )
                                }

                                AnimatedVisibility(
                                    visible = isSelected,
                                    enter = fadeIn(animationSpec = tween(durationMillis = 160, delayMillis = 20)) +
                                        expandVertically(
                                            animationSpec = spring(
                                                dampingRatio = 0.78f,
                                                stiffness = 460f
                                            ),
                                            expandFrom = Alignment.Top
                                        ),
                                    exit = fadeOut(animationSpec = tween(durationMillis = 100)) +
                                        shrinkVertically(
                                            animationSpec = tween(durationMillis = 120),
                                            shrinkTowards = Alignment.Top
                                        )
                                ) {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            lineHeight = 12.sp,
                                            letterSpacing = 0.1.sp
                                        ),
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Clip
                                    )
                                }
                            }
                        }
                    }

                    NavTabSlot(index = 0, item = items[0])
                    NavTabSlot(index = 1, item = items[1])
                    Spacer(modifier = Modifier.weight(CENTER_SLOT_WEIGHT))
                    NavTabSlot(index = 2, item = items[2])
                    NavTabSlot(index = 3, item = items[3])
                }
            }

            // 2. Floating Center Circular Liquid Glass Action Button ('+' or Add Person on People tab)
            // Nestled inside the smooth curved U-cradle with its exact 60.dp circle structure and larger icon size.
            val isPeopleTab = selectedTab == PaisaTab.PEOPLE
            FrostedGlassFab(
                onClick = onAddActionClick,
                enabled = isBarVisible,
                size = fabSize,
                shape = CircleShape,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .testTag(if (isPeopleTab) "add_person_fab" else "add_transaction_fab")
            ) {
                AnimatedContent(
                    targetState = isPeopleTab,
                    transitionSpec = {
                        (fadeIn(tween(150)) + scaleIn(initialScale = 0.82f, animationSpec = tween(170))) togetherWith
                            (fadeOut(tween(110)) + scaleOut(targetScale = 0.82f, animationSpec = tween(110)))
                    },
                    label = "center_nav_action_icon"
                ) { showAddPerson ->
                    if (showAddPerson) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = "Add Person",
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add Transaction",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
}

private val NavTrackBaseBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0E131C).copy(alpha = 0.56f),
        Color(0xFF070A0F).copy(alpha = 0.64f),
        Color(0xFF05070B).copy(alpha = 0.68f)
    )
)

private val NavTrackRimBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.28f),
        Color.White.copy(alpha = 0.11f),
        Color.White.copy(alpha = 0.18f)
    )
)

@Composable
private fun LiquidGlassTrackSurface(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(NavTrackBaseBrush)
            .drawWithCache {
                val diffusionBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.12f),
                        Color(0xFF94A3B8).copy(alpha = 0.03f),
                        Color.Transparent,
                        Color.White.copy(alpha = 0.05f)
                    )
                )
                val topSheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.42f
                )
                onDrawBehind {
                    drawRect(brush = diffusionBrush)
                    drawRect(brush = topSheenBrush)
                }
            }
    )
}

@Composable
private fun CradledTrackRimOverlay(
    cradleRadius: Dp,
    shoulderRadius: Dp,
    cradleCenterYOffset: Dp,
    pulseProgressProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            val strokePx = 1.dp.toPx()
            val insetPx = strokePx * 0.5f
            val cradleRPx = cradleRadius.toPx()
            val shoulderRPx = shoulderRadius.toPx()
            val cradleCenterYPx = cradleCenterYOffset.toPx()

            val rimPath = buildCradledNavTrackPath(
                width = size.width,
                height = size.height,
                cradleRadiusPx = cradleRPx,
                shoulderRadiusPx = shoulderRPx,
                cradleCenterYPx = cradleCenterYPx,
                insetPx = insetPx
            )
            val cradleCurvePath = buildCradleRimCurvePath(
                width = size.width,
                height = size.height,
                cradleRadiusPx = cradleRPx,
                shoulderRadiusPx = shoulderRPx,
                cradleCenterYPx = cradleCenterYPx,
                wingLeadPx = 10.dp.toPx(),
                insetPx = insetPx
            )
            val curveMeasure = PathMeasure().apply {
                setPath(cradleCurvePath, forceClosed = false)
            }
            val curveLength = curveMeasure.length
            val pulseSegmentPath = Path()

            val rimStroke = Stroke(width = strokePx)
            val pulseOuterStroke = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round)
            val pulseCoreStroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
            val pulseHalfLen = (curveLength * 0.24f).coerceAtLeast(1f)
            val bloomRadius = 18.dp.toPx()

            onDrawBehind {
                drawPath(
                    path = rimPath,
                    brush = NavTrackRimBrush,
                    style = rimStroke
                )

                val pulseP = pulseProgressProvider()
                if (curveLength > 4f && pulseP > 0.005f && pulseP < 0.995f) {
                    val envelope = sin(pulseP * PI).toFloat().coerceIn(0f, 1f)
                    val centerDist = (pulseP * curveLength).coerceIn(0f, curveLength)
                    val segStart = (centerDist - pulseHalfLen).coerceIn(0f, curveLength)
                    val segEnd = (centerDist + pulseHalfLen).coerceIn(0f, curveLength)

                    if (segEnd - segStart > 1f) {
                        val pulsePos = curveMeasure.getPosition(centerDist)
                        pulseSegmentPath.reset()
                        curveMeasure.getSegment(segStart, segEnd, pulseSegmentPath, true)

                        val haloBrush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFFC8E4FF).copy(alpha = 0.44f * envelope),
                                Color.White.copy(alpha = 0.16f * envelope),
                                Color.Transparent
                            ),
                            center = pulsePos,
                            radius = pulseHalfLen
                        )
                        val coreBrush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f * envelope),
                                Color(0xFFD8ECFF).copy(alpha = 0.42f * envelope),
                                Color.Transparent
                            ),
                            center = pulsePos,
                            radius = pulseHalfLen
                        )
                        val localBloomBrush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.22f * envelope),
                                Color(0xFFC8E4FF).copy(alpha = 0.10f * envelope),
                                Color.Transparent
                            ),
                            center = pulsePos,
                            radius = bloomRadius
                        )

                        drawCircle(
                            brush = localBloomBrush,
                            radius = bloomRadius,
                            center = pulsePos
                        )
                        drawPath(
                            path = pulseSegmentPath,
                            brush = haloBrush,
                            style = pulseOuterStroke
                        )
                        drawPath(
                            path = pulseSegmentPath,
                            brush = coreBrush,
                            style = pulseCoreStroke
                        )
                    }
                }
            }
        }
    )
}

@Composable
private fun LiquidGlassLens(
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    specularShiftProvider: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val lensShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }

    // Outer optical rim: luminous silver-white along top and bottom domes, delicate along flanks
    val rimBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.84f),
                Color(0xFFD8ECFF).copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.22f),
                Color(0xFFD0E6FF).copy(alpha = 0.32f),
                Color.White.copy(alpha = 0.78f)
            )
        )
    }

    // Glossy translucent glass core matching the reference lens (fixed cache: zero per-frame allocations)
    val coreBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A212C).copy(alpha = 0.54f),
                Color(0xFF070A0F).copy(alpha = 0.62f),
                Color(0xFF05070B).copy(alpha = 0.66f),
                Color(0xFF161D28).copy(alpha = 0.56f)
            )
        )
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(
                elevation = 8.dp,
                shape = lensShape,
                ambientColor = Color.Black.copy(alpha = 0.60f),
                spotColor = Color.Black.copy(alpha = 0.75f)
            )
            .clip(lensShape)
            .background(coreBrush, lensShape)
            .border(BorderStroke(1.15.dp, rimBrush), lensShape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cr = cornerRadius.toPx()
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val center = Offset(w * 0.5f, h * 0.5f)
                val domeRadius = h * 0.52f
                val cavityRadius = minOf(w, h) * 0.50f

                val topDomeBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.62f),
                        0.42f to Color(0xFFD6EAFF).copy(alpha = 0.26f),
                        0.76f to Color(0xFFD6EAFF).copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDomeBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.56f),
                        0.42f to Color(0xFFC8E2FF).copy(alpha = 0.24f),
                        0.76f to Color(0xFFC8E2FF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val leftEdgeBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    startX = 0f,
                    endX = w * 0.18f
                )
                val rightEdgeBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.16f)
                    ),
                    startX = w * 0.82f,
                    endX = w
                )
                val cavityBrush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF04060A).copy(alpha = 0.44f),
                        Color(0xFF06090F).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = cavityRadius
                )
                val topCrescentBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.46f),
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.19f
                )
                val bottomBounceBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = 0.36f)
                    ),
                    startY = h * 0.81f,
                    endY = h
                )
                val contourBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.35f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.30f)
                    )
                )
                val dp1 = 1.dp.toPx()
                val dp08 = 0.8.dp.toPx()
                val dp2 = 2.dp.toPx()
                val dp4 = 4.dp.toPx()
                val cornerObj = CornerRadius(cr, cr)
                val innerCorner = CornerRadius((cr - dp2).coerceAtLeast(0f))
                val contourStroke = Stroke(width = dp1)

                onDrawBehind {
                    drawScale(scaleX = 1.45f, scaleY = 0.55f, pivot = topPivot) {
                        drawCircle(brush = topDomeBrush, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 1.45f, scaleY = 0.55f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDomeBrush, radius = domeRadius, center = bottomPivot)
                    }
                    drawRect(brush = leftEdgeBrush)
                    drawRect(brush = rightEdgeBrush)
                    drawCircle(brush = cavityBrush, radius = cavityRadius, center = center)
                    drawRoundRect(
                        brush = topCrescentBrush,
                        topLeft = Offset(dp1, dp08),
                        size = Size((w - dp2).coerceAtLeast(0f), h * 0.22f),
                        cornerRadius = cornerObj
                    )
                    drawRoundRect(
                        brush = bottomBounceBrush,
                        topLeft = Offset(dp1, h * 0.78f),
                        size = Size((w - dp2).coerceAtLeast(0f), h * 0.21f),
                        cornerRadius = cornerObj
                    )
                    drawRoundRect(
                        brush = contourBrush,
                        topLeft = Offset(dp2, dp2),
                        size = Size((w - dp4).coerceAtLeast(0f), (h - dp4).coerceAtLeast(0f)),
                        cornerRadius = innerCorner,
                        style = contourStroke
                    )
                }
            }
    ) {
        // GPU-only velocity-reactive liquid specular sheen that sweeps smoothly across the glass dome
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val shift = specularShiftProvider().coerceIn(-1f, 1f)
                    translationX = shift * size.width * 0.34f
                    alpha = (abs(shift) * 0.65f).coerceIn(0f, 0.55f)
                }
                .drawWithCache {
                    val glintBrush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to Color.White.copy(alpha = 0.42f),
                            0.45f to Color(0xFFD8ECFF).copy(alpha = 0.18f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.32f),
                        radius = size.height * 0.85f
                    )
                    onDrawBehind {
                        drawRect(brush = glintBrush)
                    }
                }
        )
    }
}

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.People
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.PaisaTab
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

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

@Composable
fun PaisaBottomNav(
    selectedTab: PaisaTab,
    onTabSelected: (PaisaTab) -> Unit,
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

    // Dual-spring coupled edges create natural liquid stretch & morphing on taps and smooth scrubbing
    val leftEdge = remember { Animatable(selectedIndex.toFloat()) }
    val rightEdge = remember { Animatable(selectedIndex.toFloat()) }

    val currentSelectedIndex by rememberUpdatedState(selectedIndex)
    val currentOnTabSelected by rememberUpdatedState(onTabSelected)
    val currentHaptic by rememberUpdatedState(haptic)

    LaunchedEffect(selectedIndex) {
        if (isDragging) return@LaunchedEffect

        val target = selectedIndex.toFloat()
        val movingRight = selectedIndex >= previousIndex
        previousIndex = selectedIndex
        dragHoveredIndex = selectedIndex

        val leadSpec = spring<Float>(
            dampingRatio = 0.72f,
            stiffness = 430f
        )
        val trailSpec = spring<Float>(
            dampingRatio = 0.78f,
            stiffness = 240f
        )

        if (movingRight) {
            launch { rightEdge.animateTo(target, animationSpec = leadSpec) }
            launch { leftEdge.animateTo(target, animationSpec = trailSpec) }
        } else {
            launch { leftEdge.animateTo(target, animationSpec = leadSpec) }
            launch { rightEdge.animateTo(target, animationSpec = trailSpec) }
        }
    }

    // Live active tab index responds immediately while sliding the glass pill across the track
    val activeVisualIndex = if (isDragging) dragHoveredIndex else selectedIndex

    // Subtle Apple Liquid Glass swell / lift when holding or sliding the pill
    val liftAmount by animateFloatAsState(
        targetValue = if (isDragging || isHoldingLens) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = 420f
        ),
        label = "liquid_lens_lift"
    )

    val backgroundColor = MaterialTheme.colorScheme.background
    val trackHeight = 58.dp
    val totalBarHeight = 62.dp
    val trackShape = CircleShape

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                val vignetteBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        backgroundColor.copy(alpha = 0.26f),
                        backgroundColor.copy(alpha = 0.56f)
                    ),
                    startY = 0f,
                    endY = size.height
                )
                onDrawBehind {
                    drawRect(brush = vignetteBrush)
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
                .height(totalBarHeight),
            contentAlignment = Alignment.Center
        ) {
            val containerWidth = maxWidth
            val horizontalTrackPadding = 5.dp
            val slotsWidth = (containerWidth - horizontalTrackPadding * 2).coerceAtLeast(1.dp)
            val slotWidth = slotsWidth / items.size

            val paddingPx by rememberUpdatedState(with(density) { horizontalTrackPadding.toPx() })
            val slotWidthPx by rememberUpdatedState(with(density) { slotWidth.toPx().coerceAtLeast(1f) })
            val dragThresholdPx by rememberUpdatedState(with(density) { 5.dp.toPx() })

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(items.size) {
                        val lastTabIndex = items.lastIndex

                        fun xToContinuousIndex(x: Float): Float {
                            val raw = ((x - paddingPx) / slotWidthPx) - 0.5f
                            return applyRubberBand(raw, 0f, lastTabIndex.toFloat())
                        }

                        fun xToDiscreteIndex(x: Float): Int {
                            return (((x - paddingPx) / slotWidthPx).toInt()).coerceIn(0, lastTabIndex)
                        }

                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downIndex = xToDiscreteIndex(down.position.x)
                            pressedTabIndex = downIndex

                            var didDrag = false
                            var lastX = down.position.x
                            var smoothedVel = 0f
                            var hovered = currentSelectedIndex

                            // If pressing & holding on the active pill, gently lift it after 110ms
                            val holdJob: Job = coroutineScope.launch {
                                delay(110L)
                                if (!didDrag && downIndex == currentSelectedIndex) {
                                    isHoldingLens = true
                                    currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }

                            var snapJob: Job? = null

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                        ?: event.changes.firstOrNull()
                                        ?: break

                                    if (!change.pressed) {
                                        // Finger lifted
                                        if (didDrag) {
                                            change.consume()
                                        }
                                        break
                                    }

                                    val totalDx = change.position.x - down.position.x
                                    val stepDx = change.position.x - lastX
                                    lastX = change.position.x

                                    if (!didDrag && (abs(totalDx) > dragThresholdPx || isHoldingLens)) {
                                        if (abs(totalDx) > dragThresholdPx) {
                                            didDrag = true
                                            isDragging = true
                                            isHoldingLens = true
                                            holdJob.cancel()
                                            pressedTabIndex = -1
                                            hovered = xToContinuousIndex(change.position.x)
                                                .roundToInt()
                                                .coerceIn(0, lastTabIndex)
                                            dragHoveredIndex = hovered
                                        }
                                    }

                                    if (didDrag) {
                                        change.consume()

                                        val targetFloat = xToContinuousIndex(change.position.x)
                                        val deltaSlots = stepDx / slotWidthPx
                                        smoothedVel = smoothedVel * 0.62f + deltaSlots * 1.85f
                                        val stretch = smoothedVel.coerceIn(-0.46f, 0.46f)

                                        val targetLeft: Float
                                        val targetRight: Float
                                        if (stretch >= 0f) {
                                            targetRight = targetFloat + stretch * 0.34f
                                            targetLeft = targetFloat - stretch * 0.66f
                                        } else {
                                            targetLeft = targetFloat + stretch * 0.34f
                                            targetRight = targetFloat - stretch * 0.66f
                                        }

                                        snapJob?.cancel()
                                        snapJob = coroutineScope.launch {
                                            leftEdge.snapTo(targetLeft)
                                            rightEdge.snapTo(targetRight)
                                            delay(50L)
                                            val relaxSpec = spring<Float>(
                                                dampingRatio = 0.76f,
                                                stiffness = 340f
                                            )
                                            launch { leftEdge.animateTo(targetFloat, relaxSpec) }
                                            launch { rightEdge.animateTo(targetFloat, relaxSpec) }
                                        }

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
                                snapJob?.cancel()
                                pressedTabIndex = -1

                                if (didDrag) {
                                    val finalIndex = hovered.coerceIn(0, lastTabIndex)
                                    previousIndex = finalIndex
                                    isDragging = false
                                    isHoldingLens = false

                                    // Settle smoothly onto the target slot with natural spring physics
                                    coroutineScope.launch {
                                        val settleSpec = spring<Float>(
                                            dampingRatio = 0.68f,
                                            stiffness = 380f
                                        )
                                        launch { leftEdge.animateTo(finalIndex.toFloat(), settleSpec) }
                                        launch { rightEdge.animateTo(finalIndex.toFloat(), settleSpec) }
                                    }

                                    if (finalIndex != currentSelectedIndex) {
                                        currentOnTabSelected(items[finalIndex].tab)
                                    }
                                } else {
                                    isHoldingLens = false
                                    // Regular tap
                                    if (downIndex != currentSelectedIndex) {
                                        currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        currentOnTabSelected(items[downIndex].tab)
                                    }
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // 1. Translucent Frosted Obsidian Pill Track
                LiquidGlassTrack(
                    shape = trackShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(trackHeight)
                        .align(Alignment.Center)
                )

                // 2. Single Shared Animated Apple-style Liquid Glass Optical Lens Indicator
                // Keeps the exact same compact size at rest and while dragging, with smooth spring glide and glass sheen.
                val minEdge = minOf(leftEdge.value, rightEdge.value)
                val maxEdge = maxOf(leftEdge.value, rightEdge.value)
                val stretchFactor = abs(rightEdge.value - leftEdge.value).coerceIn(0f, 1.8f)

                val horizontalInset = 2.5.dp
                val rawLeft = horizontalTrackPadding + slotWidth * minEdge + horizontalInset
                val rawRight = horizontalTrackPadding + slotWidth * (maxEdge + 1f) - horizontalInset
                val minLensWidth = (slotWidth - horizontalInset * 2).coerceAtLeast(52.dp)
                val clampedLeft = rawLeft.coerceIn(
                    horizontalTrackPadding + horizontalInset,
                    (containerWidth - horizontalTrackPadding - horizontalInset - minLensWidth).coerceAtLeast(0.dp)
                )
                val clampedRight = rawRight.coerceIn(
                    clampedLeft + minLensWidth,
                    (containerWidth - horizontalTrackPadding - horizontalInset).coerceAtLeast(clampedLeft + minLensWidth)
                )
                val lensWidth = (clampedRight - clampedLeft).coerceAtLeast(minLensWidth)

                val lensHeight = 48.dp
                val lensCornerRadius = 24.dp

                LiquidGlassLens(
                    width = lensWidth,
                    height = lensHeight,
                    cornerRadius = lensCornerRadius,
                    stretchFactor = stretchFactor,
                    liftAmount = liftAmount,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = clampedLeft)
                )

                // 3. Tab Items sitting seamlessly inside the shared interactive glass stage
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = horizontalTrackPadding),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { index, item ->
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
                                        onTabSelected(item.tab)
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
        Color.White.copy(alpha = 0.26f),
        Color.White.copy(alpha = 0.10f),
        Color.White.copy(alpha = 0.16f)
    )
)

@Composable
private fun LiquidGlassTrack(
    shape: RoundedCornerShape,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 14.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.78f)
            )
            .clip(shape)
            .background(NavTrackBaseBrush, shape)
            .border(BorderStroke(1.dp, NavTrackRimBrush), shape)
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
private fun LiquidGlassLens(
    width: Dp,
    height: Dp,
    cornerRadius: Dp,
    stretchFactor: Float,
    liftAmount: Float,
    modifier: Modifier = Modifier
) {
    val lensShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val motionSheenBoost = (stretchFactor * 0.08f + liftAmount * 0.08f).coerceAtMost(0.16f)

    // Outer optical rim: luminous silver-white along top and bottom domes, delicate along flanks
    val rimBrush = remember(motionSheenBoost, liftAmount) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.78f + motionSheenBoost).coerceAtMost(0.95f)),
                Color(0xFFD8ECFF).copy(alpha = 0.26f + liftAmount * 0.08f),
                Color.White.copy(alpha = 0.20f + liftAmount * 0.06f),
                Color(0xFFD0E6FF).copy(alpha = 0.30f + liftAmount * 0.08f),
                Color.White.copy(alpha = (0.72f + motionSheenBoost).coerceAtMost(0.92f))
            )
        )
    }

    // Glossy translucent glass core matching the reference lens (more transparent so content softly shows through)
    val coreAlphaOffset = liftAmount * 0.06f
    val coreBrush = remember(coreAlphaOffset) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A212C).copy(alpha = (0.56f - coreAlphaOffset).coerceAtLeast(0.46f)),
                Color(0xFF070A0F).copy(alpha = (0.64f - coreAlphaOffset).coerceAtLeast(0.54f)),
                Color(0xFF05070B).copy(alpha = (0.68f - coreAlphaOffset).coerceAtLeast(0.58f)),
                Color(0xFF161D28).copy(alpha = (0.58f - coreAlphaOffset).coerceAtLeast(0.48f))
            )
        )
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .shadow(
                elevation = 6.dp + (12.dp * liftAmount),
                shape = lensShape,
                ambientColor = Color.Black.copy(alpha = 0.60f),
                spotColor = Color.Black.copy(alpha = 0.75f)
            )
            .clip(lensShape)
            .background(coreBrush, lensShape)
            .border(BorderStroke(1.1.dp + (0.35.dp * liftAmount), rimBrush), lensShape)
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
                        0.0f to Color.White.copy(alpha = (0.58f + motionSheenBoost).coerceAtMost(0.80f)),
                        0.42f to Color(0xFFD6EAFF).copy(alpha = 0.24f + liftAmount * 0.05f),
                        0.76f to Color(0xFFD6EAFF).copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDomeBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.52f + motionSheenBoost).coerceAtMost(0.74f)),
                        0.42f to Color(0xFFC8E2FF).copy(alpha = 0.22f + liftAmount * 0.05f),
                        0.76f to Color(0xFFC8E2FF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val leftEdgeBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f + motionSheenBoost * 0.4f),
                        Color.Transparent
                    ),
                    startX = 0f,
                    endX = w * 0.18f
                )
                val rightEdgeBrush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.14f + motionSheenBoost * 0.4f)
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
                        Color.White.copy(alpha = (0.42f + liftAmount * 0.12f).coerceAtMost(0.60f)),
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
                        Color.White.copy(alpha = (0.34f + liftAmount * 0.10f).coerceAtMost(0.50f))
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
    )
}

package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

private val FilterChipShape = RoundedCornerShape(14.dp)
private val FilterChipIdleBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
private val IconPillCoreBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A212C).copy(alpha = 0.62f),
        Color(0xFF070A0F).copy(alpha = 0.70f),
        Color(0xFF161D28).copy(alpha = 0.64f)
    )
)
private val SegTrackBgBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0E131D).copy(alpha = 0.76f),
        Color(0xFF090D14).copy(alpha = 0.84f)
    )
)
private val SegTrackRimBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.16f),
        Color.White.copy(alpha = 0.06f),
        Color.White.copy(alpha = 0.10f)
    )
)

/**
 * Zero-lag Apple-style Liquid Glass Pill Button:
 * - Caches all gradient brushes inside drawWithCache for smooth 120Hz scrolling.
 * - Includes built-in haptic feedback on tap (respecting Settings -> Haptic Feedback).
 */
@Composable
fun LiquidGlassActionPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tintColor: Color? = null,
    contentColor: Color = Color.White,
    cornerRadius: Dp = 18.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 460f),
        label = "lg_pill_scale"
    )
    val pressLift by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 440f),
        label = "lg_pill_lift"
    )

    val sheenBoost = pressLift * 0.12f
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val tint = tintColor ?: Color(0xFFD6EAFF)
    val hasCustomTint = tintColor != null

    val coreBrush = remember(tintColor) {
        val topBase = if (hasCustomTint) {
            tint.copy(alpha = 0.24f).compositeOver(Color(0xFF151C27)).copy(alpha = 0.72f)
        } else {
            Color(0xFF1A212C).copy(alpha = 0.58f)
        }
        val midBase = if (hasCustomTint) {
            tint.copy(alpha = 0.16f).compositeOver(Color(0xFF080C12)).copy(alpha = 0.78f)
        } else {
            Color(0xFF070A0F).copy(alpha = 0.66f)
        }
        val bottomBase = if (hasCustomTint) {
            tint.copy(alpha = 0.22f).compositeOver(Color(0xFF111824)).copy(alpha = 0.74f)
        } else {
            Color(0xFF161D28).copy(alpha = 0.60f)
        }
        Brush.verticalGradient(colors = listOf(topBase, midBase, bottomBase))
    }

    val rimBrush = remember(tintColor, sheenBoost, pressLift) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.76f + sheenBoost).coerceAtMost(0.94f)),
                tint.copy(alpha = if (hasCustomTint) 0.44f + pressLift * 0.10f else 0.26f + pressLift * 0.08f),
                Color.White.copy(alpha = 0.18f + pressLift * 0.06f),
                tint.copy(alpha = if (hasCustomTint) 0.42f + pressLift * 0.10f else 0.28f + pressLift * 0.08f),
                Color.White.copy(alpha = (0.70f + sheenBoost).coerceAtMost(0.90f))
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 10.dp + (2.dp * pressLift),
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.60f),
                spotColor = Color.Black.copy(alpha = 0.75f)
            )
            .clip(shape)
            .background(coreBrush, shape)
            .border(BorderStroke(1.2.dp, rimBrush), shape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cr = cornerRadius.toPx().coerceAtMost(h / 2f)
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val domeRadius = (h * 0.56f).coerceAtLeast(1f)

                val topDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.54f + sheenBoost).coerceAtMost(0.76f)),
                        0.44f to tint.copy(alpha = if (hasCustomTint) 0.30f else 0.22f),
                        0.78f to tint.copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.46f + sheenBoost).coerceAtMost(0.68f)),
                        0.44f to tint.copy(alpha = if (hasCustomTint) 0.28f else 0.20f),
                        0.78f to tint.copy(alpha = 0.04f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val topCrescent = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.38f + sheenBoost).coerceAtMost(0.56f)),
                        Color.White.copy(alpha = 0.07f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.26f
                )
                val contour = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.28f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.24f)
                    )
                )
                val dp1 = 1.dp.toPx()
                val dp08 = 0.8.dp.toPx()
                val dp15 = 1.5.dp.toPx()
                val dp2 = 2.dp.toPx()
                val dp3 = 3.dp.toPx()
                val cornerObj = CornerRadius(cr, cr)
                val innerCorner = CornerRadius((cr - dp15).coerceAtLeast(0f))
                val contourStroke = Stroke(width = 0.9.dp.toPx())

                onDrawBehind {
                    drawScale(scaleX = 2.0f, scaleY = 0.56f, pivot = topPivot) {
                        drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 2.0f, scaleY = 0.56f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                    }
                    drawRoundRect(
                        brush = topCrescent,
                        topLeft = Offset(dp1, dp08),
                        size = Size((w - dp2).coerceAtLeast(0f), h * 0.28f),
                        cornerRadius = cornerObj
                    )
                    drawRoundRect(
                        brush = contour,
                        topLeft = Offset(dp15, dp15),
                        size = Size((w - dp3).coerceAtLeast(0f), (h - dp3).coerceAtLeast(0f)),
                        cornerRadius = innerCorner,
                        style = contourStroke
                    )
                }
            }
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        }
                    )
                } else {
                    Modifier
                }
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(
                value = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .padding(contentPadding),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

/**
 * Compact circular Liquid Glass Icon Button (e.g. Calendar popup prev/next month steppers).
 */
@Composable
fun LiquidGlassIconPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 34.dp,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.89f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
        label = "lg_icon_scale"
    )
    val pressLift by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 440f),
        label = "lg_icon_lift"
    )
    val sheenBoost = pressLift * 0.14f

    val rimBrush = remember(sheenBoost) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.76f + sheenBoost).coerceAtMost(0.94f)),
                Color(0xFFD8ECFF).copy(alpha = 0.24f),
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = (0.68f + sheenBoost).coerceAtMost(0.88f))
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.70f)
            )
            .clip(shape)
            .background(IconPillCoreBrush, shape)
            .border(BorderStroke(1.1.dp, rimBrush), shape)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val domeRadius = (h * 0.55f).coerceAtLeast(1f)
                val topDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.56f + sheenBoost).coerceAtMost(0.78f)),
                        0.45f to Color(0xFFD6EAFF).copy(alpha = 0.22f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.48f + sheenBoost).coerceAtMost(0.70f)),
                        0.45f to Color(0xFFC8E2FF).copy(alpha = 0.20f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                onDrawBehind {
                    drawScale(scaleX = 1.35f, scaleY = 0.58f, pivot = topPivot) {
                        drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 1.35f, scaleY = 0.58f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                    }
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

/**
 * Overview Filter Chip that smoothly morphs into a translucent Liquid Glass highlight
 * with spring scale & caustic sheen when selected, while staying zero-allocation flat Midnight Slate when idle.
 */
@Composable
fun LiquidGlassFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = Color(0xFF38BDF8),
    idleBgColor: Color = Color(0xFF131923),
    content: @Composable RowScope.() -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val glassAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(durationMillis = 220),
        label = "lg_chip_alpha"
    )
    val chipScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            selected -> 1.02f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 440f),
        label = "lg_chip_scale"
    )

    val isGlassVisible = glassAlpha > 0.01f
    val selectedBgBrush = remember(accentColor, isGlassVisible) {
        if (!isGlassVisible) null
        else Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.24f).compositeOver(Color(0xFF17202E)).copy(alpha = 0.80f),
                accentColor.copy(alpha = 0.14f).compositeOver(Color(0xFF0A0E16)).copy(alpha = 0.86f),
                accentColor.copy(alpha = 0.20f).compositeOver(Color(0xFF121A26)).copy(alpha = 0.82f)
            )
        )
    }
    val selectedRimBrush = remember(accentColor, glassAlpha) {
        if (!isGlassVisible) null
        else Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.72f * glassAlpha),
                accentColor.copy(alpha = 0.52f * glassAlpha),
                Color.White.copy(alpha = 0.20f * glassAlpha),
                Color.White.copy(alpha = 0.58f * glassAlpha)
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .graphicsLayer {
                scaleX = chipScale
                scaleY = chipScale
            }
            .clip(FilterChipShape)
            .background(idleBgColor, FilterChipShape)
            .then(
                if (isGlassVisible && selectedBgBrush != null && selectedRimBrush != null) {
                    Modifier
                        .background(selectedBgBrush, FilterChipShape, alpha = glassAlpha)
                        .border(BorderStroke(1.2.dp, selectedRimBrush), FilterChipShape)
                } else {
                    Modifier.border(FilterChipIdleBorder, FilterChipShape)
                }
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Tab,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        if (isGlassVisible) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = glassAlpha }
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val cr = 14.dp.toPx().coerceAtMost(h / 2f)
                        val topPivot = Offset(w * 0.5f, 0f)
                        val bottomPivot = Offset(w * 0.5f, h)
                        val domeRadius = (h * 0.56f).coerceAtLeast(1f)
                        val topDome = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.48f),
                                0.45f to accentColor.copy(alpha = 0.26f),
                                1.0f to Color.Transparent
                            ),
                            center = topPivot,
                            radius = domeRadius
                        )
                        val bottomDome = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = 0.36f),
                                0.45f to accentColor.copy(alpha = 0.20f),
                                1.0f to Color.Transparent
                            ),
                            center = bottomPivot,
                            radius = domeRadius
                        )
                        val topSheen = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.32f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = h * 0.28f
                        )
                        val dp1 = 1.dp.toPx()
                        val dp08 = 0.8.dp.toPx()
                        val dp2 = 2.dp.toPx()
                        val cornerObj = CornerRadius(cr, cr)

                        onDrawBehind {
                            drawScale(scaleX = 1.9f, scaleY = 0.55f, pivot = topPivot) {
                                drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                            }
                            drawScale(scaleX = 1.9f, scaleY = 0.55f, pivot = bottomPivot) {
                                drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                            }
                            drawRoundRect(
                                brush = topSheen,
                                topLeft = Offset(dp1, dp08),
                                size = Size((w - dp2).coerceAtLeast(0f), h * 0.28f),
                                cornerRadius = cornerObj
                            )
                        }
                    }
            )
        }

        Row(
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

data class LiquidGlassSegmentItem(
    val label: String,
    val tintColor: Color = Color(0xFF38BDF8),
    val icon: ImageVector? = null,
    val testTag: String? = null
)

/**
 * Shared Sliding Liquid Glass Segmented Control:
 * - Translucent dark obsidian track + single shared spring-animated stretching/morphing glass lens
 * - Supports both tapping and hold-and-slide scrubbing with haptic ticks
 * - Uses drawWithCache & graphicsLayer for butter-smooth scrolling across People, Analytics, and Settings
 */
@Composable
fun LiquidGlassSegmentedControl(
    items: List<LiquidGlassSegmentItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 44.dp,
    cornerRadius: Dp = 16.dp
) {
    if (items.isEmpty()) return

    val safeSelected = selectedIndex.coerceIn(0, items.lastIndex)
    var previousIndex by remember { mutableIntStateOf(safeSelected) }
    var isDragging by remember { mutableStateOf(false) }
    var dragHoveredIndex by remember { mutableIntStateOf(safeSelected) }

    val leftEdge = remember { Animatable(safeSelected.toFloat()) }
    val rightEdge = remember { Animatable(safeSelected.toFloat()) }

    val coroutineScope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val currentSelected by rememberUpdatedState(safeSelected)
    val currentOnSelect by rememberUpdatedState(onSelect)

    LaunchedEffect(safeSelected) {
        if (isDragging) return@LaunchedEffect

        val target = safeSelected.toFloat()
        val movingRight = safeSelected >= previousIndex
        previousIndex = safeSelected
        dragHoveredIndex = safeSelected

        val leadSpec = spring<Float>(dampingRatio = 0.72f, stiffness = 460f)
        val trailSpec = spring<Float>(dampingRatio = 0.78f, stiffness = 260f)

        if (movingRight) {
            launch { rightEdge.animateTo(target, leadSpec) }
            launch { leftEdge.animateTo(target, trailSpec) }
        } else {
            launch { leftEdge.animateTo(target, leadSpec) }
            launch { rightEdge.animateTo(target, trailSpec) }
        }
    }

    val activeVisualIndex = if (isDragging) dragHoveredIndex else safeSelected
    val activeTint by animateColorAsState(
        targetValue = items[activeVisualIndex.coerceIn(0, items.lastIndex)].tintColor,
        animationSpec = tween(durationMillis = 220),
        label = "lg_seg_tint"
    )
    val liftAmount by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 440f),
        label = "lg_seg_lift"
    )

    val trackShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val trackPadding = 3.dp

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(trackShape)
            .background(SegTrackBgBrush, trackShape)
            .border(BorderStroke(1.dp, SegTrackRimBrush), trackShape)
    ) {
        val totalWidth = maxWidth
        val innerWidth = (totalWidth - trackPadding * 2).coerceAtLeast(1.dp)
        val slotWidth = innerWidth / items.size

        val paddingPx by rememberUpdatedState(with(density) { trackPadding.toPx() })
        val slotWidthPx by rememberUpdatedState(with(density) { slotWidth.toPx().coerceAtLeast(1f) })
        val dragSlopPx by rememberUpdatedState(with(density) { 5.dp.toPx() })

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(items.size) {
                    val lastIdx = items.lastIndex

                    fun xToContinuous(x: Float): Float {
                        val raw = ((x - paddingPx) / slotWidthPx) - 0.5f
                        return when {
                            raw < 0f -> (raw * 0.22f).coerceAtLeast(-0.10f)
                            raw > lastIdx.toFloat() -> (lastIdx + (raw - lastIdx) * 0.22f).coerceAtMost(lastIdx + 0.10f)
                            else -> raw
                        }
                    }

                    fun xToDiscrete(x: Float): Int =
                        (((x - paddingPx) / slotWidthPx).toInt()).coerceIn(0, lastIdx)

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downIdx = xToDiscrete(down.position.x)
                        var didDrag = false
                        var lastX = down.position.x
                        var smoothedVel = 0f
                        var hovered = currentSelected
                        var snapJob: Job? = null

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                    ?: break

                                if (!change.pressed) {
                                    if (didDrag) change.consume()
                                    break
                                }

                                val totalDx = change.position.x - down.position.x
                                val stepDx = change.position.x - lastX
                                lastX = change.position.x

                                if (!didDrag && abs(totalDx) > dragSlopPx) {
                                    didDrag = true
                                    isDragging = true
                                    hovered = xToContinuous(change.position.x).roundToInt().coerceIn(0, lastIdx)
                                    dragHoveredIndex = hovered
                                }

                                if (didDrag) {
                                    change.consume()
                                    val targetFloat = xToContinuous(change.position.x)
                                    val deltaSlots = stepDx / slotWidthPx
                                    smoothedVel = smoothedVel * 0.60f + deltaSlots * 1.65f
                                    val stretch = smoothedVel.coerceIn(-0.40f, 0.40f)

                                    val tLeft: Float
                                    val tRight: Float
                                    if (stretch >= 0f) {
                                        tRight = targetFloat + stretch * 0.35f
                                        tLeft = targetFloat - stretch * 0.65f
                                    } else {
                                        tLeft = targetFloat + stretch * 0.35f
                                        tRight = targetFloat - stretch * 0.65f
                                    }

                                    snapJob?.cancel()
                                    snapJob = coroutineScope.launch {
                                        leftEdge.snapTo(tLeft)
                                        rightEdge.snapTo(tRight)
                                        delay(45L)
                                        val relax = spring<Float>(dampingRatio = 0.76f, stiffness = 360f)
                                        launch { leftEdge.animateTo(targetFloat, relax) }
                                        launch { rightEdge.animateTo(targetFloat, relax) }
                                    }

                                    val newHover = targetFloat.roundToInt().coerceIn(0, lastIdx)
                                    if (newHover != hovered) {
                                        hovered = newHover
                                        dragHoveredIndex = newHover
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        } finally {
                            snapJob?.cancel()
                            if (didDrag) {
                                val finalIdx = hovered.coerceIn(0, lastIdx)
                                previousIndex = finalIdx
                                isDragging = false
                                coroutineScope.launch {
                                    val settle = spring<Float>(dampingRatio = 0.70f, stiffness = 400f)
                                    launch { leftEdge.animateTo(finalIdx.toFloat(), settle) }
                                    launch { rightEdge.animateTo(finalIdx.toFloat(), settle) }
                                }
                                if (finalIdx != currentSelected) {
                                    currentOnSelect(finalIdx)
                                }
                            } else if (downIdx != currentSelected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                currentOnSelect(downIdx)
                            }
                        }
                    }
                }
        ) {
            // Sliding Shared Liquid Glass Lens Indicator
            val minEdge = minOf(leftEdge.value, rightEdge.value)
            val maxEdge = maxOf(leftEdge.value, rightEdge.value)
            val stretchFactor = abs(rightEdge.value - leftEdge.value).coerceIn(0f, 1.6f)

            val rawLeft = trackPadding + slotWidth * minEdge
            val rawRight = trackPadding + slotWidth * (maxEdge + 1f)
            val clampedLeft = rawLeft.coerceIn(trackPadding, (totalWidth - trackPadding - slotWidth * 0.85f).coerceAtLeast(trackPadding))
            val clampedRight = rawRight.coerceIn(clampedLeft + slotWidth * 0.85f, totalWidth - trackPadding)
            val lensWidth = (clampedRight - clampedLeft).coerceAtLeast(slotWidth * 0.85f)
            val lensCorner = (cornerRadius - 3.dp).coerceAtLeast(10.dp)
            val lensShape = remember(lensCorner) { RoundedCornerShape(lensCorner) }

            val sheenBoost = (stretchFactor * 0.08f + liftAmount * 0.08f).coerceAtMost(0.15f)
            val lensCoreBrush = remember(activeTint) {
                Brush.verticalGradient(
                    colors = listOf(
                        activeTint.copy(alpha = 0.28f).compositeOver(Color(0xFF17202E)).copy(alpha = 0.78f),
                        activeTint.copy(alpha = 0.16f).compositeOver(Color(0xFF0A0E16)).copy(alpha = 0.86f),
                        activeTint.copy(alpha = 0.24f).compositeOver(Color(0xFF121A26)).copy(alpha = 0.80f)
                    )
                )
            }
            val lensRimBrush = remember(activeTint, sheenBoost) {
                Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.76f + sheenBoost).coerceAtMost(0.92f)),
                        activeTint.copy(alpha = 0.52f),
                        Color.White.copy(alpha = 0.20f),
                        activeTint.copy(alpha = 0.45f),
                        Color.White.copy(alpha = (0.68f + sheenBoost).coerceAtMost(0.88f))
                    )
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = clampedLeft)
                    .width(lensWidth)
                    .height(height - trackPadding * 2)
                    .shadow(
                        elevation = 8.dp,
                        shape = lensShape,
                        ambientColor = Color.Black.copy(alpha = 0.55f),
                        spotColor = Color.Black.copy(alpha = 0.68f)
                    )
                    .clip(lensShape)
                    .background(lensCoreBrush, lensShape)
                    .border(BorderStroke(1.15.dp, lensRimBrush), lensShape)
                    .drawWithCache {
                        val w = size.width
                        val h = size.height
                        val cr = lensCorner.toPx().coerceAtMost(h / 2f)
                        val topPivot = Offset(w * 0.5f, 0f)
                        val bottomPivot = Offset(w * 0.5f, h)
                        val domeRadius = (h * 0.58f).coerceAtLeast(1f)
                        val topDome = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = (0.50f + sheenBoost).coerceAtMost(0.72f)),
                                0.46f to activeTint.copy(alpha = 0.28f),
                                1.0f to Color.Transparent
                            ),
                            center = topPivot,
                            radius = domeRadius
                        )
                        val bottomDome = Brush.radialGradient(
                            colorStops = arrayOf(
                                0.0f to Color.White.copy(alpha = (0.40f + sheenBoost).coerceAtMost(0.62f)),
                                0.46f to activeTint.copy(alpha = 0.22f),
                                1.0f to Color.Transparent
                            ),
                            center = bottomPivot,
                            radius = domeRadius
                        )
                        val topSheen = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = (0.34f + sheenBoost).coerceAtMost(0.52f)),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = h * 0.28f
                        )
                        val dp1 = 1.dp.toPx()
                        val dp08 = 0.8.dp.toPx()
                        val dp2 = 2.dp.toPx()
                        val cornerObj = CornerRadius(cr, cr)

                        onDrawBehind {
                            drawScale(scaleX = 1.9f, scaleY = 0.56f, pivot = topPivot) {
                                drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                            }
                            drawScale(scaleX = 1.9f, scaleY = 0.56f, pivot = bottomPivot) {
                                drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                            }
                            drawRoundRect(
                                brush = topSheen,
                                topLeft = Offset(dp1, dp08),
                                size = Size((w - dp2).coerceAtLeast(0f), h * 0.28f),
                                cornerRadius = cornerObj
                            )
                        }
                    }
            )

            // Segment Labels Row
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = trackPadding),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val isSelected = activeVisualIndex == idx
                    val labelColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else Color(0xFF94A3B8),
                        animationSpec = tween(durationMillis = 160),
                        label = "lg_seg_text"
                    )
                    val labelScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.03f else 0.98f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                        label = "lg_seg_label_scale"
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics(mergeDescendants = true) {
                                role = Role.Tab
                                selected = safeSelected == idx
                                onClick(label = item.label) {
                                    onSelect(idx)
                                    true
                                }
                            }
                            .then(if (item.testTag != null) Modifier.testTag(item.testTag) else Modifier)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = labelScale
                                    scaleY = labelScale
                                }
                                .padding(horizontal = 4.dp)
                        ) {
                            if (item.icon != null && isSelected) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = if (items.size <= 3) 13.sp else 11.5.sp
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = labelColor,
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

/**
 * Circular Liquid Glass Date Droplet used behind the selected date cell inside FloatingCalendarDialog.
 */
@Composable
fun LiquidGlassDateDroplet(
    size: Dp,
    accentColor: Color = Color(0xFF38BDF8),
    modifier: Modifier = Modifier
) {
    val shape = CircleShape
    val coreBrush = remember(accentColor) {
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.34f).compositeOver(Color(0xFF152030)).copy(alpha = 0.84f),
                accentColor.copy(alpha = 0.22f).compositeOver(Color(0xFF09101C)).copy(alpha = 0.90f),
                accentColor.copy(alpha = 0.30f).compositeOver(Color(0xFF101C2C)).copy(alpha = 0.86f)
            )
        )
    }
    val rimBrush = remember(accentColor) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.85f),
                accentColor.copy(alpha = 0.60f),
                Color.White.copy(alpha = 0.22f),
                accentColor.copy(alpha = 0.50f),
                Color.White.copy(alpha = 0.78f)
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.60f),
                spotColor = Color.Black.copy(alpha = 0.72f)
            )
            .clip(shape)
            .background(coreBrush, shape)
            .border(BorderStroke(1.2.dp, rimBrush), shape)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val domeRadius = (h * 0.56f).coerceAtLeast(1f)
                val topDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.64f),
                        0.45f to accentColor.copy(alpha = 0.34f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.50f),
                        0.45f to accentColor.copy(alpha = 0.26f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val topSheen = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.44f), Color.Transparent),
                    startY = 0f,
                    endY = h * 0.28f
                )
                val dp08 = 0.8.dp.toPx()

                onDrawBehind {
                    drawScale(scaleX = 1.35f, scaleY = 0.56f, pivot = topPivot) {
                        drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 1.35f, scaleY = 0.56f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                    }
                    drawOval(
                        brush = topSheen,
                        topLeft = Offset(w * 0.14f, dp08),
                        size = Size(w * 0.72f, h * 0.26f)
                    )
                }
            }
    )
}

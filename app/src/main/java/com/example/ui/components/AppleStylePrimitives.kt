package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val RollingNumberEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SwipeCardShape = RoundedCornerShape(16.dp)
private val QuickActionBtnShape = RoundedCornerShape(13.dp)

/**
 * Full-precision Double rolling counter animation (Apple Card / Wallet style).
 * Uses a 0..1 progress Animatable with smooth deceleration so large rupee totals never suffer
 * Float precision drift and count up/down fluidly whenever entries are added or months change.
 */
@Composable
fun rememberAnimatedDouble(
    targetValue: Double,
    durationMillis: Int = 520
): Double {
    var fromValue by remember { mutableDoubleStateOf(targetValue) }
    var currentTarget by remember { mutableDoubleStateOf(targetValue) }
    var hasEverChanged by remember { mutableStateOf(false) }
    val progress = remember { Animatable(1f) }

    if (!hasEverChanged && kotlin.math.abs(targetValue - currentTarget) > 0.0001) {
        hasEverChanged = true
    }

    if (hasEverChanged) {
        LaunchedEffect(targetValue) {
            if (kotlin.math.abs(targetValue - currentTarget) > 0.0001) {
                val currentDisplayed = fromValue + (currentTarget - fromValue) * progress.value.toDouble()
                val delta = kotlin.math.abs(targetValue - currentDisplayed)
                val adaptiveDuration = when {
                    delta < 100.0 -> (durationMillis * 0.78f).toInt().coerceAtLeast(320)
                    delta > 50000.0 -> (durationMillis * 1.15f).toInt().coerceAtMost(640)
                    else -> durationMillis
                }
                fromValue = currentDisplayed
                currentTarget = targetValue
                progress.snapTo(0f)
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = adaptiveDuration,
                        easing = RollingNumberEasing
                    )
                )
            } else {
                fromValue = targetValue
                currentTarget = targetValue
                progress.snapTo(1f)
            }
        }
    }

    return fromValue + (currentTarget - fromValue) * progress.value.toDouble()
}

/**
 * Formats an animated rolling amount cleanly without jagged fractional flicker when the target
 * value is a whole number, while preserving paise/cents whenever the target has decimals.
 */
fun formatRollingAmount(
    animatedValue: Double,
    targetValue: Double,
    formatter: java.text.NumberFormat
): String {
    val hasDecimals = kotlin.math.abs(targetValue % 1.0) > 0.001
    val displayValue = if (hasDecimals) {
        animatedValue
    } else {
        kotlin.math.round(animatedValue)
    }
    val normalized = if (kotlin.math.abs(displayValue) < 0.005) 0.0 else displayValue
    return formatter.format(normalized)
}

/**
 * Smooth Apple-style Privacy Reveal Text:
 * Transitions between visible numbers and masked privacy dots with a subtle fade & depth scale
 * (zero GPU blur stall) and tabular numeral alignment ("tnum").
 */
@Composable
fun PrivacyRevealText(
    visibleText: String,
    hiddenText: String,
    isHidden: Boolean,
    style: TextStyle,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
    maxLines: Int = 1,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    modifier: Modifier = Modifier
) {
    val revealScale = remember { Animatable(1f) }
    val revealAlpha = remember { Animatable(1f) }
    var previousHidden by remember { mutableStateOf(isHidden) }
    var hasEverToggled by remember { mutableStateOf(false) }
    if (previousHidden != isHidden) {
        previousHidden = isHidden
        hasEverToggled = true
    }

    if (hasEverToggled) {
        LaunchedEffect(isHidden) {
            revealScale.snapTo(0.94f)
            revealAlpha.snapTo(0.35f)
            kotlinx.coroutines.coroutineScope {
                launch {
                    revealScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
                    )
                }
                launch {
                    revealAlpha.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing)
                    )
                }
            }
        }
    }

    Text(
        text = if (isHidden) hiddenText else visibleText,
        style = style.copy(fontFeatureSettings = "tnum"),
        fontWeight = fontWeight,
        color = color,
        maxLines = maxLines,
        overflow = overflow,
        modifier = modifier.graphicsLayer {
            scaleX = revealScale.value
            scaleY = revealScale.value
            alpha = revealAlpha.value
        }
    )
}

/**
 * Apple Card-style Midnight Slate Hero Card:
 * - Whisper-thin top specular rim highlight
 * - Smoothly animated single-pass dynamic ambient edge glow (emerald positive / coral negative / neutral sky)
 * - Zero offscreen RenderEffect blur for rock-solid scrolling frame rates
 */
@Composable
fun AppleHeroCard(
    ambientColor: Color,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    cardBg: Color = Color(0xFF131923),
    content: @Composable ColumnScope.() -> Unit
) {
    val animatedAmbient by animateColorAsState(
        targetValue = ambientColor,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "hero_ambient_color"
    )

    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val rimBrush = remember(animatedAmbient) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.24f),
                animatedAmbient.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.05f)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.50f),
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .clip(shape)
            .background(cardBg, shape)
            .border(BorderStroke(1.dp, rimBrush), shape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cr = cornerRadius.toPx()
                val glowPivot = Offset(w * 0.72f, 0f)
                val glowRadius = (w * 0.62f).coerceAtLeast(1f)
                val ambientBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to animatedAmbient.copy(alpha = 0.16f),
                        0.45f to animatedAmbient.copy(alpha = 0.06f),
                        1.0f to Color.Transparent
                    ),
                    center = glowPivot,
                    radius = glowRadius
                )
                val topSheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.11f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.22f
                )
                val dp1 = 1.dp.toPx()
                val dp08 = 0.8.dp.toPx()
                val dp2 = 2.dp.toPx()
                val cornerObj = CornerRadius(cr, cr)

                onDrawBehind {
                    drawScale(scaleX = 1.65f, scaleY = 0.85f, pivot = glowPivot) {
                        drawCircle(brush = ambientBrush, radius = glowRadius, center = glowPivot)
                    }
                    drawRoundRect(
                        brush = topSheenBrush,
                        topLeft = Offset(dp1, dp08),
                        size = Size((w - dp2).coerceAtLeast(0f), h * 0.22f),
                        cornerRadius = cornerObj
                    )
                }
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            content = content
        )
    }
}

/**
 * Sleek iOS-style Spring Pill Switch:
 * - Emerald active track glow with subtle rim highlight
 * - Tactile thumb width stretch while pressed + bouncy spring travel
 * - Built-in crisp haptic tick on state change
 */
@Composable
fun IosSpringSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    activeColor: Color = Color(0xFF30D158)
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val trackWidth = 50.dp
    val trackHeight = 30.dp
    val thumbPadding = 3.dp
    val baseThumbSize = 24.dp

    val thumbWidth by animateDpAsState(
        targetValue = if (isPressed && enabled) 29.dp else baseThumbSize,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
        label = "ios_switch_thumb_w"
    )
    val maxTravel = trackWidth - thumbPadding * 2 - thumbWidth
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) maxTravel else 0.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 430f),
        label = "ios_switch_offset"
    )
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled && checked -> activeColor.copy(alpha = 0.35f)
            !enabled -> Color(0xFF1A2230)
            checked -> activeColor
            else -> Color(0xFF283345)
        },
        animationSpec = tween(durationMillis = 220),
        label = "ios_switch_track"
    )
    val rimColor by animateColorAsState(
        targetValue = if (checked && enabled) {
            Color.White.copy(alpha = 0.32f)
        } else {
            Color.White.copy(alpha = 0.12f)
        },
        animationSpec = tween(durationMillis = 220),
        label = "ios_switch_rim"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(width = 52.dp, height = 48.dp) // 48dp accessible touch target
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Switch,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(!checked)
                }
            )
            .alpha(if (enabled) 1f else 0.55f)
    ) {
        Box(
            modifier = Modifier
                .size(width = trackWidth, height = trackHeight)
                .clip(CircleShape)
                .background(trackColor, CircleShape)
                .border(BorderStroke(1.dp, rimColor), CircleShape)
                .padding(thumbPadding),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(width = thumbWidth, height = baseThumbSize)
                    .shadow(
                        elevation = 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.45f),
                        spotColor = Color.Black.copy(alpha = 0.55f)
                    )
                    .clip(CircleShape)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

/**
 * Clean iOS-style Swipe-Left-to-Delete wrapper for transaction cards.
 * - Triggers haptic feedback and opens the delete callback when swiped left past threshold
 * - Springs back smoothly (returning false from confirmValueChange) so confirmation dialogs work cleanly
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeToDeleteContainer(
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestOnRequestDelete by rememberUpdatedState(onRequestDelete)
    var didTickThreshold by remember { mutableStateOf(false) }

    // Non-saveable state avoids SaveableStateRegistry churn on every card entering/leaving LazyColumn
    val dismissState = remember(density) {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            density = density,
            confirmValueChange = { value ->
                if (value == SwipeToDismissBoxValue.EndToStart) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    latestOnRequestDelete()
                }
                // Spring back cleanly so confirmation dialog controls actual removal
                false
            },
            positionalThreshold = { totalDistance -> totalDistance * 0.34f }
        )
    }

    val isSwipingLeft by remember(dismissState) {
        derivedStateOf {
            dismissState.targetValue == SwipeToDismissBoxValue.EndToStart ||
                dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart
        }
    }

    val currentTarget = dismissState.targetValue
    if (currentTarget != SwipeToDismissBoxValue.Settled || didTickThreshold) {
        LaunchedEffect(currentTarget) {
            if (currentTarget == SwipeToDismissBoxValue.EndToStart && !didTickThreshold) {
                didTickThreshold = true
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            } else if (currentTarget == SwipeToDismissBoxValue.Settled) {
                didTickThreshold = false
            }
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        modifier = modifier.fillMaxWidth(),
        backgroundContent = {
            if (!isSwipingLeft) return@SwipeToDismissBox

            val iconScale by animateFloatAsState(
                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) 1.15f else 0.90f,
                animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                label = "swipe_delete_icon_scale"
            )
            val bgColor by animateColorAsState(
                targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                    Color(0xFFFF3D57)
                } else {
                    Color(0xFF991B2D)
                },
                animationSpec = tween(durationMillis = 160),
                label = "swipe_delete_bg"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(SwipeCardShape)
                    .background(bgColor)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Delete",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Delete",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        },
        content = { content() }
    )
}

/**
 * Bidirectional Apple-style Swipe Container for transaction cards:
 * - Swipe Left (EndToStart): Coral-red glass reveal -> instant delete (paired with Undo toast pill)
 * - Swipe Right (StartToEnd): Sky-blue glass reveal -> smoothly expands inline Edit & Duplicate
 *   Liquid Glass action strip right underneath the card
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeableTransactionContainer(
    isQuickActionsOpen: Boolean,
    onToggleQuickActions: (Boolean) -> Unit,
    onSwipeDelete: () -> Unit,
    onEditClick: () -> Unit,
    onDuplicateClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val latestIsOpen by rememberUpdatedState(isQuickActionsOpen)
    val latestOnToggleQuickActions by rememberUpdatedState(onToggleQuickActions)
    val latestOnSwipeDelete by rememberUpdatedState(onSwipeDelete)
    var didTickLeft by remember { mutableStateOf(false) }
    var didTickRight by remember { mutableStateOf(false) }
    var quickActionsEverOpened by remember { mutableStateOf(isQuickActionsOpen) }
    if (isQuickActionsOpen && !quickActionsEverOpened) {
        quickActionsEverOpened = true
    }

    // Non-saveable state eliminates SaveableStateRegistry registration overhead during LazyColumn scrolling
    val dismissState = remember(density) {
        SwipeToDismissBoxState(
            initialValue = SwipeToDismissBoxValue.Settled,
            density = density,
            confirmValueChange = { value ->
                when (value) {
                    SwipeToDismissBoxValue.EndToStart -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        latestOnToggleQuickActions(false)
                        latestOnSwipeDelete()
                    }
                    SwipeToDismissBoxValue.StartToEnd -> {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        latestOnToggleQuickActions(!latestIsOpen)
                    }
                    SwipeToDismissBoxValue.Settled -> Unit
                }
                // Spring back cleanly so LazyColumn animateItem handles delete removal & Undo restoration seamlessly
                false
            },
            positionalThreshold = { totalDistance -> totalDistance * 0.28f }
        )
    }

    val activeSwipeDirection by remember(dismissState) {
        derivedStateOf {
            when {
                dismissState.targetValue == SwipeToDismissBoxValue.EndToStart ||
                    dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart -> SwipeToDismissBoxValue.EndToStart
                dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd ||
                    dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd -> SwipeToDismissBoxValue.StartToEnd
                else -> SwipeToDismissBoxValue.Settled
            }
        }
    }

    // Avoid launching idle LaunchedEffect coroutines on every settled card entering the viewport
    val currentTarget = dismissState.targetValue
    if (currentTarget != SwipeToDismissBoxValue.Settled || didTickLeft || didTickRight) {
        LaunchedEffect(currentTarget) {
            when (currentTarget) {
                SwipeToDismissBoxValue.EndToStart -> {
                    if (!didTickLeft) {
                        didTickLeft = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (!didTickRight) {
                        didTickRight = true
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
                SwipeToDismissBoxValue.Settled -> {
                    didTickLeft = false
                    didTickRight = false
                }
            }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = true,
            enableDismissFromEndToStart = true,
            modifier = Modifier.fillMaxWidth(),
            backgroundContent = {
                if (activeSwipeDirection == SwipeToDismissBoxValue.Settled) return@SwipeToDismissBox

                if (activeSwipeDirection == SwipeToDismissBoxValue.EndToStart) {
                    val leftBg by animateColorAsState(
                        targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                            Color(0xFFFF3D57)
                        } else {
                            Color(0xFF991B2D)
                        },
                        animationSpec = tween(durationMillis = 150),
                        label = "swipe_left_bg"
                    )
                    val deleteScale by animateFloatAsState(
                        targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) 1.14f else 0.90f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                        label = "swipe_left_scale"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(SwipeCardShape)
                            .background(leftBg)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.graphicsLayer {
                                scaleX = deleteScale
                                scaleY = deleteScale
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = "Delete",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Delete",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    val rightBg by animateColorAsState(
                        targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) {
                            Color(0xFF0284C7)
                        } else {
                            Color(0xFF0C4A6E)
                        },
                        animationSpec = tween(durationMillis = 150),
                        label = "swipe_right_bg"
                    )
                    val actionScale by animateFloatAsState(
                        targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.StartToEnd) 1.14f else 0.90f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
                        label = "swipe_right_scale"
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(SwipeCardShape)
                            .background(rightBg)
                            .padding(horizontal = 20.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.graphicsLayer {
                                scaleX = actionScale
                                scaleY = actionScale
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit or Duplicate",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isQuickActionsOpen) "Hide" else "Edit / Duplicate",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            },
            content = { content() }
        )

        // Smooth Inline Liquid Glass Edit & Duplicate Quick-Action Strip revealed by Swipe Right
        // Lazily mounted only when opened so idle scrolling cards skip AnimatedVisibility Transition overhead
        if (quickActionsEverOpened) {
        AnimatedVisibility(
            visible = isQuickActionsOpen,
            enter = expandVertically(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
            ) + fadeIn(tween(180)),
            exit = shrinkVertically(
                animationSpec = tween(160, easing = FastOutSlowInEasing)
            ) + fadeOut(tween(130))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FrostedGlassButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleQuickActions(false)
                        onEditClick()
                    },
                    accentColor = Color(0xFF0284C7),
                    contentColor = Color.White,
                    shape = QuickActionBtnShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit entry",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Edit",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                FrostedGlassButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleQuickActions(false)
                        onDuplicateClick()
                    },
                    accentColor = Color(0xFF059669),
                    contentColor = Color.White,
                    shape = QuickActionBtnShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = "Duplicate entry",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Duplicate",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                IconButton(
                    onClick = { onToggleQuickActions(false) },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close quick actions",
                        tint = Color(0xFF94A3B8),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Full-precision Double rolling counter animation (Apple Card / Wallet style).
 * Uses a 0..1 progress Animatable so large rupee totals never suffer Float precision drift.
 */
@Composable
fun rememberAnimatedDouble(
    targetValue: Double,
    durationMillis: Int = 460
): Double {
    var fromValue by remember { mutableDoubleStateOf(targetValue) }
    var currentTarget by remember { mutableDoubleStateOf(targetValue) }
    val progress = remember { Animatable(1f) }

    LaunchedEffect(targetValue) {
        if (targetValue != currentTarget) {
            val currentDisplayed = fromValue + (currentTarget - fromValue) * progress.value.toDouble()
            fromValue = currentDisplayed
            currentTarget = targetValue
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = durationMillis,
                    easing = FastOutSlowInEasing
                )
            )
        }
    }

    return fromValue + (currentTarget - fromValue) * progress.value.toDouble()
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
    AnimatedContent(
        targetState = isHidden,
        transitionSpec = {
            (fadeIn(tween(200)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f)
            )) togetherWith (fadeOut(tween(150)) + scaleOut(
                targetScale = 0.94f,
                animationSpec = tween(150)
            ))
        },
        label = "privacy_reveal",
        modifier = modifier
    ) { hidden ->
        Text(
            text = if (hidden) hiddenText else visibleText,
            style = style.copy(fontFeatureSettings = "tnum"),
            fontWeight = fontWeight,
            color = color,
            maxLines = maxLines,
            overflow = overflow
        )
    }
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

    val shape = RoundedCornerShape(cornerRadius)
    val rimBrush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.24f),
            animatedAmbient.copy(alpha = 0.26f),
            Color.White.copy(alpha = 0.08f),
            Color.White.copy(alpha = 0.05f)
        )
    )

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
    ) {
        Canvas(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
        ) {
            val w = size.width
            val h = size.height
            val cr = cornerRadius.toPx()

            // Dynamic subtle ambient edge glow near top-right/top-center
            drawScale(scaleX = 1.65f, scaleY = 0.85f, pivot = Offset(w * 0.72f, 0f)) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to animatedAmbient.copy(alpha = 0.16f),
                            0.45f to animatedAmbient.copy(alpha = 0.06f),
                            1.0f to Color.Transparent
                        ),
                        center = Offset(w * 0.72f, 0f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.72f, 0f)
                )
            }

            // Whisper-thin top specular reflection sheen
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.11f),
                        Color.White.copy(alpha = 0.02f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.22f
                ),
                topLeft = Offset(1.dp.toPx(), 0.8.dp.toPx()),
                size = Size(w - 2.dp.toPx(), h * 0.22f),
                cornerRadius = CornerRadius(cr, cr)
            )
        }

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
    var didTickThreshold by remember { mutableStateOf(false) }

    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            if (value == SwipeToDismissBoxValue.EndToStart) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onRequestDelete()
            }
            // Spring back cleanly so confirmation dialog controls actual removal
            false
        },
        positionalThreshold = { totalDistance -> totalDistance * 0.34f }
    )

    val isSwipingLeft = dismissState.targetValue == SwipeToDismissBoxValue.EndToStart ||
        dismissState.dismissDirection == SwipeToDismissBoxValue.EndToStart

    LaunchedEffect(dismissState.targetValue) {
        if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart && !didTickThreshold) {
            didTickThreshold = true
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) {
            didTickThreshold = false
        }
    }

    val iconScale by animateFloatAsState(
        targetValue = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) 1.15f else 0.90f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "swipe_delete_icon_scale"
    )

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        enableDismissFromEndToStart = true,
        modifier = modifier.fillMaxWidth(),
        backgroundContent = {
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
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (isSwipingLeft) bgColor else Color.Transparent)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (isSwipingLeft) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.scale(iconScale)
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
            }
        },
        content = { content() }
    )
}

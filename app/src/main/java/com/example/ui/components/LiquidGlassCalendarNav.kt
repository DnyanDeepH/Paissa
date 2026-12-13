package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val CalendarGlassCoreBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A212C).copy(alpha = 0.56f),
        Color(0xFF070A0F).copy(alpha = 0.64f),
        Color(0xFF05070B).copy(alpha = 0.68f),
        Color(0xFF161D28).copy(alpha = 0.58f)
    )
)

private val CalendarPillShape = RoundedCornerShape(24.dp)

/**
 * Apple-style Liquid Glass Month / Calendar Navigation Bar:
 * Uses drawWithCache & graphicsLayer for zero per-frame allocations during scrolling.
 */
@Composable
fun LiquidGlassCalendarNavBar(
    displayLabel: String,
    onPreviousClick: () -> Unit,
    onPickerClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    prevButtonTag: String? = null,
    pickerButtonTag: String? = null,
    nextButtonTag: String? = null
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LiquidGlassCircleButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPreviousClick()
            },
            size = 42.dp,
            modifier = if (prevButtonTag != null) Modifier.testTag(prevButtonTag) else Modifier
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Previous",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }

        LiquidGlassPillButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onPickerClick()
            },
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            modifier = if (pickerButtonTag != null) Modifier.testTag(pickerButtonTag) else Modifier
        ) {
            Icon(
                imageVector = Icons.Default.CalendarMonth,
                contentDescription = "Open Calendar",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = displayLabel,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Select Date",
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(18.dp)
            )
        }

        LiquidGlassCircleButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onNextClick()
            },
            size = 42.dp,
            modifier = if (nextButtonTag != null) Modifier.testTag(nextButtonTag) else Modifier
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "Next",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
        label = "liquid_cal_circle_scale"
    )
    val pressLift by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 440f),
        label = "liquid_cal_circle_lift"
    )

    val sheenBoost = pressLift * 0.12f
    val shape = CircleShape

    val rimBrush = remember(sheenBoost, pressLift) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.78f + sheenBoost).coerceAtMost(0.95f)),
                Color(0xFFD8ECFF).copy(alpha = 0.26f + pressLift * 0.08f),
                Color.White.copy(alpha = 0.18f + pressLift * 0.06f),
                Color(0xFFD0E6FF).copy(alpha = 0.28f + pressLift * 0.08f),
                Color.White.copy(alpha = (0.72f + sheenBoost).coerceAtMost(0.92f))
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
                elevation = 10.dp + (2.dp * pressLift),
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.78f)
            )
            .clip(shape)
            .background(CalendarGlassCoreBrush, shape)
            .border(BorderStroke(1.2.dp, rimBrush), shape)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val center = Offset(w * 0.5f, h * 0.5f)
                val domeRadius = h * 0.54f
                val cavityRadius = this.size.minDimension * 0.45f

                val topDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.58f + sheenBoost).coerceAtMost(0.80f)),
                        0.45f to Color(0xFFD6EAFF).copy(alpha = 0.24f),
                        0.78f to Color(0xFFD6EAFF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.52f + sheenBoost).coerceAtMost(0.74f)),
                        0.45f to Color(0xFFC8E2FF).copy(alpha = 0.22f),
                        0.78f to Color(0xFFC8E2FF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val cavity = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF04060A).copy(alpha = 0.42f),
                        Color(0xFF06090F).copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = cavityRadius
                )
                val topCrescent = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.42f + sheenBoost).coerceAtMost(0.60f)),
                        Color.White.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.24f
                )
                val bottomBounce = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = (0.34f + sheenBoost).coerceAtMost(0.50f))
                    ),
                    startY = h * 0.76f,
                    endY = h
                )
                val contour = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.32f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.26f)
                    )
                )
                val dp08 = 0.8.dp.toPx()
                val contourRadius = (this.size.minDimension / 2f) - 1.8.dp.toPx()
                val contourStroke = Stroke(width = 0.9.dp.toPx())

                onDrawBehind {
                    drawScale(scaleX = 1.35f, scaleY = 0.58f, pivot = topPivot) {
                        drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 1.35f, scaleY = 0.58f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                    }
                    drawCircle(brush = cavity, radius = cavityRadius, center = center)
                    drawOval(
                        brush = topCrescent,
                        topLeft = Offset(w * 0.12f, dp08),
                        size = Size(w * 0.76f, h * 0.25f)
                    )
                    drawOval(
                        brush = bottomBounce,
                        topLeft = Offset(w * 0.14f, h * 0.75f),
                        size = Size(w * 0.72f, h * 0.24f)
                    )
                    drawCircle(brush = contour, radius = contourRadius, style = contourStroke)
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        // Subtle white icon luminescence (cached brush)
        Box(
            modifier = Modifier
                .size(26.dp)
                .drawWithCache {
                    val halo = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f + pressLift * 0.10f),
                            Color(0xFFC8E4FF).copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        radius = this.size.minDimension * 0.65f
                    )
                    onDrawBehind {
                        drawCircle(brush = halo)
                    }
                }
        )

        CompositionLocalProvider(LocalContentColor provides Color.White) {
            content()
        }
    }
}

@Composable
private fun LiquidGlassPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = 0.64f, stiffness = 460f),
        label = "liquid_cal_pill_scale"
    )
    val pressLift by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 440f),
        label = "liquid_cal_pill_lift"
    )

    val sheenBoost = pressLift * 0.12f
    val shape = CalendarPillShape

    val rimBrush = remember(sheenBoost, pressLift) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.80f + sheenBoost).coerceAtMost(0.95f)),
                Color(0xFFD8ECFF).copy(alpha = 0.26f + pressLift * 0.08f),
                Color.White.copy(alpha = 0.18f + pressLift * 0.06f),
                Color(0xFFD0E6FF).copy(alpha = 0.28f + pressLift * 0.08f),
                Color.White.copy(alpha = (0.74f + sheenBoost).coerceAtMost(0.92f))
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
                elevation = 12.dp + (2.dp * pressLift),
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.80f)
            )
            .clip(shape)
            .background(CalendarGlassCoreBrush, shape)
            .border(BorderStroke(1.25.dp, rimBrush), shape)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val cr = h / 2f
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val center = Offset(w * 0.5f, h * 0.5f)
                val domeRadius = h * 0.56f
                val cavityRadius = h * 0.48f

                val topDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.58f + sheenBoost).coerceAtMost(0.80f)),
                        0.45f to Color(0xFFD6EAFF).copy(alpha = 0.24f),
                        0.78f to Color(0xFFD6EAFF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.52f + sheenBoost).coerceAtMost(0.74f)),
                        0.45f to Color(0xFFC8E2FF).copy(alpha = 0.22f),
                        0.78f to Color(0xFFC8E2FF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val leftEdge = Brush.horizontalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    startX = 0f,
                    endX = w * 0.14f
                )
                val rightEdge = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f)),
                    startX = w * 0.86f,
                    endX = w
                )
                val cavity = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF04060A).copy(alpha = 0.44f),
                        Color(0xFF06090F).copy(alpha = 0.20f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = cavityRadius
                )
                val topCrescent = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (0.42f + sheenBoost).coerceAtMost(0.60f)),
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.24f
                )
                val bottomBounce = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = (0.34f + sheenBoost).coerceAtMost(0.50f))
                    ),
                    startY = h * 0.76f,
                    endY = h
                )
                val contour = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.34f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.28f)
                    )
                )
                val dp1 = 1.dp.toPx()
                val dp08 = 0.8.dp.toPx()
                val dp2 = 2.dp.toPx()
                val dp18 = 1.8.dp.toPx()
                val dp36 = 3.6.dp.toPx()
                val cornerObj = CornerRadius(cr, cr)
                val innerCorner = CornerRadius((cr - dp18).coerceAtLeast(0f))
                val contourStroke = Stroke(width = dp1)

                onDrawBehind {
                    drawScale(scaleX = 2.4f, scaleY = 0.56f, pivot = topPivot) {
                        drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 2.4f, scaleY = 0.56f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                    }
                    drawRect(brush = leftEdge)
                    drawRect(brush = rightEdge)
                    drawScale(scaleX = 2.1f, scaleY = 0.85f, pivot = center) {
                        drawCircle(brush = cavity, radius = cavityRadius, center = center)
                    }
                    drawRoundRect(
                        brush = topCrescent,
                        topLeft = Offset(dp1, dp08),
                        size = Size((w - dp2).coerceAtLeast(0f), h * 0.26f),
                        cornerRadius = cornerObj
                    )
                    drawRoundRect(
                        brush = bottomBounce,
                        topLeft = Offset(dp1, h * 0.74f),
                        size = Size((w - dp2).coerceAtLeast(0f), h * 0.25f),
                        cornerRadius = cornerObj
                    )
                    drawRoundRect(
                        brush = contour,
                        topLeft = Offset(dp18, dp18),
                        size = Size((w - dp36).coerceAtLeast(0f), (h - dp36).coerceAtLeast(0f)),
                        cornerRadius = innerCorner,
                        style = contourStroke
                    )
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button,
                onClick = onClick
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            ProvideTextStyle(
                value = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            ) {
                Row(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 42.dp)
                        .padding(contentPadding),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                    content = content
                )
            }
        }
    }
}

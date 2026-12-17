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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val FabCoreBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A212C).copy(alpha = 0.56f),
        Color(0xFF070A0F).copy(alpha = 0.64f),
        Color(0xFF05070B).copy(alpha = 0.68f),
        Color(0xFF161D28).copy(alpha = 0.58f)
    )
)

/**
 * Circular / Squircle Floating Action Button with Apple-style Liquid Glass Optical Lens effect:
 * - Uses drawWithCache + graphicsLayer so floating over scrolling lists incurs zero allocations.
 * - Includes crisp haptic feedback on tap (respecting Settings -> Haptic Feedback).
 */
@Composable
fun FrostedGlassFab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    size: Dp = 60.dp,
    shape: Shape = CircleShape,
    content: @Composable () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressedState by interactionSource.collectIsPressedAsState()
    val isPressed = enabled && pressedState

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(
            dampingRatio = 0.62f,
            stiffness = 460f
        ),
        label = "liquid_fab_scale"
    )

    val pressLift by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = spring(
            dampingRatio = 0.70f,
            stiffness = 440f
        ),
        label = "liquid_fab_sheen"
    )

    val sheenBoost = pressLift * 0.12f

    val rimBrush = remember(sheenBoost, pressLift) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = (0.80f + sheenBoost).coerceAtMost(0.95f)),
                Color(0xFFD8ECFF).copy(alpha = 0.28f + pressLift * 0.08f),
                Color.White.copy(alpha = 0.20f + pressLift * 0.06f),
                Color(0xFFD0E6FF).copy(alpha = 0.30f + pressLift * 0.08f),
                Color.White.copy(alpha = (0.74f + sheenBoost).coerceAtMost(0.92f))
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
                elevation = 14.dp + (3.dp * pressLift),
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.70f),
                spotColor = Color.Black.copy(alpha = 0.82f)
            )
            .clip(shape)
            .background(FabCoreBrush, shape)
            .border(BorderStroke(1.25.dp + (0.2.dp * pressLift), rimBrush), shape)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val center = Offset(w * 0.5f, h * 0.5f)
                val domeRadius = h * 0.52f
                val cavityRadius = this.size.minDimension * 0.46f

                val topDomeBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.60f + sheenBoost).coerceAtMost(0.82f)),
                        0.44f to Color(0xFFD6EAFF).copy(alpha = 0.24f),
                        0.78f to Color(0xFFD6EAFF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDomeBrush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = (0.54f + sheenBoost).coerceAtMost(0.76f)),
                        0.44f to Color(0xFFC8E2FF).copy(alpha = 0.22f),
                        0.78f to Color(0xFFC8E2FF).copy(alpha = 0.05f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val leftEdgeBrush = Brush.horizontalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                    startX = 0f,
                    endX = w * 0.22f
                )
                val rightEdgeBrush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.14f)),
                    startX = w * 0.78f,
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
                        Color.White.copy(alpha = (0.44f + sheenBoost).coerceAtMost(0.62f)),
                        Color.White.copy(alpha = 0.09f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.22f
                )
                val bottomBounceBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.08f),
                        Color.White.copy(alpha = (0.34f + sheenBoost).coerceAtMost(0.50f))
                    ),
                    startY = h * 0.78f,
                    endY = h
                )
                val contourBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.34f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.28f)
                    )
                )
                val dp1 = 1.dp.toPx()
                val dp2 = 2.dp.toPx()
                val contourRadius = (this.size.minDimension / 2f) - dp2
                val contourStroke = Stroke(width = dp1)

                onDrawBehind {
                    drawScale(scaleX = 1.35f, scaleY = 0.56f, pivot = topPivot) {
                        drawCircle(brush = topDomeBrush, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 1.35f, scaleY = 0.56f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDomeBrush, radius = domeRadius, center = bottomPivot)
                    }
                    drawRect(brush = leftEdgeBrush)
                    drawRect(brush = rightEdgeBrush)
                    drawCircle(brush = cavityBrush, radius = cavityRadius, center = center)
                    drawOval(
                        brush = topCrescentBrush,
                        topLeft = Offset(w * 0.10f, dp1),
                        size = Size(w * 0.80f, h * 0.24f)
                    )
                    drawOval(
                        brush = bottomBounceBrush,
                        topLeft = Offset(w * 0.12f, h * 0.76f),
                        size = Size(w * 0.76f, h * 0.23f)
                    )
                    drawCircle(
                        brush = contourBrush,
                        radius = contourRadius,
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
        // Layer 3: Soft luminous white halo behind the icon matching the active nav tab icon
        Box(
            modifier = Modifier
                .size(34.dp)
                .drawWithCache {
                    val haloBrush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.28f + pressLift * 0.10f),
                            Color(0xFFC8E4FF).copy(alpha = 0.10f),
                            Color.Transparent
                        ),
                        radius = this.size.minDimension * 0.65f
                    )
                    onDrawBehind {
                        drawCircle(brush = haloBrush)
                    }
                }
        )

        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

/**
 * Primary / Action Button with contained Frosted Glass Diffusion:
 * - Uses drawWithCache to cache all gradient shaders by button size and accentColor.
 */
@Composable
fun FrostedGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(16.dp),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit
) {
    val glassBaseBrush = remember(accentColor) {
        val neutralDarkTop = Color(0xFF191E22)
        val neutralDarkBottom = Color(0xFF111417)
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.26f).compositeOver(neutralDarkTop).copy(alpha = 0.95f),
                accentColor.copy(alpha = 0.16f).compositeOver(neutralDarkBottom).copy(alpha = 0.98f)
            )
        )
    }

    val glassBorderBrush = remember(accentColor) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                accentColor.copy(alpha = 0.72f),
                accentColor.copy(alpha = 0.35f)
            ),
            start = Offset(0f, 0f),
            end = Offset(600f, 240f)
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .alpha(if (enabled) 1f else 0.5f)
            .clip(shape)
            .background(glassBaseBrush, shape)
            .border(BorderStroke(1.25.dp, glassBorderBrush), shape)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val horizBrush = Brush.horizontalGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.24f),
                        Color.White.copy(alpha = 0.08f),
                        accentColor.copy(alpha = 0.26f)
                    )
                )
                val leftCenter = Offset(w * 0.28f, h * 0.5f)
                val leftRadius = (w * 0.42f).coerceAtLeast(1f)
                val leftGlow = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.26f), Color.Transparent),
                    center = leftCenter,
                    radius = leftRadius
                )
                val rightCenter = Offset(w * 0.72f, h * 0.5f)
                val rightRadius = (w * 0.40f).coerceAtLeast(1f)
                val rightGlow = Brush.radialGradient(
                    colors = listOf(accentColor.copy(alpha = 0.20f), Color.Transparent),
                    center = rightCenter,
                    radius = rightRadius
                )
                val topSheen = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.15f),
                        Color.White.copy(alpha = 0.03f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.58f
                )
                onDrawBehind {
                    drawRect(brush = horizBrush)
                    drawCircle(brush = leftGlow, radius = leftRadius, center = leftCenter)
                    drawCircle(brush = rightGlow, radius = rightRadius, center = rightCenter)
                    drawRect(brush = topSheen)
                }
            }
            .then(
                if (enabled) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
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
                        .defaultMinSize(minHeight = 40.dp)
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
 * Compact Frosted Glass Icon Button with cached drawWithCache light diffusion.
 */
@Composable
fun FrostedGlassIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = Color.White,
    size: Dp = 40.dp,
    shape: Shape = RoundedCornerShape(14.dp),
    content: @Composable () -> Unit
) {
    val glassBaseBrush = remember(accentColor) {
        val neutralDarkTop = Color(0xFF191E22)
        val neutralDarkBottom = Color(0xFF111417)
        Brush.verticalGradient(
            colors = listOf(
                accentColor.copy(alpha = 0.24f).compositeOver(neutralDarkTop).copy(alpha = 0.95f),
                accentColor.copy(alpha = 0.14f).compositeOver(neutralDarkBottom).copy(alpha = 0.98f)
            )
        )
    }

    val glassBorderBrush = remember(accentColor) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.36f),
                accentColor.copy(alpha = 0.65f),
                accentColor.copy(alpha = 0.30f)
            )
        )
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(glassBaseBrush, shape)
            .border(BorderStroke(1.2.dp, glassBorderBrush), shape)
            .drawWithCache {
                val glowBrush = Brush.radialGradient(
                    colors = listOf(
                        accentColor.copy(alpha = 0.26f),
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent
                    )
                )
                val sheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = this.size.height * 0.55f
                )
                onDrawBehind {
                    drawRect(brush = glowBrush)
                    drawRect(brush = sheenBrush)
                }
            }
            .clickable(role = Role.Button, onClick = onClick)
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            content()
        }
    }
}

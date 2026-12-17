package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale as drawScale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.viewmodel.UndoActionType
import com.example.ui.viewmodel.UndoBannerState
import com.example.util.rememberSampledDrawableBitmap

private val TopIslandCoreBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF1A2230).copy(alpha = 0.72f),
        Color(0xFF0C111A).copy(alpha = 0.80f),
        Color(0xFF090D14).copy(alpha = 0.84f),
        Color(0xFF151D2A).copy(alpha = 0.74f)
    )
)

private val TopIslandRimRestBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.44f),
        Color(0xFFD8ECFF).copy(alpha = 0.16f),
        Color.White.copy(alpha = 0.10f),
        Color(0xFFD0E6FF).copy(alpha = 0.18f),
        Color.White.copy(alpha = 0.36f)
    )
)

private val TopIslandRimActiveBrush = Brush.verticalGradient(
    colors = listOf(
        Color.White.copy(alpha = 0.76f),
        Color(0xFFD8ECFF).copy(alpha = 0.30f),
        Color.White.copy(alpha = 0.18f),
        Color(0xFFD0E6FF).copy(alpha = 0.32f),
        Color.White.copy(alpha = 0.68f)
    )
)

private val TopBarEmblemRimBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFF38BDF8).copy(alpha = 0.65f),
        Color.White.copy(alpha = 0.22f)
    )
)

/**
 * Provides the exact measured height of the floating translucent Liquid Glass Top Bar
 * so screens can add it to their LazyColumn contentPadding and scroll visibly behind the glass.
 */
val LocalTopBarInsetPadding = compositionLocalOf { 0.dp }

/**
 * Floating Split Liquid Glass Islands Top Bar:
 * - Seamless borderless frosted obsidian Liquid Glass backdrop with internal light diffusion
 *   and top sheen that feathers smoothly to transparent right below the capsules (no hard edge).
 * - Left Brand Capsule and Right Privacy+PDF Capsule remain unchanged.
 */
@Composable
fun CollapsingFrostedTopBar(
    title: String,
    subtitle: String,
    isCollapsed: Boolean,
    hideBalances: Boolean,
    onToggleHideBalances: () -> Unit,
    onExportPdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val collapseProgressState = animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "top_bar_collapse_progress"
    )
    val collapseProgressProvider = remember(collapseProgressState) { { collapseProgressState.value } }
    val titleShiftPx = with(LocalDensity.current) { 5.dp.toPx() }
    val haptic = LocalHapticFeedback.current
    val heroAnchor = LocalLaunchHeroAnchor.current

    Box(
        modifier = modifier
            .fillMaxWidth()
            .drawWithCache {
                // Seamless borderless Frosted Obsidian Liquid Glass backdrop that smoothly
                // feathers into transparent right below the capsules with zero hard cutoff line.
                val glassBaseBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color(0xFF0E131C).copy(alpha = 0.84f),
                        0.42f to Color(0xFF0A0E16).copy(alpha = 0.72f),
                        0.72f to Color(0xFF070B12).copy(alpha = 0.42f),
                        0.88f to Color(0xFF070B12).copy(alpha = 0.14f),
                        1.00f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height
                )
                val diffusionBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.00f to Color.White.copy(alpha = 0.11f),
                        0.28f to Color(0xFF94A3B8).copy(alpha = 0.045f),
                        0.62f to Color(0xFF94A3B8).copy(alpha = 0.015f),
                        0.85f to Color.Transparent,
                        1.00f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height
                )
                val topSheenBrush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.06f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = size.height * 0.38f
                )
                onDrawBehind {
                    drawRect(brush = glassBaseBrush)
                    drawRect(brush = diffusionBrush)
                    drawRect(brush = topSheenBrush)
                }
            }
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 12.dp)
            .testTag("collapsing_top_bar"),
        contentAlignment = Alignment.Center
    ) {
        Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(48.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
            // Left Floating Island: Liquid Glass Brand & Context Capsule
            FloatingGlassIsland(
                scrollLuminanceProvider = collapseProgressProvider,
                modifier = Modifier
                    .weight(1f, fill = false)
                    .height(48.dp)
                    .testTag("top_bar_brand_island")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(start = 7.dp, end = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .then(
                                if (heroAnchor != null) {
                                    Modifier.onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        val sz = coords.size
                                        heroAnchor.targetCenterInRoot = Offset(
                                            x = pos.x + sz.width * 0.5f,
                                            y = pos.y + sz.height * 0.5f
                                        )
                                        heroAnchor.targetSizePx = sz.width.toFloat()
                                    }
                                } else {
                                    Modifier
                                }
                            )
                            .graphicsLayer {
                                val s = 1f - 0.06f * collapseProgressState.value
                                scaleX = s
                                scaleY = s
                                alpha = if (heroAnchor?.overlayCoversEmblem == true) 0f else 1f
                            }
                            .clip(CircleShape)
                            .background(Color(0xFF111A2B))
                            .border(
                                width = 1.dp,
                                brush = TopBarEmblemRimBrush,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        val brandBitmap = rememberSampledDrawableBitmap(
                            resId = R.drawable.paisa_app_icon_1795088252077,
                            targetSizeDp = 48.dp
                        )
                        if (brandBitmap != null) {
                            Image(
                                bitmap = brandBitmap,
                                contentDescription = "Paisa",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .scale(1.38f)
                            )
                        } else {
                            Text(
                                text = "₹",
                                color = Color(0xFF38BDF8),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    AnimatedContent(
                        targetState = title to subtitle,
                        transitionSpec = {
                            (fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 4 }) togetherWith
                                (fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 4 })
                        },
                        label = "top_bar_title_swap"
                    ) { (currentTitle, currentSubtitle) ->
                        Column(
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = currentTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.5.sp,
                                    lineHeight = 18.sp,
                                    letterSpacing = (-0.25).sp
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    translationY = titleShiftPx * collapseProgressState.value
                                    transformOrigin = TransformOrigin(0f, 0.5f)
                                }
                            )
                            Text(
                                text = currentSubtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    lineHeight = 12.sp
                                ),
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.graphicsLayer {
                                    alpha = (1f - collapseProgressState.value * 1.45f).coerceIn(0f, 1f)
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Right Floating Island: Unified Quick-Action Liquid Glass Capsule (Privacy + PDF)
            FloatingGlassIsland(
                scrollLuminanceProvider = collapseProgressProvider,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("top_bar_action_island")
            ) {
                Row(
                    modifier = Modifier.fillMaxHeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quick Privacy Toggle (Hide / Show Balances from any tab)
                    val eyeInteraction = remember { MutableInteractionSource() }
                    val eyePressed by eyeInteraction.collectIsPressedAsState()
                    val eyeScale by animateFloatAsState(
                        targetValue = if (eyePressed) 0.88f else 1f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
                        label = "top_eye_scale"
                    )
                    val eyeTint by animateColorAsState(
                        targetValue = if (hideBalances) Color(0xFF38BDF8) else Color(0xFFCBD5E1),
                        animationSpec = tween(180),
                        label = "top_eye_tint"
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(46.dp)
                            .clickable(
                                interactionSource = eyeInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleHideBalances()
                                }
                            )
                            .testTag("top_bar_privacy_toggle"),
                        contentAlignment = Alignment.Center
                    ) {
                        if (hideBalances) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF38BDF8).copy(alpha = 0.18f))
                                    .border(
                                        width = 0.8.dp,
                                        color = Color(0xFF38BDF8).copy(alpha = 0.42f),
                                        shape = CircleShape
                                    )
                            )
                        }
                        Icon(
                            imageVector = if (hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (hideBalances) "Show balances" else "Hide balances",
                            tint = eyeTint,
                            modifier = Modifier
                                .size(18.dp)
                                .graphicsLayer {
                                    scaleX = eyeScale
                                    scaleY = eyeScale
                                }
                        )
                    }

                    // Whisper-thin frosted vertical glass divider
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(22.dp)
                            .background(Color.White.copy(alpha = 0.14f))
                    )

                    // Export Statement (PDF) Quick Action
                    val pdfInteraction = remember { MutableInteractionSource() }
                    val pdfPressed by pdfInteraction.collectIsPressedAsState()
                    val pdfScale by animateFloatAsState(
                        targetValue = if (pdfPressed) 0.91f else 1f,
                        animationSpec = spring(dampingRatio = 0.62f, stiffness = 460f),
                        label = "top_pdf_scale"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = pdfInteraction,
                                indication = null,
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExportPdfClick()
                                }
                            )
                            .padding(start = 12.dp, end = 15.dp)
                            .graphicsLayer {
                                scaleX = pdfScale
                                scaleY = pdfScale
                            }
                            .testTag("top_bar_export_pdf_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Export Statement (PDF)",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "PDF",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Optical Liquid Glass floating capsule matching PaisaBottomNav's translucent lens craft:
 * - Zero per-frame allocations (all caustic gradients cached via drawWithCache)
 * - Smooth GPU rim & specular illumination boost as content scrolls underneath
 */
@Composable
private fun FloatingGlassIsland(
    scrollLuminanceProvider: () -> Float,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                ambientColor = Color.Black.copy(alpha = 0.60f),
                spotColor = Color.Black.copy(alpha = 0.76f)
            )
            .clip(CircleShape)
            .background(TopIslandCoreBrush, CircleShape)
            .border(BorderStroke(1.dp, TopIslandRimRestBrush), CircleShape)
            .drawWithCache {
                val w = size.width
                val h = size.height
                val cr = h / 2f
                val topPivot = Offset(w * 0.5f, 0f)
                val bottomPivot = Offset(w * 0.5f, h)
                val domeRadius = (h * 0.55f).coerceAtLeast(1f)

                val topDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.34f),
                        0.45f to Color(0xFFD6EAFF).copy(alpha = 0.14f),
                        0.80f to Color(0xFFD6EAFF).copy(alpha = 0.03f),
                        1.0f to Color.Transparent
                    ),
                    center = topPivot,
                    radius = domeRadius
                )
                val bottomDome = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to Color.White.copy(alpha = 0.24f),
                        0.45f to Color(0xFFC8E2FF).copy(alpha = 0.10f),
                        1.0f to Color.Transparent
                    ),
                    center = bottomPivot,
                    radius = domeRadius
                )
                val topCrescent = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.26f),
                        Color.White.copy(alpha = 0.05f),
                        Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.28f
                )
                val innerContour = Brush.verticalGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.26f),
                        Color.Transparent,
                        Color.Black.copy(alpha = 0.22f)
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
                    drawScale(scaleX = 2.2f, scaleY = 0.55f, pivot = topPivot) {
                        drawCircle(brush = topDome, radius = domeRadius, center = topPivot)
                    }
                    drawScale(scaleX = 2.2f, scaleY = 0.55f, pivot = bottomPivot) {
                        drawCircle(brush = bottomDome, radius = domeRadius, center = bottomPivot)
                    }
                    drawRoundRect(
                        brush = topCrescent,
                        topLeft = Offset(dp1, dp08),
                        size = Size((w - dp2).coerceAtLeast(0f), h * 0.28f),
                        cornerRadius = cornerObj
                    )
                    drawRoundRect(
                        brush = innerContour,
                        topLeft = Offset(dp2, dp2),
                        size = Size((w - dp4).coerceAtLeast(0f), (h - dp4).coerceAtLeast(0f)),
                        cornerRadius = innerCorner,
                        style = contourStroke
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Luminous optical rim highlight layer that softly illuminates during scroll (pure GPU alpha)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer { alpha = scrollLuminanceProvider() }
                .border(BorderStroke(1.1.dp, TopIslandRimActiveBrush), CircleShape)
        )

        content()
    }
}

/**
 * Floating Liquid Glass "Undo" Toast Pill:
 * - Floats smoothly above the bottom navigation bar with optical glass depth, luminous rim,
 *   live countdown bar, and one-tap Undo pill.
 */
@Composable
fun LiquidGlassUndoToast(
    banner: UndoBannerState?,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f)
        ) + fadeIn(tween(180)) + scaleIn(
            initialScale = 0.94f,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = 420f)
        ),
        exit = slideOutVertically(
            targetOffsetY = { it / 2 },
            animationSpec = tween(180, easing = FastOutSlowInEasing)
        ) + fadeOut(tween(160)) + scaleOut(
            targetScale = 0.95f,
            animationSpec = tween(160)
        ),
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 100.dp)
    ) {
        val currentBanner = banner ?: return@AnimatedVisibility
        val accentColor = when (currentBanner.actionType) {
            UndoActionType.DELETED -> Color(0xFFFF5268)
            UndoActionType.DUPLICATED -> Color(0xFF34D399)
            UndoActionType.SETTLED -> Color(0xFF00C853)
        }
        val statusIcon = when (currentBanner.actionType) {
            UndoActionType.DELETED -> Icons.Default.DeleteOutline
            UndoActionType.DUPLICATED -> Icons.Default.ContentCopy
            UndoActionType.SETTLED -> Icons.Default.Check
        }
        val undoAccent = Color(0xFF38BDF8)

        val progress = remember(currentBanner.id) { Animatable(1f) }
        LaunchedEffect(currentBanner.id) {
            progress.snapTo(1f)
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 4800, easing = LinearEasing)
            )
        }

        val shape = RoundedCornerShape(22.dp)
        val glassCore = Brush.verticalGradient(
            colors = listOf(
                Color(0xFF1A2434).copy(alpha = 0.92f),
                Color(0xFF0E1420).copy(alpha = 0.96f)
            )
        )
        val glassRim = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.44f),
                accentColor.copy(alpha = 0.34f),
                Color.White.copy(alpha = 0.14f)
            )
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = 16.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.70f),
                    spotColor = Color.Black.copy(alpha = 0.85f)
                )
                .clip(shape)
                .background(glassCore, shape)
                .border(BorderStroke(1.1.dp, glassRim), shape)
                .testTag("liquid_glass_undo_toast")
        ) {
            // Subtle top specular reflection sheen (cached brush)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val sheenBrush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = size.height * 0.48f
                        )
                        onDrawBehind {
                            drawRect(brush = sheenBrush)
                        }
                    }
            )

            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.18f))
                            .border(1.dp, accentColor.copy(alpha = 0.36f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = statusIcon,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = currentBanner.message,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Luminous Liquid Glass "Undo" Pill Button
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        undoAccent.copy(alpha = 0.30f),
                                        undoAccent.copy(alpha = 0.18f)
                                    )
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = undoAccent.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable(
                                role = Role.Button,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onUndo()
                                }
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .testTag("undo_toast_action_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Undo,
                                contentDescription = "Undo",
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Undo",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("undo_toast_dismiss_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Dismiss",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Live countdown hairline indicator at bottom edge of pill
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.5.dp)
                        .background(Color.White.copy(alpha = 0.06f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = progress.value.coerceIn(0f, 1f))
                            .height(2.5.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        accentColor.copy(alpha = 0.85f),
                                        undoAccent.copy(alpha = 0.90f)
                                    )
                                )
                            )
                    )
                }
            }
        }
    }
}

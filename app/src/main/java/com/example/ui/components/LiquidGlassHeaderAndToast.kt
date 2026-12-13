package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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

/**
 * Scroll-Aware Collapsing Top Bar with Apple-style Liquid Glass Frosted Backdrop:
 * - At rest (top of scroll): spacious branding with emblem, title, contextual subtitle, and PDF pill.
 * - When content scrolls underneath: compacts smoothly, fades out subtitle, reveals a luminous
 *   frosted translucent glass backdrop with specular top sheen and bottom hairline glow.
 */
@Composable
fun CollapsingFrostedTopBar(
    subtitle: String,
    isCollapsed: Boolean,
    onExportPdfClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val collapseProgress by animateFloatAsState(
        targetValue = if (isCollapsed) 1f else 0f,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "top_bar_collapse_progress"
    )
    val verticalPadding by animateDpAsState(
        targetValue = if (isCollapsed) 6.dp else 11.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "top_bar_vpad"
    )
    val emblemSize by animateDpAsState(
        targetValue = if (isCollapsed) 32.dp else 40.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "top_bar_emblem_size"
    )
    val emblemCorner by animateDpAsState(
        targetValue = if (isCollapsed) 9.dp else 12.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "top_bar_emblem_corner"
    )
    val pdfPillHeight by animateDpAsState(
        targetValue = if (isCollapsed) 34.dp else 38.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "top_bar_pdf_height"
    )
    val dividerColor by animateColorAsState(
        targetValue = if (isCollapsed) {
            Color.White.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.08f)
        },
        animationSpec = tween(durationMillis = 240),
        label = "top_bar_divider"
    )

    val titleFontSize = (19f - 2f * collapseProgress).sp

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("collapsing_top_bar")
    ) {
        // Frosted Glass Backdrop Surface (transitions smoothly from solid midnight to frosted liquid glass)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF0E141F).copy(alpha = 1f - 0.10f * collapseProgress),
                            Color(0xFF0B111C).copy(alpha = 1f - 0.16f * collapseProgress)
                        )
                    )
                )
        )

        // Luminous optical frost sheen that appears smoothly when content scrolls underneath
        if (collapseProgress > 0.01f) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height

                // Top-edge frosted sky/white refraction wash
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.08f * collapseProgress),
                            Color(0xFF38BDF8).copy(alpha = 0.04f * collapseProgress),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h
                    )
                )

                // Soft central frosted specular highlight along lower rim
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.07f * collapseProgress),
                            Color(0xFFD8ECFF).copy(alpha = 0.09f * collapseProgress),
                            Color.White.copy(alpha = 0.07f * collapseProgress),
                            Color.Transparent
                        )
                    ),
                    topLeft = Offset(0f, h - 2.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(w, 2.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = verticalPadding),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(emblemSize)
                            .clip(RoundedCornerShape(emblemCorner))
                            .background(Color(0xFF111A2B))
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF38BDF8).copy(alpha = 0.55f),
                                        Color.White.copy(alpha = 0.14f)
                                    )
                                ),
                                shape = RoundedCornerShape(emblemCorner)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.paisa_app_icon_1795088252077),
                            contentDescription = "Paisa",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .scale(1.38f)
                        )
                    }

                    Spacer(modifier = Modifier.width(if (isCollapsed) 10.dp else 12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Paisa",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = titleFontSize,
                                letterSpacing = (-0.3).sp
                            ),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                        AnimatedVisibility(
                            visible = !isCollapsed,
                            enter = expandVertically(tween(200)) + fadeIn(tween(200)),
                            exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
                        ) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                LiquidGlassActionPill(
                    onClick = onExportPdfClick,
                    cornerRadius = 19.dp,
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(pdfPillHeight)
                        .testTag("top_bar_export_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.PictureAsPdf,
                        contentDescription = "Export Statement (PDF)",
                        tint = Color(0xFF38BDF8),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "PDF",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(dividerColor)
            )
        }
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
            .padding(start = 16.dp, end = 16.dp, bottom = 92.dp)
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
            // Subtle top specular reflection sheen
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.48f
                    )
                )
            }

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

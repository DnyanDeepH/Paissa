package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.CategorySpending
import com.example.util.FormatCache
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min

enum class ChartStyle(val label: String, val icon: ImageVector, val tag: String) {
    DONUT("Donut", Icons.Default.DonutLarge, "chart_style_donut"),
    BARS("Bars", Icons.Default.BarChart, "chart_style_bars")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaisaDonutChart(
    categorySpendings: List<CategorySpending>,
    totalExpense: Double,
    currencySymbol: String = "₹",
    modifier: Modifier = Modifier
) {
    var selectedIndex by remember(categorySpendings) { mutableStateOf<Int?>(null) }
    var chartStyle by rememberSaveable { mutableStateOf(ChartStyle.DONUT) }
    var hasAnimatedOnce by rememberSaveable { mutableStateOf(false) }
    var lastAnimatedStyle by rememberSaveable { mutableStateOf(ChartStyle.DONUT) }
    val animatedProgress = remember { Animatable(if (hasAnimatedOnce) 1f else 0f) }
    val haptic = LocalHapticFeedback.current
    val animTotalExpense = rememberAnimatedDouble(totalExpense)
    val selectedStrokeBoost by animateFloatAsState(
        targetValue = if (selectedIndex != null) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f),
        label = "donut_selected_boost"
    )

    LaunchedEffect(chartStyle) {
        if (!hasAnimatedOnce || lastAnimatedStyle != chartStyle) {
            hasAnimatedOnce = true
            lastAnimatedStyle = chartStyle
            animatedProgress.snapTo(0f)
            animatedProgress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.80f, stiffness = 170f)
            )
        }
    }

    val isEmptyData = categorySpendings.isEmpty() || totalExpense <= 0.0
    val innerBg = Color(0xFF0F151F)
    val trackBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Apple-style Sliding Liquid Glass 2-Way Chart Mode Switcher (Donut | Bars)
        val styleItems = remember {
            ChartStyle.entries.map { style ->
                LiquidGlassSegmentItem(
                    label = style.label,
                    tintColor = Color(0xFF38BDF8),
                    icon = style.icon,
                    testTag = style.tag
                )
            }
        }
        LiquidGlassSegmentedControl(
            items = styleItems,
            selectedIndex = ChartStyle.entries.indexOf(chartStyle).coerceAtLeast(0),
            onSelect = { idx ->
                val target = ChartStyle.entries.getOrNull(idx) ?: ChartStyle.DONUT
                if (target != chartStyle) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    chartStyle = target
                }
            },
            height = 42.dp,
            cornerRadius = 14.dp,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        // Chart Stage Container
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = innerBg,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
            modifier = Modifier
                .fillMaxWidth()
                .height(232.dp)
        ) {
            AnimatedContent(
                targetState = chartStyle,
                transitionSpec = {
                    (fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = tween(220))) togetherWith
                        (fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150)))
                },
                label = "chart_style_transition"
            ) { currentStyle ->
            when (currentStyle) {
                ChartStyle.DONUT -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(
                            modifier = Modifier
                                .size(204.dp)
                                .pointerInput(categorySpendings, isEmptyData) {
                                    if (!isEmptyData) {
                                        detectTapGestures { offset ->
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            val dx = offset.x - cx
                                            val dy = offset.y - cy
                                            val dist = hypot(dx, dy)
                                            val outerR = min(cx, cy)
                                            val innerR = outerR * 0.45f

                                            if (dist < innerR) {
                                                // Tapping center resets selection
                                                if (selectedIndex != null) {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    selectedIndex = null
                                                }
                                            } else {
                                                var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat()
                                                if (deg < 0f) deg += 360f
                                                val fromTop = (deg + 90f) % 360f

                                                var cumulative = 0f
                                                var tapped: Int? = null
                                                for ((idx, item) in categorySpendings.withIndex()) {
                                                    val sweep = item.percentage * 360f
                                                    if (fromTop in cumulative..(cumulative + sweep)) {
                                                        tapped = idx
                                                        break
                                                    }
                                                    cumulative += sweep
                                                }
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedIndex = if (selectedIndex == tapped) null else tapped
                                            }
                                        }
                                    }
                                }
                        ) {
                            val progress = animatedProgress.value.coerceIn(0f, 1.02f)
                            val baseStroke = 22.dp.toPx()
                            val selectedStroke = (22f + 5.5f * selectedStrokeBoost).dp.toPx()
                            val inset = 28.dp.toPx() / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                            val arcTopLeft = Offset(inset, inset)

                            // Subtle inner concentric guide ring
                            drawCircle(
                                color = Color.White.copy(alpha = 0.05f),
                                radius = (arcSize.width / 2f) - baseStroke / 2f - 8.dp.toPx(),
                                style = Stroke(width = 1.dp.toPx())
                            )

                            if (isEmptyData) {
                                // Clean institutional empty ring (no noisy fake rainbow slices)
                                drawArc(
                                    color = Color(0xFF1F2B3B),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = baseStroke, cap = StrokeCap.Butt)
                                )
                                drawArc(
                                    color = Color(0xFF334155).copy(alpha = 0.7f),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(
                                        width = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                    )
                                )
                            } else {
                                // Subtle background ring track
                                drawArc(
                                    color = Color(0xFF1B2432),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = arcTopLeft,
                                    size = arcSize,
                                    style = Stroke(width = baseStroke, cap = StrokeCap.Butt)
                                )

                                val hasMultiple = categorySpendings.size > 1
                                val gapDeg = if (hasMultiple) 3.2f else 0f
                                var startAngle = -90f

                                categorySpendings.forEachIndexed { index, item ->
                                    val fullSweep = item.percentage * 360f
                                    val animatedSweep = fullSweep * progress
                                    val isSelected = selectedIndex == index
                                    val isDimmed = selectedIndex != null && !isSelected

                                    if (animatedSweep > 0.6f) {
                                        val effectiveSweep = if (hasMultiple) {
                                            (animatedSweep - gapDeg).coerceAtLeast(1.2f)
                                        } else {
                                            animatedSweep
                                        }
                                        val effectiveStart = startAngle + (if (hasMultiple) gapDeg / 2f else 0f)
                                        val sliceColor = if (isDimmed) item.color.copy(alpha = 0.35f) else item.color

                                        if (isSelected) {
                                            // Subtle precision highlight halo behind selected slice
                                            drawArc(
                                                color = item.color.copy(alpha = 0.22f),
                                                startAngle = effectiveStart,
                                                sweepAngle = effectiveSweep,
                                                useCenter = false,
                                                topLeft = arcTopLeft,
                                                size = arcSize,
                                                style = Stroke(width = selectedStroke + 6.dp.toPx(), cap = StrokeCap.Butt)
                                            )
                                        }

                                        drawArc(
                                            color = sliceColor,
                                            startAngle = effectiveStart,
                                            sweepAngle = effectiveSweep,
                                            useCenter = false,
                                            topLeft = arcTopLeft,
                                            size = arcSize,
                                            style = Stroke(
                                                width = if (isSelected) selectedStroke else baseStroke,
                                                cap = StrokeCap.Butt
                                            )
                                        )
                                    }
                                    startAngle += fullSweep
                                }
                            }
                        }

                        // Crisp Center Readout inside the Donut
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 36.dp)
                        ) {
                            if (isEmptyData) {
                                Text(
                                    text = "${currencySymbol}0",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFE2E8F0)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "No expenses yet",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedText,
                                    textAlign = TextAlign.Center
                                )
                            } else if (selectedIndex != null && selectedIndex!! in categorySpendings.indices) {
                                val item = categorySpendings[selectedIndex!!]
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(item.color)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = item.categoryName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFCBD5E1),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$currencySymbol${FormatCache.formatCurrencyWhole(item.totalAmount)}",
                                    style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Text(
                                    text = "${(item.percentage * 100).toInt()}% of spend",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = item.color
                                )
                            } else {
                                Text(
                                    text = "TOTAL SPENT",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                    color = mutedText
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$currencySymbol${FormatCache.formatCurrencyWhole(animTotalExpense)}",
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontSize = 21.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${categorySpendings.size} ${if (categorySpendings.size == 1) "category" else "categories"}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = mutedText
                                )
                            }
                        }
                    }
                }

                ChartStyle.BARS -> {
                    val topCategories = remember(categorySpendings) { categorySpendings.take(6) }
                    val maxCatAmount = remember(topCategories) {
                        (topCategories.maxOfOrNull { it.totalAmount } ?: 0.0).coerceAtLeast(1.0)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp, vertical = 16.dp)
                    ) {
                        // Subtle Horizontal Reference Gridlines
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp)
                                .align(Alignment.TopCenter)
                        ) {
                            val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                            val lineYs = listOf(0.15f, 0.55f, 0.95f)
                            lineYs.forEach { frac ->
                                val y = size.height * frac
                                drawLine(
                                    color = Color.White.copy(alpha = 0.07f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = if (frac < 0.9f) dash else null
                                )
                            }
                        }

                        if (isEmptyData) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.BarChart,
                                    contentDescription = null,
                                    tint = Color(0xFF475569),
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "No spending data for this period",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium,
                                    color = mutedText
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                topCategories.forEachIndexed { idx, item ->
                                    val isSelected = selectedIndex == idx
                                    val isDimmed = selectedIndex != null && !isSelected
                                    val ratio = (item.totalAmount / maxCatAmount).toFloat()
                                    val barBrush = remember(item.color, isDimmed) {
                                        Brush.verticalGradient(
                                            colors = if (isDimmed) {
                                                listOf(
                                                    item.color.copy(alpha = 0.35f),
                                                    item.color.copy(alpha = 0.20f)
                                                )
                                            } else {
                                                listOf(
                                                    item.color,
                                                    item.color.copy(alpha = 0.65f)
                                                )
                                            }
                                        )
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                selectedIndex = if (selectedIndex == idx) null else idx
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Text(
                                            text = "${(item.percentage * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) Color.White else mutedText,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.height(5.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(24.dp)
                                                .height(130.dp)
                                                .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                                                .drawBehind {
                                                    val frac = (ratio * animatedProgress.value).coerceIn(0.08f, 1f)
                                                    val barH = size.height * frac
                                                    val topY = size.height - barH
                                                    val cr = 7.dp.toPx().coerceAtMost(barH * 0.5f)
                                                    drawRoundRect(
                                                        brush = barBrush,
                                                        topLeft = Offset(0f, topY),
                                                        size = Size(size.width, barH + cr),
                                                        cornerRadius = CornerRadius(cr, cr)
                                                    )
                                                }
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = item.categoryName.substringBefore(" "),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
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

        if (!isEmptyData) {
            Spacer(modifier = Modifier.height(12.dp))

            // Selected Category Callout Strip (especially helpful in Bars mode)
            if (selectedIndex != null && selectedIndex!! in categorySpendings.indices) {
                val item = categorySpendings[selectedIndex!!]
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = item.color.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, item.color.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(item.color)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        Text(
                            text = "$currencySymbol${FormatCache.formatCurrencyWhole(item.totalAmount)}  •  ${(item.percentage * 100).toInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Clean Interactive Legend Chips
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categorySpendings.forEachIndexed { index, item ->
                    val isSelected = selectedIndex == index
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) item.color.copy(alpha = 0.22f) else trackBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 1.dp,
                            color = if (isSelected) item.color else subtleBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedIndex = if (selectedIndex == index) null else index
                            }
                            .testTag("chart_legend_${item.categoryName.replace(" ", "_").lowercase()}")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(item.color)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = item.categoryName,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${(item.percentage * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TransactionEntity
import com.example.ui.viewmodel.CategorySpending
import com.example.util.FormatCache
import java.util.Calendar

private val RankingCardShape = RoundedCornerShape(18.dp)
private val RankingIconShape = RoundedCornerShape(11.dp)
private val RankingBadgeShape = RoundedCornerShape(6.dp)
private val RankingProgressShape = RoundedCornerShape(3.dp)

@Composable
fun ExpandableCategoryRankingCard(
    rank: Int,
    category: CategorySpending,
    categoryTransactions: List<TransactionEntity>,
    accountNamesById: Map<Long, String>,
    selectedDateMillis: Long,
    currencySymbol: String,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF0F151F)
    val trackBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
        label = "cat_card_press_scale"
    )
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 380f),
        label = "cat_chevron_rotation"
    )
    val animProgress by animateFloatAsState(
        targetValue = category.percentage.coerceIn(0.02f, 1f),
        animationSpec = spring(dampingRatio = 0.80f, stiffness = 260f),
        label = "cat_share_progress"
    )

    val formattedCatAmount = remember(category.totalAmount, currencySymbol) {
        "$currencySymbol${FormatCache.formatCurrencyWhole(category.totalAmount)}"
    }

    val topEntries = remember(isExpanded, categoryTransactions) {
        if (!isExpanded) emptyList()
        else categoryTransactions
            .sortedWith(compareByDescending<TransactionEntity> { it.amount }.thenByDescending { it.timestamp })
            .take(3)
    }

    // Build daily spending series lazily only when expanded
    val sparklineData = remember(isExpanded, categoryTransactions, selectedDateMillis) {
        if (!isExpanded) return@remember null
        val cal = Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH)
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val monthShort = FormatCache.formatMonthShort(cal.timeInMillis)
        val buckets = DoubleArray(daysInMonth)
        for (tx in categoryTransactions) {
            cal.timeInMillis = tx.timestamp
            if (cal.get(Calendar.YEAR) == year && cal.get(Calendar.MONTH) == month) {
                val idx = (cal.get(Calendar.DAY_OF_MONTH) - 1).coerceIn(0, daysInMonth - 1)
                buckets[idx] += tx.amount
            }
        }
        val peakVal = buckets.maxOrNull() ?: 0.0
        val peakIdx = buckets.indices.maxByOrNull { buckets[it] } ?: 0
        Triple(buckets, peakVal, "${peakIdx + 1} $monthShort" to peakIdx)
    }

    val borderColor = if (isExpanded) {
        category.color.copy(alpha = 0.42f)
    } else {
        Color.White.copy(alpha = 0.10f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RankingCardShape)
            .background(cardBg, RankingCardShape)
            .border(BorderStroke(1.dp, borderColor), RankingCardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleExpand()
            }
            .padding(14.dp)
            .testTag("cat_ranking_${category.categoryName.replace(" ", "_").lowercase()}")
    ) {
        // Main Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "#$rank",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = if (isExpanded) category.color else mutedText,
                    modifier = Modifier.width(24.dp)
                )
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RankingIconShape)
                        .background(category.color.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                if (!category.emoji.isNullOrBlank()) {
                    Text(
                        text = category.emoji,
                        fontSize = 19.sp
                    )
                } else {
                    Icon(
                        imageVector = category.icon,
                        contentDescription = category.categoryName,
                        tint = category.color,
                        modifier = Modifier.size(19.dp)
                    )
                }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.categoryName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${category.transactionCount} ${if (category.transactionCount == 1) "entry" else "entries"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formattedCatAmount,
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(2.dp))
                Box(
                    modifier = Modifier
                        .clip(RankingBadgeShape)
                        .background(category.color.copy(alpha = 0.16f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "${(category.percentage * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = category.color,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) "Collapse details" else "Expand details",
                tint = if (isExpanded) category.color else mutedText,
                modifier = Modifier
                    .size(18.dp)
                    .graphicsLayer { rotationZ = chevronRotation }
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Spring-animated rounded share progress bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RankingProgressShape)
                .background(trackBg)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .graphicsLayer {
                        scaleX = animProgress
                        transformOrigin = TransformOrigin(0f, 0.5f)
                    }
                    .clip(RankingProgressShape)
                    .background(category.color)
            )
        }

        // Smooth Inline Expanded Detail: Daily Sparkline + Top 3 Entries + View All Shortcut
        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(180)) + expandVertically(
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 320f),
                expandFrom = Alignment.Top
            ),
            exit = fadeOut(tween(110)) + shrinkVertically(
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 380f),
                shrinkTowards = Alignment.Top
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp)
            ) {
                HorizontalDivider(color = subtleBorder)
                Spacer(modifier = Modifier.height(12.dp))

                // 1. Mini Daily Trend Sparkline
                val spark = sparklineData
                if (spark != null) {
                val (buckets, peakVal, peakMeta) = spark
                val (peakDateLabel, peakDayIndex) = peakMeta
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Monthly Trend",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = if (peakVal > 0.0) {
                                    "Peak $currencySymbol${FormatCache.formatCurrencyWhole(peakVal)} • $peakDateLabel"
                                } else {
                                    "No trend data"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = category.color,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        CategorySparkline(
                            values = buckets,
                            peakIndex = peakDayIndex,
                            lineColor = category.color,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                        )
                    }
                }
                }

                // 2. Top 3 Entries inside this category
                if (topEntries.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (topEntries.size == 1) "Top Entry" else "Top ${topEntries.size} Entries",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = mutedText,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        topEntries.forEach { tx ->
                            val title = tx.note.takeIf { it.isNotBlank() } ?: tx.category
                            val accName = accountNamesById[tx.accountId].orEmpty()
                            val dateStr = FormatCache.formatDayMonth(tx.timestamp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(innerBg.copy(alpha = 0.78f))
                                    .border(
                                        BorderStroke(1.dp, Color.White.copy(alpha = 0.05f)),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(category.color.copy(alpha = 0.85f))
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Medium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (accName.isNotBlank()) "$accName • $dateStr" else dateStr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "$currencySymbol${FormatCache.formatCurrencyWhole(tx.amount)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // 3. Quick action to inspect all entries in Overview
                Spacer(modifier = Modifier.height(12.dp))
                FrostedGlassButton(
                    onClick = onViewAllClick,
                    accentColor = category.color,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("view_cat_in_overview_${category.categoryName.replace(" ", "_").lowercase()}")
                ) {
                    Text(
                        text = "View all in Overview",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun CategorySparkline(
    values: DoubleArray,
    peakIndex: Int,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val padTop = 6.dp.toPx()
            val padBottom = 4.dp.toPx()
            val usableH = (h - padTop - padBottom).coerceAtLeast(1f)
            val maxVal = (values.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
            val count = values.size.coerceAtLeast(2)
            val stepX = w / (count - 1).toFloat()

            val points = Array(values.size) { i ->
                val normY = (values[i] / maxVal).toFloat().coerceIn(0f, 1f)
                Offset(
                    x = i * stepX,
                    y = padTop + usableH * (1f - normY)
                )
            }

            val linePath = Path()
            val areaPath = Path()
            if (points.isNotEmpty()) {
                linePath.moveTo(points[0].x, points[0].y)
                areaPath.moveTo(points[0].x, h - padBottom)
                areaPath.lineTo(points[0].x, points[0].y)
                for (i in 0 until points.lastIndex) {
                    val p0 = points[i]
                    val p1 = points[i + 1]
                    val midX = (p0.x + p1.x) * 0.5f
                    linePath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                    areaPath.cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                }
                val last = points.last()
                areaPath.lineTo(last.x, h - padBottom)
                areaPath.close()
            }

            val areaBrush = Brush.verticalGradient(
                colors = listOf(
                    lineColor.copy(alpha = 0.34f),
                    lineColor.copy(alpha = 0.04f),
                    Color.Transparent
                ),
                startY = padTop,
                endY = h
            )
            val lineStroke = Stroke(
                width = 2.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val baselineY = h - padBottom
            val peakPt = points.getOrNull(peakIndex)?.takeIf { (values.getOrNull(peakIndex) ?: 0.0) > 0.0 }
            val dotOuterRadius = 5.dp.toPx()
            val dotInnerRadius = 2.6.dp.toPx()

            onDrawBehind {
                // Soft baseline rule
                drawLine(
                    color = Color.White.copy(alpha = 0.08f),
                    start = Offset(0f, baselineY),
                    end = Offset(w, baselineY),
                    strokeWidth = 1.dp.toPx()
                )
                if (points.size >= 2) {
                    drawPath(path = areaPath, brush = areaBrush)
                    drawPath(path = linePath, color = lineColor, style = lineStroke)
                }
                peakPt?.let { pt ->
                    drawCircle(
                        color = lineColor.copy(alpha = 0.30f),
                        radius = dotOuterRadius,
                        center = pt
                    )
                    drawCircle(
                        color = Color.White,
                        radius = dotInnerRadius,
                        center = pt
                    )
                }
            }
        }
    )
}

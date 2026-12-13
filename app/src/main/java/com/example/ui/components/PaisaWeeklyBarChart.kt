package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.DailySpending
import com.example.util.FormatCache
import java.util.Locale

private val HighlightedWeeklyBarBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF38BDF8), Color(0xFF0284C7))
)
private val MutedWeeklyBarBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF64748B), Color(0xFF475569))
)
private val WeeklyBarShape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
private val WeeklyTrackShape = RoundedCornerShape(6.dp)

@Composable
fun PaisaWeeklyBarChart(
    trends: List<DailySpending>,
    currencySymbol: String = "₹",
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var selectedDayIndex by remember(trends) { mutableStateOf<Int?>(null) }
    var isEntered by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!isEntered) {
            isEntered = true
        }
    }

    val weekTotal = remember(trends) { trends.sumOf { it.amount } }
    val animWeekTotal = rememberAnimatedDouble(weekTotal)
    val dailyAvg = remember(trends) {
        if (trends.isEmpty()) 0.0 else weekTotal / trends.size
    }
    val animDailyAvg = rememberAnimatedDouble(dailyAvg)
    val maxAmount = remember(trends) {
        val max = trends.maxOfOrNull { it.amount } ?: 0.0
        if (max <= 0.0) 1000.0 else max
    }

    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF0F151F)
    val trackBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)
    val skyAccent = Color(0xFF38BDF8)
    val skyDeep = Color(0xFF0284C7)

    val selectedDay = selectedDayIndex?.let { trends.getOrNull(it) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, subtleBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Last 7 Days",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Avg $currencySymbol${FormatCache.formatCurrencyWhole(animDailyAvg)}/day",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = mutedText
                    )
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedDay != null) skyAccent.copy(alpha = 0.16f) else trackBg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (selectedDay != null) skyAccent.copy(alpha = 0.45f) else subtleBorder
                    )
                ) {
                    Text(
                        text = if (selectedDay != null) {
                            "${selectedDay.dayLabel}: $currencySymbol${FormatCache.formatCurrencyWhole(selectedDay.amount)}"
                        } else {
                            "$currencySymbol${FormatCache.formatCurrencyWhole(animWeekTotal)} total"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = if (selectedDay != null) skyAccent else Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Chart Stage
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = innerBg,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    // Horizontal dashed reference lines aligned with bar plot area (cached PathEffect)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(96.dp)
                            .padding(top = 18.dp)
                            .drawWithCache {
                                val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                                val strokePx = 1.dp.toPx()
                                val subtleLine = Color.White.copy(alpha = 0.06f)
                                val baseLine = Color.White.copy(alpha = 0.10f)
                                onDrawBehind {
                                    drawLine(subtleLine, Offset(0f, 0f), Offset(size.width, 0f), strokePx, pathEffect = dash)
                                    val midY = size.height * 0.5f
                                    drawLine(subtleLine, Offset(0f, midY), Offset(size.width, midY), strokePx, pathEffect = dash)
                                    drawLine(baseLine, Offset(0f, size.height), Offset(size.width, size.height), strokePx)
                                }
                            }
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        trends.forEachIndexed { index, day ->
                            val targetFraction = if (isEntered && maxAmount > 0 && day.amount > 0) {
                                (day.amount / maxAmount).toFloat().coerceIn(0.07f, 1f)
                            } else {
                                0f
                            }
                            val animatedFraction by animateFloatAsState(
                                targetValue = targetFraction,
                                animationSpec = spring(
                                    dampingRatio = 0.72f,
                                    stiffness = 240f
                                ),
                                label = "weekly_bar_$index"
                            )
                            val isToday = day.isToday
                            val isSelected = selectedDayIndex == index
                            val isHighlighted = isSelected || (selectedDayIndex == null && isToday)

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedDayIndex = if (selectedDayIndex == index) null else index
                                    }
                                    .padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                // Value label above non-zero bar
                                Box(
                                    modifier = Modifier.height(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (day.amount > 0) {
                                        val compactLabel = when {
                                            day.amount >= 100000 -> "${(day.amount / 100000).toInt()}L"
                                            day.amount >= 1000 -> {
                                                val k = day.amount / 1000.0
                                                if (k >= 10) "${k.toInt()}k" else String.format(Locale.US, "%.1fk", k)
                                            }
                                            else -> day.amount.toInt().toString()
                                        }
                                        Text(
                                            text = compactLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = if (isHighlighted) skyAccent else mutedText,
                                            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                // Bar column container
                                Box(
                                    modifier = Modifier
                                        .width(20.dp)
                                        .height(86.dp),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    // Subtle slim track
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(86.dp)
                                            .clip(WeeklyTrackShape)
                                            .background(trackBg.copy(alpha = 0.55f))
                                    )

                                    // Smoothly morphed bar or subtle baseline tick for ₹0 days
                                    if (animatedFraction > 0.01f) {
                                        val effectiveHeight = (86f * animatedFraction).coerceAtLeast(4f)
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(effectiveHeight.dp)
                                                .clip(WeeklyBarShape)
                                                .background(
                                                    if (isHighlighted) HighlightedWeeklyBarBrush
                                                    else MutedWeeklyBarBrush
                                                )
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(3.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(
                                                    if (isHighlighted) skyAccent.copy(alpha = 0.55f)
                                                    else Color(0xFF334155)
                                                )
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = day.dayLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    color = if (isHighlighted) Color.White else mutedText,
                                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )

                                Spacer(modifier = Modifier.height(3.dp))

                                // Subtle indicator dot for Today
                                Box(
                                    modifier = Modifier
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .background(if (isToday) skyAccent else Color.Transparent)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

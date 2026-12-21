package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.util.FormatCache
import java.util.Calendar

private val HeatmapCardShape = RoundedCornerShape(22.dp)
private val HeatmapTileShape = RoundedCornerShape(7.dp)
private val HeatmapLegendShape = RoundedCornerShape(3.dp)
private val HeatmapWeekdayLabels = listOf("M", "T", "W", "T", "F", "S", "S")

// 5-tier Midnight Slate intensity ramp matching Paisa's sky-to-coral accent palette
private val HeatLevel0 = Color(0xFF1A2230)
private val HeatLevel1 = Color(0xFF1E3A5F)
private val HeatLevel2 = Color(0xFF0284C7)
private val HeatLevel3 = Color(0xFFFF8A3D)
private val HeatLevel4 = Color(0xFFFF3D57)
private val HeatFuture = Color(0xFF141B26)

private data class HeatmapDayData(
    val dayOfMonth: Int,
    val totalSpend: Double,
    val entryCount: Int,
    val topCategory: String?,
    val topCategoryAmount: Double,
    val topCategoryColor: Color?,
    val isToday: Boolean,
    val isFuture: Boolean,
    val dateLabel: String
)

@Composable
fun PaisaSpendingHeatmap(
    monthTransactions: List<TransactionEntity>,
    selectedDateMillis: Long,
    currencySymbol: String = "₹",
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF0F151F)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)
    val incomeHighlight = Color(0xFF69F0AE)
    val coralAccent = Color(0xFFFF5A6E)

    // Precompute calendar grid metadata and per-day expense aggregations for the selected month
    val monthData = remember(monthTransactions, selectedDateMillis) {
        val monthCal = Calendar.getInstance().apply {
            timeInMillis = selectedDateMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val year = monthCal.get(Calendar.YEAR)
        val monthZeroBased = monthCal.get(Calendar.MONTH)
        val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val monthStartMs = monthCal.timeInMillis
        val monthShort = FormatCache.formatMonthShort(monthStartMs)
        val monthYearLabel = FormatCache.formatMonthYearShort(monthStartMs)

        // Monday = 0, Tuesday = 1, ..., Sunday = 6
        val firstDayOfWeek = monthCal.get(Calendar.DAY_OF_WEEK)
        val leadingEmptySlots = (firstDayOfWeek - Calendar.MONDAY + 7) % 7

        val todayCal = Calendar.getInstance()
        val isCurrentMonth = todayCal.get(Calendar.YEAR) == year &&
            todayCal.get(Calendar.MONTH) == monthZeroBased
        val todayDay = todayCal.get(Calendar.DAY_OF_MONTH)
        val isFutureMonth = year > todayCal.get(Calendar.YEAR) ||
            (year == todayCal.get(Calendar.YEAR) && monthZeroBased > todayCal.get(Calendar.MONTH))

        val byDay = HashMap<Int, MutableList<TransactionEntity>>()
        val reusableCal = todayCal
        for (tx in monthTransactions) {
            if (tx.type != TransactionType.EXPENSE.name) continue
            reusableCal.timeInMillis = tx.timestamp
            if (reusableCal.get(Calendar.YEAR) == year && reusableCal.get(Calendar.MONTH) == monthZeroBased) {
                val dom = reusableCal.get(Calendar.DAY_OF_MONTH)
                byDay.getOrPut(dom) { mutableListOf() }.add(tx)
            }
        }

        val days = (1..daysInMonth).map { dom ->
            val dayTx = byDay[dom].orEmpty()
            var total = 0.0
            var topCatName: String? = null
            var topCatAmount = 0.0
            if (dayTx.isNotEmpty()) {
                val catTotals = HashMap<String, Double>()
                for (tx in dayTx) {
                    total += tx.amount
                    val next = (catTotals[tx.category] ?: 0.0) + tx.amount
                    catTotals[tx.category] = next
                    if (next > topCatAmount) {
                        topCatAmount = next
                        topCatName = tx.category
                    }
                }
            }
            val topCatColor = topCatName?.let { catName ->
                DefaultCategories.getCategory(catName, TransactionType.EXPENSE).color
            }
            reusableCal.set(year, monthZeroBased, dom, 12, 0, 0)
            val isFuture = isFutureMonth || (isCurrentMonth && dom > todayDay)
            HeatmapDayData(
                dayOfMonth = dom,
                totalSpend = total,
                entryCount = dayTx.size,
                topCategory = topCatName,
                topCategoryAmount = topCatAmount,
                topCategoryColor = topCatColor,
                isToday = isCurrentMonth && dom == todayDay,
                isFuture = isFuture,
                dateLabel = FormatCache.formatDayHeaderShort(reusableCal.timeInMillis)
            )
        }

        val maxSpend = days.maxOfOrNull { it.totalSpend } ?: 0.0
        val peakDay = days.filter { it.totalSpend > 0.0 }.maxByOrNull { it.totalSpend }
        val noSpendDays = days.count { !it.isFuture && it.totalSpend <= 0.0 }
        val elapsedDays = days.count { !it.isFuture }

        object {
            val monthYearKey = "$year-$monthZeroBased"
            val monthLabel = monthYearLabel
            val monthShortName = monthShort
            val leadingSlots = leadingEmptySlots
            val dayList = days
            val peakAmount = maxSpend
            val peak = peakDay
            val zeroDays = noSpendDays
            val elapsed = elapsedDays
        }
    }

    var selectedDayOfMonth by remember(monthData.monthYearKey) {
        mutableStateOf<Int?>(null)
    }

    val selectedDay = selectedDayOfMonth?.let { dom ->
        monthData.dayList.getOrNull(dom - 1)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("spending_heatmap_card"),
        shape = HeatmapCardShape,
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
                        text = "Spending Heatmap",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap any day to inspect activity",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }

                // Compact intensity legend
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(innerBg)
                        .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Less",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = mutedText
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    listOf(HeatLevel0, HeatLevel1, HeatLevel2, HeatLevel3, HeatLevel4).forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(HeatmapLegendShape)
                                .background(c)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "More",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = mutedText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Quick Insights Strip: No-spend days & Peak day
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(incomeHighlight)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = if (monthData.elapsed == 0) {
                                "Upcoming month"
                            } else {
                                "${monthData.zeroDays} no-spend ${if (monthData.zeroDays == 1) "day" else "days"}"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFE2E8F0),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = if (monthData.peak != null) HeatLevel3 else mutedText,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = if (monthData.peak != null) {
                                "Peak ${monthData.peak.dayOfMonth} ${monthData.monthShortName} • $currencySymbol${FormatCache.formatCurrencyWhole(monthData.peak.totalSpend)}"
                            } else {
                                "No peak yet"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.SemiBold,
                            color = if (monthData.peak != null) Color.White else mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Weekday Header Row (Mon -> Sun)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                HeatmapWeekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = mutedText.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Calendar Heatmap Grid
            val totalCells = monthData.leadingSlots + monthData.dayList.size
            val rowCount = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                for (rowIdx in 0 until rowCount) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        for (colIdx in 0 until 7) {
                            val cellIdx = rowIdx * 7 + colIdx
                            val dayIdx = cellIdx - monthData.leadingSlots
                            val day = monthData.dayList.getOrNull(dayIdx)

                            if (day == null) {
                                Spacer(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                )
                            } else {
                                val tileColor = heatColorForAmount(
                                    amount = day.totalSpend,
                                    maxAmount = monthData.peakAmount,
                                    isFuture = day.isFuture
                                )
                                val isSelected = selectedDayOfMonth == day.dayOfMonth
                                val interactionSource = remember { MutableInteractionSource() }
                                val isPressed by interactionSource.collectIsPressedAsState()
                                val tileScale by animateFloatAsState(
                                    targetValue = when {
                                        isPressed -> 0.90f
                                        isSelected -> 1.07f
                                        else -> 1f
                                    },
                                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 480f),
                                    label = "heatmap_tile_scale"
                                )
                                val textColor = when {
                                    isSelected -> Color.White
                                    day.isFuture -> mutedText.copy(alpha = 0.34f)
                                    day.totalSpend > 0.0 -> Color.White.copy(alpha = 0.94f)
                                    else -> mutedText.copy(alpha = 0.72f)
                                }
                                val borderColor = when {
                                    isSelected -> Color.White.copy(alpha = 0.95f)
                                    day.isToday -> Color(0xFF38BDF8).copy(alpha = 0.85f)
                                    day.isFuture -> Color.White.copy(alpha = 0.02f)
                                    day.totalSpend <= 0.0 -> Color.White.copy(alpha = 0.05f)
                                    else -> Color.White.copy(alpha = 0.14f)
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .graphicsLayer {
                                            scaleX = tileScale
                                            scaleY = tileScale
                                        }
                                        .clip(HeatmapTileShape)
                                        .background(tileColor, HeatmapTileShape)
                                        .border(
                                            width = if (isSelected || day.isToday) 1.5.dp else 1.dp,
                                            color = borderColor,
                                            shape = HeatmapTileShape
                                        )
                                        .semantics {
                                            contentDescription = "${day.dateLabel}, " + if (day.totalSpend > 0.0) {
                                                "spent $currencySymbol${FormatCache.formatCurrencyWhole(day.totalSpend)}"
                                            } else {
                                                "no spending"
                                            }
                                        }
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            selectedDayOfMonth = if (isSelected) null else day.dayOfMonth
                                        }
                                        .testTag("heatmap_day_${day.dayOfMonth}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        fontWeight = if (isSelected || day.isToday || day.totalSpend > 0.0) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        color = textColor,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Smooth Inline Day Inspector Strip
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = innerBg,
                border = BorderStroke(
                    1.dp,
                    if (selectedDay != null) {
                        (selectedDay.topCategoryColor ?: Color(0xFF38BDF8)).copy(alpha = 0.35f)
                    } else {
                        Color.White.copy(alpha = 0.06f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("heatmap_detail_strip")
            ) {
                AnimatedContent(
                    targetState = selectedDay,
                    transitionSpec = {
                        fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                    },
                    label = "heatmap_selected_detail"
                ) { day ->
                    if (day == null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = mutedText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = monthData.monthLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                            Text(
                                text = "Select a tile to view details",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedText
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = day.dateLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    if (day.isToday) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(Color(0xFF38BDF8).copy(alpha = 0.20f))
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "Today",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF7DD3FC)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                if (day.totalSpend > 0.0) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(day.topCategoryColor ?: coralAccent)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "Top: ${day.topCategory ?: "Expense"} • ${day.entryCount} ${if (day.entryCount == 1) "entry" else "entries"}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mutedText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Text(
                                        text = if (day.isFuture) "Upcoming day" else "No spending recorded",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (day.isFuture) mutedText else incomeHighlight.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "$currencySymbol${FormatCache.formatCurrencyWhole(day.totalSpend)}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontSize = 15.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.Bold,
                                color = if (day.totalSpend > 0.0) Color.White else mutedText
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun heatColorForAmount(
    amount: Double,
    maxAmount: Double,
    isFuture: Boolean
): Color {
    if (isFuture) return HeatFuture
    if (amount <= 0.0 || maxAmount <= 0.0) return HeatLevel0
    val ratio = (amount / maxAmount).coerceIn(0.0, 1.0)
    return when {
        ratio <= 0.25 -> HeatLevel1
        ratio <= 0.50 -> HeatLevel2
        ratio <= 0.78 -> HeatLevel3
        else -> HeatLevel4
    }
}

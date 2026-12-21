package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import java.text.DateFormatSymbols
import java.util.Calendar

@Composable
fun FloatingCalendarDialog(
    initialTimeMillis: Long,
    isSpecificDaySelected: Boolean = true,
    showFullMonthOption: Boolean = true,
    onDismiss: () -> Unit,
    onDateSelected: (year: Int, monthZeroBased: Int, dayOfMonth: Int, filterByDay: Boolean) -> Unit
) {
    val initialCal = remember(initialTimeMillis) {
        Calendar.getInstance().apply { timeInMillis = initialTimeMillis }
    }
    val todayCal = remember { Calendar.getInstance() }
    val haptic = LocalHapticFeedback.current

    var displayedYear by remember { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var displayedMonth by remember { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var selectedDay by remember {
        mutableIntStateOf(
            if (isSpecificDaySelected) initialCal.get(Calendar.DAY_OF_MONTH) else -1
        )
    }

    val shortMonths = remember {
        DateFormatSymbols.getInstance().shortMonths.take(12)
    }
    val fullMonths = remember {
        DateFormatSymbols.getInstance().months.take(12)
    }
    val weekDays = remember { listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa") }

    val yearsList = remember { (1990..2060).toList() }
    val yearListState = rememberLazyListState()
    val monthListState = rememberLazyListState()

    LaunchedEffect(displayedYear) {
        val idx = yearsList.indexOf(displayedYear).coerceAtLeast(0)
        val scrollIndex = (idx - 1).coerceAtLeast(0)
        yearListState.animateScrollToItem(scrollIndex)
    }

    LaunchedEffect(displayedMonth) {
        val scrollIndex = (displayedMonth - 1).coerceAtLeast(0)
        monthListState.animateScrollToItem(scrollIndex)
    }

    val daysInMonthInfo = remember(displayedYear, displayedMonth) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, displayedYear)
            set(Calendar.MONTH, displayedMonth)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val firstDayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        Pair(firstDayOfWeek, maxDays)
    }

    // Midnight Slate Palette Tokens
    val modalBg = Color(0xFF131923)
    val recessedBg = Color(0xFF0E141F)
    val pillIdleBg = Color(0xFF1B2432)
    val skyPrimary = Color(0xFF0284C7)
    val skyAccent = Color(0xFF38BDF8)
    val textMuted = Color(0xFF94A3B8)
    val textSubtle = Color(0xFF64748B)
    val borderLight = Color.White.copy(alpha = 0.12f)
    val borderFaint = Color.White.copy(alpha = 0.08f)

    fun stepMonth(delta: Int) {
        val nextMonth = displayedMonth + delta
        when {
            nextMonth < 0 -> {
                if (displayedYear > yearsList.first()) {
                    displayedYear -= 1
                    displayedMonth = 11
                    selectedDay = -1
                }
            }
            nextMonth > 11 -> {
                if (displayedYear < yearsList.last()) {
                    displayedYear += 1
                    displayedMonth = 0
                    selectedDay = -1
                }
            }
            else -> {
                displayedMonth = nextMonth
                selectedDay = -1
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = modalBg,
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("floating_calendar_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                // Header: Branded Calendar Badge + Title + Close Button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(skyPrimary.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = skyAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Select Date",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${fullMonths[displayedMonth]} $displayedYear",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp),
                                fontWeight = FontWeight.Medium,
                                color = skyAccent
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = pillIdleBg,
                        border = BorderStroke(1.dp, borderFaint),
                        modifier = Modifier.size(34.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Calendar",
                                tint = textMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = borderFaint)
                Spacer(modifier = Modifier.height(14.dp))

                // Framed Year & Month Selector Sliders
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = recessedBg,
                    border = BorderStroke(1.dp, borderFaint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Horizontal Year Slider
                        LazyRow(
                            state = yearListState,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("horizontal_year_slider")
                        ) {
                            items(
                                items = yearsList,
                                key = { it },
                                contentType = { "year_chip" }
                            ) { yearItem ->
                                val isSelectedYear = yearItem == displayedYear
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelectedYear) skyPrimary else pillIdleBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelectedYear) skyAccent.copy(alpha = 0.7f) else borderFaint
                                    ),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            displayedYear = yearItem
                                            selectedDay = -1
                                        }
                                        .testTag("year_chip_$yearItem")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 14.dp)
                                    ) {
                                        Text(
                                            text = yearItem.toString(),
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                            fontWeight = if (isSelectedYear) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelectedYear) Color.White else textMuted
                                        )
                                    }
                                }
                            }
                        }

                        // Horizontal Month Slider
                        LazyRow(
                            state = monthListState,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("horizontal_month_slider")
                        ) {
                            itemsIndexed(
                                items = shortMonths,
                                key = { index, _ -> index },
                                contentType = { _, _ -> "month_chip" }
                            ) { mIdx, monthName ->
                                val isSelectedMonth = mIdx == displayedMonth
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelectedMonth) skyPrimary else pillIdleBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelectedMonth) skyAccent.copy(alpha = 0.7f) else borderFaint
                                    ),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            displayedMonth = mIdx
                                            selectedDay = -1
                                        }
                                        .testTag("month_chip_$mIdx")
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 13.dp)
                                    ) {
                                        Text(
                                            text = monthName,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.5.sp),
                                            fontWeight = if (isSelectedMonth) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelectedMonth) Color.White else textMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Framed Calendar Grid Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = recessedBg,
                    border = BorderStroke(1.dp, borderFaint),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp)
                    ) {
                        // Quick Month Stepper Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LiquidGlassIconPill(
                                onClick = { stepMonth(-1) },
                                size = 34.dp,
                                modifier = Modifier.testTag("cal_prev_month_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                    contentDescription = "Previous Month",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Text(
                                text = "${fullMonths[displayedMonth]} $displayedYear",
                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )

                            LiquidGlassIconPill(
                                onClick = { stepMonth(1) },
                                size = 34.dp,
                                modifier = Modifier.testTag("cal_next_month_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Next Month",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = borderFaint)
                        Spacer(modifier = Modifier.height(10.dp))

                        // Weekday Headers (Su Mo Tu We Th Fr Sa)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            weekDays.forEachIndexed { idx, dayName ->
                                val isWeekend = idx == 0 || idx == 6
                                Text(
                                    text = dayName.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.5.sp,
                                        letterSpacing = 0.4.sp
                                    ),
                                    fontWeight = FontWeight.Bold,
                                    color = if (isWeekend) textSubtle else textMuted,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 7-Column Responsive Calendar Day Grid with Shared Spring Liquid Glass Droplet
                        val (firstDayOffset, maxDays) = daysInMonthInfo
                        val totalCells = firstDayOffset + maxDays
                        val rowCount = (totalCells + 6) / 7
                        val gridSpacing = 4.dp

                        val hasSelectedDay = selectedDay in 1..maxDays
                        val selectedCellIdx = if (hasSelectedDay) firstDayOffset + (selectedDay - 1) else -1
                        var lastValidCol by remember {
                            mutableIntStateOf(if (selectedCellIdx >= 0) selectedCellIdx % 7 else 0)
                        }
                        var lastValidRow by remember {
                            mutableIntStateOf(if (selectedCellIdx >= 0) selectedCellIdx / 7 else 0)
                        }
                        if (selectedCellIdx >= 0) {
                            lastValidCol = selectedCellIdx % 7
                            lastValidRow = selectedCellIdx / 7
                        }

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val cellSize = ((maxWidth - gridSpacing * 6) / 7f).coerceAtLeast(1.dp)
                            val targetX = (cellSize + gridSpacing) * lastValidCol
                            val targetY = (cellSize + gridSpacing) * lastValidRow

                            val dropletX by animateDpAsState(
                                targetValue = targetX,
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
                                label = "cal_droplet_x"
                            )
                            val dropletY by animateDpAsState(
                                targetValue = targetY,
                                animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f),
                                label = "cal_droplet_y"
                            )
                            val dropletScale by animateFloatAsState(
                                targetValue = if (hasSelectedDay) 1f else 0.55f,
                                animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
                                label = "cal_droplet_scale"
                            )
                            val dropletAlpha by animateFloatAsState(
                                targetValue = if (hasSelectedDay) 1f else 0f,
                                animationSpec = tween(durationMillis = 160),
                                label = "cal_droplet_alpha"
                            )

                            if (dropletAlpha > 0.01f) {
                                LiquidGlassDateDroplet(
                                    size = cellSize,
                                    accentColor = skyAccent,
                                    modifier = Modifier
                                        .offset(x = dropletX, y = dropletY)
                                        .scale(dropletScale)
                                        .alpha(dropletAlpha)
                                )
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(gridSpacing)
                            ) {
                                for (row in 0 until rowCount) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(gridSpacing)
                                    ) {
                                        for (col in 0 until 7) {
                                            val cellIndex = row * 7 + col
                                            if (cellIndex < firstDayOffset || cellIndex >= totalCells) {
                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                )
                                            } else {
                                                val dayNum = cellIndex - firstDayOffset + 1
                                                val isToday = displayedYear == todayCal.get(Calendar.YEAR) &&
                                                    displayedMonth == todayCal.get(Calendar.MONTH) &&
                                                    dayNum == todayCal.get(Calendar.DAY_OF_MONTH)
                                                val isSelected = dayNum == selectedDay
                                                val isWeekend = col == 0 || col == 6

                                                Surface(
                                                    shape = CircleShape,
                                                    color = when {
                                                        isSelected -> Color.Transparent
                                                        isToday -> skyPrimary.copy(alpha = 0.16f)
                                                        else -> Color.Transparent
                                                    },
                                                    border = when {
                                                        isSelected -> null
                                                        isToday -> BorderStroke(1.2.dp, skyAccent.copy(alpha = 0.75f))
                                                        else -> null
                                                    },
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            selectedDay = dayNum
                                                            onDateSelected(displayedYear, displayedMonth, dayNum, true)
                                                        }
                                                        .testTag("cal_day_$dayNum")
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Column(
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            Text(
                                                                text = dayNum.toString(),
                                                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                                                color = when {
                                                                    isSelected -> Color.White
                                                                    isToday -> skyAccent
                                                                    isWeekend -> Color(0xFFCBD5E1)
                                                                    else -> Color.White
                                                                }
                                                            )
                                                            if (isToday && !isSelected) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .padding(top = 1.dp)
                                                                        .size(3.5.dp)
                                                                        .clip(CircleShape)
                                                                        .background(skyAccent)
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
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = borderLight)
                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Action Bar: Today | View Entire Month
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FrostedGlassButton(
                        onClick = {
                            val y = todayCal.get(Calendar.YEAR)
                            val m = todayCal.get(Calendar.MONTH)
                            val d = todayCal.get(Calendar.DAY_OF_MONTH)
                            onDateSelected(y, m, d, true)
                        },
                        accentColor = Color(0xFF334155),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(if (showFullMonthOption) 0.42f else 1f)
                            .height(44.dp)
                            .testTag("cal_today_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Today,
                            contentDescription = null,
                            tint = skyAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Today",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }

                    if (showFullMonthOption) {
                        FrostedGlassButton(
                            onClick = {
                                onDateSelected(displayedYear, displayedMonth, 1, false)
                            },
                            accentColor = skyPrimary,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(0.58f)
                                .height(44.dp)
                                .testTag("cal_full_month_btn")
                        ) {
                            Text(
                                text = "Entire ${shortMonths[displayedMonth]} $displayedYear",
                                style = MaterialTheme.typography.labelLarge,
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
}

package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.KeyboardArrowDown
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.TransactionType
import com.example.ui.components.AppleHeroCard
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.LiquidGlassCalendarNavBar
import com.example.ui.components.LocalTopBarInsetPadding
import com.example.ui.components.PaisaDonutChart
import com.example.ui.components.PaisaWeeklyBarChart
import com.example.ui.components.formatRollingAmount
import com.example.ui.components.rememberAnimatedDouble
import com.example.ui.viewmodel.PaisaUiState
import com.example.util.FormatCache
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private val AnalyticsCardShape = RoundedCornerShape(18.dp)
private val AnalyticsIconShape = RoundedCornerShape(11.dp)
private val AnalyticsBadgeShape = RoundedCornerShape(6.dp)
private val AnalyticsProgressShape = RoundedCornerShape(3.dp)
private val AnalyticsCardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))

@Composable
fun AnalyticsScreen(
    uiState: PaisaUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetMonth: () -> Unit,
    onSelectCalendarDate: (year: Int, monthZeroBased: Int, dayOfMonth: Int, filterByDay: Boolean) -> Unit = { _, _, _, _ -> },
    modifier: Modifier = Modifier
) {
    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }
    }

    var showCalendarDialog by remember { mutableStateOf(false) }

    if (showCalendarDialog) {
        FloatingCalendarDialog(
            initialTimeMillis = uiState.selectedDateMillis,
            isSpecificDaySelected = uiState.isSpecificDayFiltered,
            showFullMonthOption = true,
            onDismiss = { showCalendarDialog = false },
            onDateSelected = { year, month, day, filterByDay ->
                onSelectCalendarDate(year, month, day, filterByDay)
                showCalendarDialog = false
            }
        )
    }

    // Midnight Slate Palette Tokens
    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)
    val incomeGreen = Color(0xFF00C853)
    val incomeHighlight = Color(0xFF69F0AE)
    val expenseRed = Color(0xFFFF3D57)
    val expenseHighlight = Color(0xFFFF8A80)
    val skyAccent = Color(0xFF38BDF8)

    // Real derived financial metrics from uiState
    val income = uiState.monthlyTotalIncome
    val expense = uiState.monthlyTotalExpense
    val netFlow = uiState.monthlyNetSavings

    val savingsRatePct = remember(income, expense) {
        if (income > 0.0) (((income - expense) / income) * 100.0).toInt() else null
    }

    val expenseEntryCount = remember(uiState.currentMonthTransactions) {
        uiState.currentMonthTransactions.count { it.type == TransactionType.EXPENSE.name }
    }

    val dailyAverageSpend = remember(expense, uiState.selectedDateMillis, uiState.isSpecificDayFiltered) {
        if (expense <= 0.0) {
            0.0
        } else if (uiState.isSpecificDayFiltered) {
            expense
        } else {
            val nowCal = Calendar.getInstance()
            val selectedCal = Calendar.getInstance().apply { timeInMillis = uiState.selectedDateMillis }
            val isSameMonth = nowCal.get(Calendar.YEAR) == selectedCal.get(Calendar.YEAR) &&
                nowCal.get(Calendar.MONTH) == selectedCal.get(Calendar.MONTH)
            val days = if (isSameMonth) {
                nowCal.get(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            } else {
                selectedCal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            }
            expense / days
        }
    }
    val topCategory = uiState.categorySpendings.firstOrNull()

    val topBarInset = LocalTopBarInsetPadding.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topBarInset + 8.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Calendar / Date & Month Selector Bar
        item(key = "analytics_calendar_bar", contentType = "calendar_bar") {
            LiquidGlassCalendarNavBar(
                displayLabel = uiState.selectedMonthDisplayName,
                onPreviousClick = onPreviousMonth,
                onPickerClick = { showCalendarDialog = true },
                onNextClick = onNextMonth,
                pickerButtonTag = "analytics_open_calendar_button"
            )
        }

        // 2. Apple Card-Style Executive Cash Flow Summary Card
        item(key = "analytics_cashflow_hero", contentType = "cashflow_hero") {
            val animIncome = rememberAnimatedDouble(income)
            val animExpense = rememberAnimatedDouble(expense)
            val animNetFlow = rememberAnimatedDouble(netFlow)
            val cashFlowAmbient = when {
                netFlow > 0.0 -> incomeGreen
                netFlow < 0.0 -> expenseRed
                else -> skyAccent
            }
            AppleHeroCard(
                ambientColor = cashFlowAmbient,
                cardBg = cardBg
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Cash Flow Summary",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    val badgeBg = when {
                        savingsRatePct == null && expense > 0.0 -> expenseRed.copy(alpha = 0.16f)
                        savingsRatePct == null -> innerBg
                        savingsRatePct >= 0 -> incomeGreen.copy(alpha = 0.16f)
                        else -> expenseRed.copy(alpha = 0.16f)
                    }
                    val badgeTextColor = when {
                        savingsRatePct == null && expense > 0.0 -> expenseHighlight
                        savingsRatePct == null -> mutedText
                        savingsRatePct >= 0 -> incomeHighlight
                        else -> expenseHighlight
                    }
                    val badgeLabel = when {
                        savingsRatePct == null && expense > 0.0 -> "No income"
                        savingsRatePct == null -> "No activity"
                        savingsRatePct >= 0 -> "$savingsRatePct% saved"
                        else -> "${abs(savingsRatePct)}% over"
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeTextColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3-Column KPI Strip: Income | Expense | Net Flow (Animated Rolling Counters)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CashFlowKpiColumn(
                        label = "Income",
                        value = "${uiState.currencySymbol}${formatRollingAmount(animIncome, income, currencyFormatter)}",
                        dotColor = incomeGreen,
                        valueColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    CashFlowKpiColumn(
                        label = "Expense",
                        value = "${uiState.currencySymbol}${formatRollingAmount(animExpense, expense, currencyFormatter)}",
                        dotColor = expenseRed,
                        valueColor = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    val netPrefix = if (animNetFlow < -0.5) "-" else if (animNetFlow > 0.5) "+" else ""
                    CashFlowKpiColumn(
                        label = "Net",
                        value = "$netPrefix${uiState.currencySymbol}${formatRollingAmount(abs(animNetFlow), abs(netFlow), currencyFormatter)}",
                        dotColor = if (netFlow >= 0) skyAccent else expenseRed,
                        valueColor = when {
                            netFlow > 0 -> incomeHighlight
                            netFlow < 0 -> expenseHighlight
                            else -> Color.White
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Smoothly Animated Income vs Expense Ratio Bar
                val totalVolume = income + expense
                val targetIncomeRatio = if (totalVolume > 0.0) (income / totalVolume).toFloat().coerceIn(0f, 1f) else 0f
                val targetExpenseRatio = if (totalVolume > 0.0) (expense / totalVolume).toFloat().coerceIn(0f, 1f) else 0f

                val animIncomeRatio by animateFloatAsState(
                    targetValue = targetIncomeRatio,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
                    label = "cashflow_income_ratio"
                )
                val animExpenseRatio by animateFloatAsState(
                    targetValue = targetExpenseRatio,
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
                    label = "cashflow_expense_ratio"
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(innerBg)
                ) {
                    if (animIncomeRatio > 0.005f || animExpenseRatio > 0.005f) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (animIncomeRatio > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animIncomeRatio.coerceAtLeast(0.02f))
                                        .fillMaxHeight()
                                        .background(incomeGreen)
                                )
                            }
                            if (animIncomeRatio > 0.005f && animExpenseRatio > 0.005f) {
                                Spacer(modifier = Modifier.width(2.dp))
                            }
                            if (animExpenseRatio > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(animExpenseRatio.coerceAtLeast(0.02f))
                                        .fillMaxHeight()
                                        .background(expenseRed)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Key Insights 2-Column Metric Cards
        item(key = "analytics_insights_row", contentType = "insights_row") {
            val animDailyAverage = rememberAnimatedDouble(dailyAverageSpend)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Daily Average Spend
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(skyAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = skyAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Daily Average",
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "${uiState.currencySymbol}${formatRollingAmount(animDailyAverage, dailyAverageSpend, currencyFormatter)}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 19.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$expenseEntryCount ${if (expenseEntryCount == 1) "expense entry" else "expense entries"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText,
                            maxLines = 1
                        )
                    }
                }

                // Top Spending Category
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val badgeColor = topCategory?.color ?: Color(0xFF64748B)
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(badgeColor.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = topCategory?.icon ?: Icons.Default.Category,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Top Category",
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = topCategory?.categoryName ?: "None yet",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                            fontWeight = FontWeight.Bold,
                            color = if (topCategory != null) Color.White else Color(0xFFCBD5E1),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (topCategory != null) {
                                "${(topCategory.percentage * 100).toInt()}% • ${uiState.currencySymbol}${currencyFormatter.format(topCategory.totalAmount)}"
                            } else {
                                "No spending recorded"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = topCategory?.color ?: mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // 4. Spending by Category Chart Card
        item(key = "analytics_donut_chart", contentType = "donut_chart") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("donut_chart_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Spending by Category",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Tap a segment or chip to inspect",
                                style = MaterialTheme.typography.labelSmall,
                                color = mutedText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    PaisaDonutChart(
                        categorySpendings = uiState.categorySpendings,
                        totalExpense = uiState.monthlyTotalExpense,
                        currencySymbol = uiState.currencySymbol
                    )
                }
            }
        }

        // 5. Weekly 7-Day Spending Bar Chart Card
        item(key = "analytics_weekly_bar", contentType = "weekly_bar") {
            PaisaWeeklyBarChart(
                trends = uiState.weeklyDailyTrends,
                currencySymbol = uiState.currencySymbol,
                modifier = Modifier.testTag("weekly_bar_chart_card")
            )
        }

        // 6. Category Ranking Header
        item(key = "analytics_ranking_header", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Category Ranking",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, subtleBorder)
                ) {
                    Text(
                        text = "${uiState.categorySpendings.size} ${if (uiState.categorySpendings.size == 1) "category" else "categories"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 7. Ranked Category List or Clean Empty State
        if (uiState.categorySpendings.isEmpty()) {
            item(key = "analytics_empty_categories", contentType = "empty_state") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(innerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DonutLarge,
                                contentDescription = null,
                                tint = mutedText,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "No category breakdown yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Recorded expenses for this period will be ranked here by share.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = uiState.categorySpendings,
                key = { _, cat -> cat.categoryName },
                contentType = { _, _ -> "category_ranking_card" }
            ) { index, cat ->
                val formattedCatAmount = remember(cat.totalAmount, uiState.currencySymbol) {
                    "${uiState.currencySymbol}${FormatCache.formatCurrencyWhole(cat.totalAmount)}"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AnalyticsCardShape)
                        .background(cardBg, AnalyticsCardShape)
                        .border(AnalyticsCardBorder, AnalyticsCardShape)
                        .padding(14.dp)
                        .testTag("cat_ranking_${cat.categoryName.replace(" ", "_").lowercase()}")
                ) {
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
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = mutedText,
                                modifier = Modifier.width(24.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(AnalyticsIconShape)
                                    .background(cat.color.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = cat.categoryName,
                                    tint = cat.color,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = cat.categoryName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${cat.transactionCount} ${if (cat.transactionCount == 1) "entry" else "entries"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mutedText
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formattedCatAmount,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .clip(AnalyticsBadgeShape)
                                    .background(cat.color.copy(alpha = 0.16f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${(cat.percentage * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = cat.color,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Sleek rounded share progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(AnalyticsProgressShape)
                            .background(innerBg)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(cat.percentage.coerceIn(0.02f, 1f))
                                .fillMaxHeight()
                                .clip(AnalyticsProgressShape)
                                .background(cat.color)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CashFlowKpiColumn(
    label: String,
    value: String,
    dotColor: Color,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1B2432),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

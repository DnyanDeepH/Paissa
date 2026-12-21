package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AccountType
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.ui.components.AppleHeroCard
import com.example.ui.components.ExpandableCategoryRankingCard
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.LiquidGlassCalendarNavBar
import com.example.ui.components.LocalTopBarInsetPadding
import com.example.ui.components.PaisaDonutChart
import com.example.ui.components.PaisaSpendingHeatmap
import com.example.ui.components.PaisaWeeklyBarChart
import com.example.ui.components.formatRollingAmount
import com.example.ui.components.rememberAnimatedDouble
import com.example.ui.viewmodel.CategorySpending
import com.example.ui.viewmodel.DailySpending
import com.example.ui.viewmodel.PaisaUiState
import com.example.util.FormatCache
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

@Composable
fun AnalyticsScreen(
    uiState: PaisaUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetMonth: () -> Unit,
    onSelectCalendarDate: (year: Int, monthZeroBased: Int, dayOfMonth: Int, filterByDay: Boolean) -> Unit = { _, _, _, _ -> },
    onViewCategoryInOverview: (category: String, accountId: Long?) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }
    }
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    var showCalendarDialog by remember { mutableStateOf(false) }
    var selectedAccountId by rememberSaveable { mutableStateOf<Long?>(null) }
    var expandedCategoryName by rememberSaveable { mutableStateOf<String?>(null) }

    // Clear local account filter safely if the selected account was deleted
    LaunchedEffect(uiState.accounts, selectedAccountId) {
        if (selectedAccountId != null && uiState.accounts.none { it.account.id == selectedAccountId }) {
            selectedAccountId = null
        }
    }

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

    val accountNamesById = remember(uiState.accounts) {
        uiState.accounts.associate { it.account.id to it.account.name }
    }

    // Cross-filter every chart and KPI cleanly by the selected account chip
    val scopedAllTx = remember(uiState.allTransactions, selectedAccountId) {
        val accId = selectedAccountId
        if (accId == null) uiState.allTransactions
        else uiState.allTransactions.filter { it.accountId == accId }
    }

    val periodTransactions = remember(uiState.currentMonthTransactions, selectedAccountId) {
        val accId = selectedAccountId
        if (accId == null) uiState.currentMonthTransactions
        else uiState.currentMonthTransactions.filter { it.accountId == accId }
    }

    // Full calendar-month subset so Heatmap & Category Sparklines always display the entire month
    // even when a specific single day is picked from the calendar dialog.
    val fullMonthTransactions = remember(scopedAllTx, uiState.selectedDateMillis) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = uiState.selectedDateMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startMs = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        cal.set(Calendar.HOUR_OF_DAY, 23)
        cal.set(Calendar.MINUTE, 59)
        cal.set(Calendar.SECOND, 59)
        cal.set(Calendar.MILLISECOND, 999)
        val endMs = cal.timeInMillis
        scopedAllTx.filter { it.timestamp in startMs..endMs }
    }

    val income = remember(periodTransactions, selectedAccountId, uiState.monthlyTotalIncome) {
        if (selectedAccountId == null) uiState.monthlyTotalIncome
        else periodTransactions.filter { it.type == TransactionType.INCOME.name }.sumOf { it.amount }
    }
    val expense = remember(periodTransactions, selectedAccountId, uiState.monthlyTotalExpense) {
        if (selectedAccountId == null) uiState.monthlyTotalExpense
        else periodTransactions.filter { it.type == TransactionType.EXPENSE.name }.sumOf { it.amount }
    }
    val netFlow = income - expense

    val categorySpendings = remember(periodTransactions, expense, selectedAccountId, uiState.categorySpendings) {
        if (selectedAccountId == null) {
            uiState.categorySpendings
        } else {
            val expenseTx = periodTransactions.filter { it.type == TransactionType.EXPENSE.name }
            expenseTx.groupBy { it.category }.map { (catName, txList) ->
                val totalCatSpend = txList.sumOf { it.amount }
                val pct = if (expense > 0.0) (totalCatSpend / expense).toFloat() else 0f
                val catItem = DefaultCategories.getCategory(catName, TransactionType.EXPENSE)
                CategorySpending(
                    categoryName = catName,
                    totalAmount = totalCatSpend,
                    percentage = pct,
                    color = catItem.color,
                    icon = catItem.icon,
                    transactionCount = txList.size,
                    emoji = catItem.emoji
                )
            }.sortedByDescending { it.totalAmount }
        }
    }

    val expenseByCategoryMonth = remember(fullMonthTransactions) {
        fullMonthTransactions
            .filter { it.type == TransactionType.EXPENSE.name }
            .groupBy { it.category }
    }

    val weeklyDailyTrends = remember(scopedAllTx, uiState.selectedDateMillis, selectedAccountId, uiState.weeklyDailyTrends) {
        if (selectedAccountId == null) {
            uiState.weeklyDailyTrends
        } else {
            val cal = Calendar.getInstance()
            val todayYear = cal.get(Calendar.YEAR)
            val todayDayOfYear = cal.get(Calendar.DAY_OF_YEAR)
            val dayStarts = LongArray(7)
            val dayLabels = Array(7) { "" }
            val dayIsToday = BooleanArray(7)
            val dayTotals = DoubleArray(7)
            for (idx in 0 until 7) {
                cal.timeInMillis = uiState.selectedDateMillis
                cal.add(Calendar.DAY_OF_YEAR, -(6 - idx))
                cal.set(Calendar.HOUR_OF_DAY, 0)
                cal.set(Calendar.MINUTE, 0)
                cal.set(Calendar.SECOND, 0)
                cal.set(Calendar.MILLISECOND, 0)
                val dStart = cal.timeInMillis
                dayStarts[idx] = dStart
                dayLabels[idx] = FormatCache.formatDayOfWeekShort(dStart)
                dayIsToday[idx] = cal.get(Calendar.DAY_OF_YEAR) == todayDayOfYear &&
                    cal.get(Calendar.YEAR) == todayYear
            }
            val startRange = dayStarts[0]
            val endRange = dayStarts[6] + 86_400_000L - 1L
            for (tx in scopedAllTx) {
                if (tx.type == TransactionType.EXPENSE.name && tx.timestamp in startRange..endRange) {
                    var bIdx = 0
                    while (bIdx < 6 && tx.timestamp >= dayStarts[bIdx + 1]) {
                        bIdx++
                    }
                    dayTotals[bIdx] += tx.amount
                }
            }
            List(7) { idx ->
                DailySpending(
                    dayLabel = dayLabels[idx],
                    dateEpoch = dayStarts[idx],
                    amount = dayTotals[idx],
                    isToday = dayIsToday[idx]
                )
            }
        }
    }

    // Clear expanded category if it no longer exists under the newly selected filter/month
    LaunchedEffect(categorySpendings, expandedCategoryName) {
        if (expandedCategoryName != null && categorySpendings.none { it.categoryName == expandedCategoryName }) {
            expandedCategoryName = null
        }
    }

    val savingsRatePct = remember(income, expense) {
        if (income > 0.0) (((income - expense) / income) * 100.0).toInt() else null
    }
    val expenseEntryCount = remember(periodTransactions) {
        periodTransactions.count { it.type == TransactionType.EXPENSE.name }
    }
    val dailyAverageSpend = remember(expense, uiState.selectedDateMillis, uiState.isSpecificDayFiltered) {
        if (expense <= 0.0) {
            0.0
        } else if (uiState.isSpecificDayFiltered) {
            expense
        } else {
            val cal = Calendar.getInstance()
            val nowYear = cal.get(Calendar.YEAR)
            val nowMonth = cal.get(Calendar.MONTH)
            val nowDay = cal.get(Calendar.DAY_OF_MONTH)
            cal.timeInMillis = uiState.selectedDateMillis
            val isSameMonth = nowYear == cal.get(Calendar.YEAR) && nowMonth == cal.get(Calendar.MONTH)
            val days = if (isSameMonth) {
                nowDay.coerceAtLeast(1)
            } else {
                cal.getActualMaximum(Calendar.DAY_OF_MONTH).coerceAtLeast(1)
            }
            expense / days
        }
    }
    val topCategory = categorySpendings.firstOrNull()
    val activeAccountName = remember(selectedAccountId, accountNamesById) {
        selectedAccountId?.let { accountNamesById[it] }
    }

    val topBarInset = LocalTopBarInsetPadding.current

    LazyColumn(
        state = listState,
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

        // 2. Account Filter Chips Strip (cross-filters every chart & KPI together)
        if (uiState.accounts.isNotEmpty()) {
            item(key = "analytics_account_filters", contentType = "account_filter_chips") {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analytics_account_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item(key = "acc_chip_all", contentType = "account_filter_chip") {
                        AccountFilterChip(
                            label = "All Accounts",
                            dotColor = skyAccent,
                            isSelected = selectedAccountId == null,
                            onClick = {
                                if (selectedAccountId != null) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedAccountId = null
                                }
                            },
                            modifier = Modifier.testTag("analytics_filter_all")
                        )
                    }
                    items(
                        items = uiState.accounts,
                        key = { "acc_chip_${it.account.id}" },
                        contentType = { "account_filter_chip" }
                    ) { accWithBalance ->
                        val acc = accWithBalance.account
                        val dotColor = when {
                            acc.type.equals(AccountType.CASH.name, ignoreCase = true) -> Color(0xFF34D399)
                            acc.type.equals(AccountType.CREDIT_CARD.name, ignoreCase = true) -> Color(0xFFFF8A3D)
                            acc.type.equals(AccountType.WALLET.name, ignoreCase = true) -> Color(0xFFA78BFA)
                            else -> skyAccent
                        }
                        AccountFilterChip(
                            label = acc.name,
                            dotColor = dotColor,
                            isSelected = selectedAccountId == acc.id,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedAccountId = if (selectedAccountId == acc.id) null else acc.id
                            },
                            modifier = Modifier.testTag("analytics_filter_acc_${acc.id}")
                        )
                    }
                }
            }
        }

        // 3. Apple Card-Style Executive Cash Flow Summary Card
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cash Flow Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        if (activeAccountName != null) {
                            Text(
                                text = "Filtered by $activeAccountName",
                                style = MaterialTheme.typography.labelSmall,
                                color = skyAccent
                            )
                        }
                    }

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

        // 4. Key Insights 2-Column Metric Cards with subtle press scale interactivity
        item(key = "analytics_insights_row", contentType = "insights_row") {
            val animDailyAverage = rememberAnimatedDouble(dailyAverageSpend)
            val dailyInteraction = remember { MutableInteractionSource() }
            val dailyPressed by dailyInteraction.collectIsPressedAsState()
            val dailyScale by animateFloatAsState(
                targetValue = if (dailyPressed) 0.97f else 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
                label = "daily_avg_press_scale"
            )

            val topCatInteraction = remember { MutableInteractionSource() }
            val topCatPressed by topCatInteraction.collectIsPressedAsState()
            val topCatScale by animateFloatAsState(
                targetValue = if (topCatPressed) 0.97f else 1f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = 460f),
                label = "top_cat_press_scale"
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Daily Average Spend
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = dailyScale
                            scaleY = dailyScale
                        }
                        .clickable(
                            interactionSource = dailyInteraction,
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            coroutineScope.launch {
                                val heatmapIdx = if (uiState.accounts.isNotEmpty()) 5 else 4
                                listState.animateScrollToItem(heatmapIdx)
                            }
                        }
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

                // Top Spending Category (tap expands & scrolls directly to its ranking card)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(
                        1.dp,
                        if (topCategory != null && expandedCategoryName == topCategory.categoryName) {
                            topCategory.color.copy(alpha = 0.42f)
                        } else {
                            subtleBorder
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = topCatScale
                            scaleY = topCatScale
                        }
                        .clickable(
                            interactionSource = topCatInteraction,
                            indication = null,
                            enabled = topCategory != null
                        ) {
                            topCategory?.let { cat ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expandedCategoryName = cat.categoryName
                                coroutineScope.launch {
                                    val rankingStartIdx = if (uiState.accounts.isNotEmpty()) 8 else 7
                                    listState.animateScrollToItem(rankingStartIdx)
                                }
                            }
                        }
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
                                if (!topCategory?.emoji.isNullOrBlank()) {
                                    Text(
                                        text = topCategory?.emoji.orEmpty(),
                                        fontSize = 15.sp
                                    )
                                } else {
                                    Icon(
                                        imageVector = topCategory?.icon ?: Icons.Default.Category,
                                        contentDescription = null,
                                        tint = badgeColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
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

        // 5. Spending by Category Chart Card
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

                    Spacer(modifier = Modifier.height(14.dp))

                    PaisaDonutChart(
                        categorySpendings = categorySpendings,
                        totalExpense = expense,
                        currencySymbol = uiState.currencySymbol
                    )
                }
            }
        }

        // 6. GitHub-Style Monthly Spending Heatmap Card
        item(key = "analytics_spending_heatmap", contentType = "spending_heatmap") {
            PaisaSpendingHeatmap(
                monthTransactions = fullMonthTransactions,
                selectedDateMillis = uiState.selectedDateMillis,
                currencySymbol = uiState.currencySymbol
            )
        }

        // 7. Weekly 7-Day Spending Bar Chart Card
        item(key = "analytics_weekly_bar", contentType = "weekly_bar") {
            PaisaWeeklyBarChart(
                trends = weeklyDailyTrends,
                currencySymbol = uiState.currencySymbol,
                modifier = Modifier.testTag("weekly_bar_chart_card")
            )
        }

        // 8. Category Ranking Header
        item(key = "analytics_ranking_header", contentType = "section_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Category Ranking",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = "Tap any card for trend & top entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = innerBg,
                    border = BorderStroke(1.dp, subtleBorder)
                ) {
                    Text(
                        text = "${categorySpendings.size} ${if (categorySpendings.size == 1) "category" else "categories"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }

        // 9. Expandable Ranked Category Cards or Clean Empty State
        if (categorySpendings.isEmpty()) {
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
                            text = if (activeAccountName != null) {
                                "No spending in $activeAccountName"
                            } else {
                                "No category breakdown yet"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            textAlign = TextAlign.Center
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
                items = categorySpendings,
                key = { _, cat -> cat.categoryName },
                contentType = { _, _ -> "category_ranking_card" }
            ) { index, cat ->
                val catMonthTx = expenseByCategoryMonth[cat.categoryName].orEmpty()
                val isExpanded = expandedCategoryName == cat.categoryName
                ExpandableCategoryRankingCard(
                    rank = index + 1,
                    category = cat,
                    categoryTransactions = catMonthTx,
                    accountNamesById = accountNamesById,
                    selectedDateMillis = uiState.selectedDateMillis,
                    currencySymbol = uiState.currencySymbol,
                    isExpanded = isExpanded,
                    onToggleExpand = {
                        expandedCategoryName = if (isExpanded) null else cat.categoryName
                    },
                    onViewAllClick = {
                        onViewCategoryInOverview(cat.categoryName, selectedAccountId)
                    }
                )
            }
        }
    }
}

@Composable
private fun AccountFilterChip(
    label: String,
    dotColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 480f),
        label = "account_chip_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) dotColor.copy(alpha = 0.18f) else Color(0xFF131923),
        animationSpec = tween(180),
        label = "account_chip_bg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) dotColor.copy(alpha = 0.58f) else Color.White.copy(alpha = 0.10f),
        animationSpec = tween(180),
        label = "account_chip_border"
    )
    val textColor by animateColorAsState(
        targetValue = if (isSelected) Color.White else Color(0xFFCBD5E1),
        animationSpec = tween(160),
        label = "account_chip_text"
    )

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.height(36.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) dotColor else dotColor.copy(alpha = 0.65f))
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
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
                style = MaterialTheme.typography.titleSmall.copy(
                    fontSize = 15.sp,
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

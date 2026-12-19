package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.TransactionType
import com.example.ui.components.AppleHeroCard
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LiquidGlassCalendarNavBar
import com.example.ui.components.LiquidGlassFilterChip
import com.example.ui.components.LocalTopBarInsetPadding
import com.example.ui.components.PrivacyRevealText
import com.example.ui.components.SwipeableTransactionContainer
import com.example.ui.components.TransactionItemCard
import com.example.ui.components.formatRollingAmount
import com.example.ui.components.rememberAnimatedDouble
import com.example.ui.viewmodel.OverviewTypeFilter
import com.example.ui.viewmodel.PaisaUiState
import com.example.util.FormatCache
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

private val OverviewItemFadeInSpec = tween<Float>(durationMillis = 220)
private val OverviewItemFadeOutSpec = tween<Float>(durationMillis = 180)
private val OverviewItemPlacementSpec = spring<IntOffset>(dampingRatio = 0.78f, stiffness = 380f)
private val StickyHeaderBg = Color(0xFF0B0F17).copy(alpha = 0.96f)
private val StickyHeaderSkyAccent = Color(0xFF38BDF8)
private val StickyHeaderIncomeHighlight = Color(0xFF69F0AE)
private val StickyHeaderExpenseHighlight = Color(0xFFFF8A80)
private val StickyHeaderPositiveBg = Color(0xFF00C853).copy(alpha = 0.14f)
private val StickyHeaderNegativeBg = Color(0xFFFF3D57).copy(alpha = 0.14f)
private val StickyHeaderCountColor = Color(0xFF64748B)
private val StickyHeaderDateTextColor = Color(0xFFCBD5E1)
private val StickyHeaderDividerColor = Color.White.copy(alpha = 0.06f)
private val StickyHeaderBadgeShape = RoundedCornerShape(6.dp)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OverviewScreen(
    uiState: PaisaUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetMonth: () -> Unit,
    onSelectCalendarDate: (year: Int, monthZeroBased: Int, dayOfMonth: Int, filterByDay: Boolean) -> Unit = { _, _, _, _ -> },
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (OverviewTypeFilter) -> Unit = {},
    onAccountFilterChange: (Long?) -> Unit,
    onCategoryFilterChange: (String?) -> Unit = {},
    onTransactionClick: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onDuplicateTransaction: (TransactionEntity) -> Unit = {},
    onToggleSettled: (TransactionEntity) -> Unit,
    onAddTransactionClick: () -> Unit,
    onNavigateToPeople: () -> Unit,
    onToggleHideBalances: () -> Unit = {},
    onLoadDemoData: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    val accountNameMap = remember(uiState.accounts) {
        uiState.accounts.associate { it.account.id to it.account.name }
    }

    var showCalendarDialog by remember { mutableStateOf(false) }
    var expandedActionTxId by remember { mutableStateOf<Long?>(null) }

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
    val lentAccent = Color(0xFFFF6D00)
    val lentHighlight = Color(0xFFFFAB40)
    val skyAccent = Color(0xFF38BDF8)
    val actionBlue = Color(0xFF0284C7)

    val groupedTransactions = remember(uiState.filteredTransactions) {
        groupTransactionsByDate(uiState.filteredTransactions)
    }
    val hasActiveFilters = uiState.searchQuery.isNotBlank() ||
            uiState.selectedTypeFilter != OverviewTypeFilter.ALL ||
            uiState.selectedAccountFilterId != null ||
            uiState.selectedCategoryFilter != null

    val topBarInset = LocalTopBarInsetPadding.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("overview_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = topBarInset + 8.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Calendar / Date & Month Selector Bar
        item(key = "overview_calendar_bar", contentType = "calendar_bar") {
            LiquidGlassCalendarNavBar(
                displayLabel = uiState.selectedMonthDisplayName,
                onPreviousClick = onPreviousMonth,
                onPickerClick = { showCalendarDialog = true },
                onNextClick = onNextMonth,
                prevButtonTag = "prev_month_button",
                pickerButtonTag = "open_calendar_picker_button",
                nextButtonTag = "next_month_button"
            )
        }

        // 2. Apple Card-Style Executive Total Balance & Cashflow Hero Card
        item(key = "overview_hero_card", contentType = "hero_card") {
            val animTotalNetWorth = rememberAnimatedDouble(uiState.totalNetWorth)
            val animMonthlyIncome = rememberAnimatedDouble(uiState.monthlyTotalIncome)
            val animMonthlyExpense = rememberAnimatedDouble(uiState.monthlyTotalExpense)
            val animMonthlyNet = rememberAnimatedDouble(uiState.monthlyNetSavings)
            val animTodaySpend = rememberAnimatedDouble(uiState.todaySpend)

            val netSavings = uiState.monthlyNetSavings
            val heroAmbientColor = when {
                uiState.hideBalances -> skyAccent
                netSavings > 0.0 -> incomeGreen
                netSavings < 0.0 -> expenseRed
                else -> skyAccent
            }
            val netBadgeBg = when {
                netSavings > 0.0 -> incomeGreen.copy(alpha = 0.16f)
                netSavings < 0.0 -> expenseRed.copy(alpha = 0.16f)
                else -> innerBg
            }
            val netBadgeColor = when {
                netSavings > 0.0 -> incomeHighlight
                netSavings < 0.0 -> expenseHighlight
                else -> mutedText
            }
            val formattedNet = formatRollingAmount(abs(animMonthlyNet), abs(netSavings), currencyFormatter)
            val netBadgeVisibleText = when {
                animMonthlyNet > 0.005 -> "+${uiState.currencySymbol}$formattedNet net"
                animMonthlyNet < -0.005 -> "-${uiState.currencySymbol}$formattedNet net"
                else -> "Net ${uiState.currencySymbol}0"
            }
            val formattedTotalWorth = formatRollingAmount(animTotalNetWorth, uiState.totalNetWorth, currencyFormatter)
            val formattedTodaySpend = formatRollingAmount(animTodaySpend, uiState.todaySpend, currencyFormatter)
            val formattedIncome = formatRollingAmount(animMonthlyIncome, uiState.monthlyTotalIncome, currencyFormatter)
            val formattedExpense = formatRollingAmount(animMonthlyExpense, uiState.monthlyTotalExpense, currencyFormatter)

            AppleHeroCard(
                ambientColor = heroAmbientColor,
                cardBg = cardBg,
                modifier = Modifier.testTag("net_worth_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Total Balance",
                                style = MaterialTheme.typography.labelMedium,
                                color = mutedText,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            IconButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleHideBalances()
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("toggle_hide_balances_btn")
                            ) {
                                Icon(
                                    imageVector = if (uiState.hideBalances) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = if (uiState.hideBalances) "Show Balances" else "Hide Balances",
                                    tint = mutedText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        PrivacyRevealText(
                            visibleText = "${uiState.currencySymbol} $formattedTotalWorth",
                            hiddenText = "${uiState.currencySymbol} •••••",
                            isHidden = uiState.hideBalances,
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp),
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = netBadgeBg
                        ) {
                            PrivacyRevealText(
                                visibleText = netBadgeVisibleText,
                                hiddenText = "Hidden",
                                isHidden = uiState.hideBalances,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = netBadgeColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = innerBg.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                            modifier = Modifier.testTag("today_spend_badge")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(if (uiState.todaySpend > 0.0) expenseHighlight else skyAccent)
                                )
                                PrivacyRevealText(
                                    visibleText = "Today ${uiState.currencySymbol}$formattedTodaySpend",
                                    hiddenText = "Today •••",
                                    isHidden = uiState.hideBalances,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFFCBD5E1)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Income & Expense Side-by-Side KPI Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OverviewCashflowTile(
                        label = "Income",
                        visibleAmount = "+${uiState.currencySymbol}$formattedIncome",
                        hiddenAmount = "${uiState.currencySymbol} ••••",
                        isHidden = uiState.hideBalances,
                        icon = Icons.Default.ArrowDownward,
                        accentColor = incomeGreen,
                        highlightColor = incomeHighlight,
                        modifier = Modifier.weight(1f)
                    )
                    OverviewCashflowTile(
                        label = "Expense",
                        visibleAmount = "-${uiState.currencySymbol}$formattedExpense",
                        hiddenAmount = "${uiState.currencySymbol} ••••",
                        isHidden = uiState.hideBalances,
                        icon = Icons.Default.ArrowUpward,
                        accentColor = expenseRed,
                        highlightColor = expenseHighlight,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 3. Money Given to Others Callout (Tap navigates to People)
        if (uiState.totalLentPending > 0) {
            item(key = "overview_lent_callout", contentType = "lent_callout") {
                val animLentPending = rememberAnimatedDouble(uiState.totalLentPending)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, lentAccent.copy(alpha = 0.32f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(onClick = onNavigateToPeople)
                        .testTag("lent_summary_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(lentAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = lentHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Money Given to Others",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (uiState.hideBalances) {
                                    "${uiState.currencySymbol} •••• pending • ${uiState.unsettledLentCount} ${if (uiState.unsettledLentCount == 1) "entry" else "entries"}"
                                } else {
                                    "${uiState.currencySymbol}${formatRollingAmount(animLentPending, uiState.totalLentPending, currencyFormatter)} pending • ${uiState.unsettledLentCount} ${if (uiState.unsettledLentCount == 1) "entry" else "entries"}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = lentHighlight
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "View People",
                            tint = mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 4. Accounts Horizontal Filter Strip (Sleek Midnight Slate Pills)
        item(key = "overview_accounts_strip", contentType = "accounts_strip") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Accounts",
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
                            text = "${uiState.accounts.size} active",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = uiState.selectedAccountFilterId == null
                    LiquidGlassFilterChip(
                        selected = allSelected,
                        onClick = { onAccountFilterChange(null) },
                        accentColor = Color(0xFF38BDF8),
                        idleBgColor = cardBg
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            tint = if (allSelected) Color.White else mutedText,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "All Accounts",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (allSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (allSelected) Color.White else Color(0xFFCBD5E1),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    uiState.accounts.forEach { accWithBal ->
                        val isSelected = uiState.selectedAccountFilterId == accWithBal.account.id
                        val accColor = Color(accWithBal.account.colorHex)
                        LiquidGlassFilterChip(
                            selected = isSelected,
                            onClick = {
                                onAccountFilterChange(
                                    if (isSelected) null else accWithBal.account.id
                                )
                            },
                            accentColor = accColor,
                            idleBgColor = cardBg
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accColor)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = accWithBal.account.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.hideBalances) {
                                    "${uiState.currencySymbol} ••••"
                                } else {
                                    "${uiState.currencySymbol}${currencyFormatter.format(accWithBal.calculatedBalance)}"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else mutedText,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // 5. Transactions Header & Sleek Single-Line Search Bar
        item(key = "overview_search_filters", contentType = "search_filters") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Transactions",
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
                            text = "${uiState.filteredTransactions.size} ${if (uiState.filteredTransactions.size == 1) "entry" else "entries"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            text = "Search category, person, account, or note...",
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = mutedText,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotBlank()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = "Clear search",
                                    tint = mutedText,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = innerBg,
                        unfocusedContainerColor = cardBg,
                        focusedBorderColor = skyAccent,
                        unfocusedBorderColor = subtleBorder,
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White,
                        cursorColor = skyAccent,
                        focusedPlaceholderColor = Color(0xFF64748B),
                        unfocusedPlaceholderColor = Color(0xFF64748B)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("overview_search_input"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Compact Type Filter Pills (All / Expense / Income / People)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .testTag("overview_type_filter_row"),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OverviewTypeFilter.entries.forEach { filter ->
                        val isSelected = uiState.selectedTypeFilter == filter
                        val chipAccent = when (filter) {
                            OverviewTypeFilter.ALL -> skyAccent
                            OverviewTypeFilter.EXPENSE -> expenseRed
                            OverviewTypeFilter.INCOME -> incomeGreen
                            OverviewTypeFilter.PEOPLE -> lentAccent
                        }
                        val dotColor = when (filter) {
                            OverviewTypeFilter.ALL -> skyAccent
                            OverviewTypeFilter.EXPENSE -> expenseHighlight
                            OverviewTypeFilter.INCOME -> incomeHighlight
                            OverviewTypeFilter.PEOPLE -> lentHighlight
                        }
                        LiquidGlassFilterChip(
                            selected = isSelected,
                            onClick = {
                                if (filter == OverviewTypeFilter.ALL) {
                                    onCategoryFilterChange(null)
                                }
                                onTypeFilterChange(filter)
                            },
                            accentColor = chipAccent,
                            idleBgColor = cardBg,
                            modifier = Modifier.testTag("overview_type_filter_${filter.name.lowercase()}")
                        ) {
                            if (filter != OverviewTypeFilter.ALL) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) Color.White else dotColor)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Dismissible active category filter chip (set from Analytics -> View all in Overview)
                AnimatedVisibility(
                    visible = uiState.selectedCategoryFilter != null,
                    enter = fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = fadeOut(tween(140)) + shrinkVertically(tween(160))
                ) {
                    val activeCategory = uiState.selectedCategoryFilter.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidGlassFilterChip(
                            selected = true,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCategoryFilterChange(null)
                            },
                            accentColor = expenseRed,
                            idleBgColor = cardBg,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("overview_active_category_filter_chip")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(expenseHighlight)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeCategory,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "Clear category filter",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Date-Grouped Sticky Header Transactions List or Refined Empty State
        if (groupedTransactions.isEmpty()) {
            item(key = "overview_empty_state", contentType = "empty_state") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(innerBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(skyAccent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = skyAccent,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = if (hasActiveFilters) "No matching entries" else "No entries yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (hasActiveFilters) {
                                "Try a different keyword or reset your active filters."
                            } else {
                                "Record your expenses, income, or money given to people to see your activity here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        if (hasActiveFilters) {
                            FrostedGlassButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSearchChange("")
                                    onTypeFilterChange(OverviewTypeFilter.ALL)
                                    onAccountFilterChange(null)
                                    onCategoryFilterChange(null)
                                },
                                accentColor = skyAccent,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("clear_overview_filters_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Clear,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Clear Filters",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            FrostedGlassButton(
                                onClick = onAddTransactionClick,
                                accentColor = actionBlue,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .height(46.dp)
                                    .testTag("empty_add_entry_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Add First Entry",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        } else {
            groupedTransactions.forEach { group ->
                item(
                    key = "date_header_${group.dayKey}",
                    contentType = "date_sticky_header"
                ) {
                    OverviewDateStickyHeader(
                        label = group.label,
                        isToday = group.isToday,
                        entryCount = group.transactions.size,
                        dailyNet = group.dailyNet,
                        currencySymbol = uiState.currencySymbol,
                        hideBalances = uiState.hideBalances
                    )
                }

                items(
                    items = group.transactions,
                    key = { it.id },
                    contentType = { "transaction_card" }
                ) { tx ->
                    SwipeableTransactionContainer(
                        isQuickActionsOpen = expandedActionTxId == tx.id,
                        onToggleQuickActions = { open ->
                            expandedActionTxId = if (open) tx.id else null
                        },
                        onSwipeDelete = {
                            if (expandedActionTxId == tx.id) expandedActionTxId = null
                            onDeleteTransaction(tx)
                        },
                        onEditClick = { onTransactionClick(tx) },
                        onDuplicateClick = { onDuplicateTransaction(tx) },
                        modifier = Modifier.animateItem(
                            fadeInSpec = OverviewItemFadeInSpec,
                            fadeOutSpec = OverviewItemFadeOutSpec,
                            placementSpec = OverviewItemPlacementSpec
                        )
                    ) {
                        TransactionItemCard(
                            transaction = tx,
                            accountName = accountNameMap[tx.accountId] ?: "Account",
                            toAccountName = tx.toAccountId?.let { accountNameMap[it] ?: "Account" },
                            currencySymbol = uiState.currencySymbol,
                            onClick = {
                                expandedActionTxId = null
                                onTransactionClick(tx)
                            },
                            onDelete = { onDeleteTransaction(tx) },
                            onToggleSettled = { onToggleSettled(tx) },
                            showDeleteButton = false
                        )
                    }
                }
            }
        }
    }
}

@Immutable
private data class TransactionDateGroup(
    val dayKey: String,
    val label: String,
    val isToday: Boolean,
    val dailyNet: Double,
    val transactions: List<TransactionEntity>
)

private fun groupTransactionsByDate(transactions: List<TransactionEntity>): List<TransactionDateGroup> {
    if (transactions.isEmpty()) return emptyList()

    val todayCal = Calendar.getInstance()
    val todayYear = todayCal.get(Calendar.YEAR)
    val todayDayOfYear = todayCal.get(Calendar.DAY_OF_YEAR)

    val yesterdayCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val yesterdayYear = yesterdayCal.get(Calendar.YEAR)
    val yesterdayDayOfYear = yesterdayCal.get(Calendar.DAY_OF_YEAR)

    val cal = Calendar.getInstance()
    val orderedMap = LinkedHashMap<Int, MutableList<TransactionEntity>>()
    val labels = HashMap<Int, Pair<String, Boolean>>()

    for (tx in transactions) {
        cal.timeInMillis = tx.timestamp
        val txYear = cal.get(Calendar.YEAR)
        val txDayOfYear = cal.get(Calendar.DAY_OF_YEAR)
        val intKey = txYear * 1000 + txDayOfYear
        val list = orderedMap.getOrPut(intKey) { mutableListOf() }
        list.add(tx)

        if (!labels.containsKey(intKey)) {
            val isToday = txYear == todayYear && txDayOfYear == todayDayOfYear
            val isYesterday = txYear == yesterdayYear && txDayOfYear == yesterdayDayOfYear
            val label = when {
                isToday -> "Today"
                isYesterday -> "Yesterday"
                txYear == todayYear -> FormatCache.formatDayMonth(tx.timestamp)
                else -> FormatCache.formatDayMonthYear(tx.timestamp)
            }
            labels[intKey] = label to isToday
        }
    }

    return orderedMap.map { (intKey, txList) ->
        val (label, isToday) = labels[intKey] ?: (intKey.toString() to false)
        var dailyNet = 0.0
        for (tx in txList) {
            when (tx.type) {
                TransactionType.INCOME.name -> dailyNet += tx.amount
                TransactionType.EXPENSE.name -> dailyNet -= tx.amount
                TransactionType.LENT.name -> {
                    if (tx.category.equals("Got from Person", ignoreCase = true)) {
                        dailyNet += tx.amount
                    } else {
                        dailyNet -= tx.amount
                    }
                }
            }
        }
        TransactionDateGroup(
            dayKey = intKey.toString(),
            label = label,
            isToday = isToday,
            dailyNet = dailyNet,
            transactions = txList
        )
    }
}

@Composable
private fun OverviewDateStickyHeader(
    label: String,
    isToday: Boolean,
    entryCount: Int,
    dailyNet: Double,
    currencySymbol: String,
    hideBalances: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(StickyHeaderBg)
            .padding(top = 6.dp, bottom = 6.dp)
            .testTag("date_sticky_header_${label.replace(" ", "_").lowercase()}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isToday) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(StickyHeaderSkyAccent)
                    )
                    Spacer(modifier = Modifier.width(7.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (isToday) Color.White else StickyHeaderDateTextColor
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$entryCount ${if (entryCount == 1) "entry" else "entries"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = StickyHeaderCountColor
                )
                if (!hideBalances && abs(dailyNet) >= 0.01) {
                    val isPositive = dailyNet > 0.0
                    val netLabel = remember(dailyNet, currencySymbol) {
                        if (isPositive) {
                            "+$currencySymbol${FormatCache.formatCurrency(dailyNet)}"
                        } else {
                            "-$currencySymbol${FormatCache.formatCurrency(abs(dailyNet))}"
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(StickyHeaderBadgeShape)
                            .background(if (isPositive) StickyHeaderPositiveBg else StickyHeaderNegativeBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = netLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPositive) StickyHeaderIncomeHighlight else StickyHeaderExpenseHighlight
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(StickyHeaderDividerColor)
        )
    }
}

@Composable
private fun OverviewCashflowTile(
    label: String,
    visibleAmount: String,
    hiddenAmount: String,
    isHidden: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    highlightColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1B2432),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.06f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = highlightColor,
                    modifier = Modifier.size(17.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF94A3B8),
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                PrivacyRevealText(
                    visibleText = visibleAmount,
                    hiddenText = hiddenAmount,
                    isHidden = isHidden,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                    fontWeight = FontWeight.Bold,
                    color = highlightColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

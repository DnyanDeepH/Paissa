package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import com.example.data.local.entity.TransactionEntity
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LiquidGlassCalendarNavBar
import com.example.ui.components.TransactionItemCard
import com.example.ui.viewmodel.PaisaUiState
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

@Composable
fun OverviewScreen(
    uiState: PaisaUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onResetMonth: () -> Unit,
    onSelectCalendarDate: (year: Int, monthZeroBased: Int, dayOfMonth: Int, filterByDay: Boolean) -> Unit = { _, _, _, _ -> },
    onSearchChange: (String) -> Unit,
    onAccountFilterChange: (Long?) -> Unit,
    onTransactionClick: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onToggleSettled: (TransactionEntity) -> Unit,
    onAddTransactionClick: () -> Unit,
    onNavigateToPeople: () -> Unit,
    onToggleHideBalances: () -> Unit = {},
    onLoadDemoData: () -> Unit = {},
    onExportPdf: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    val accountsRaw = remember(uiState.accounts) {
        uiState.accounts.map { it.account }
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
    val lentAccent = Color(0xFFFF6D00)
    val lentHighlight = Color(0xFFFFAB40)
    val skyAccent = Color(0xFF38BDF8)
    val actionBlue = Color(0xFF0284C7)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("overview_screen"),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 8.dp,
            bottom = 148.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Calendar / Date & Month Selector Bar
        item {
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

        // 2. Executive Total Balance & Cashflow Card
        item {
            val netSavings = uiState.monthlyNetSavings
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
            val netBadgeText = when {
                uiState.hideBalances -> "Hidden"
                netSavings > 0.0 -> "+${uiState.currencySymbol}${currencyFormatter.format(netSavings)} net"
                netSavings < 0.0 -> "-${uiState.currencySymbol}${currencyFormatter.format(abs(netSavings))} net"
                else -> "Net ${uiState.currencySymbol}0"
            }

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("net_worth_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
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
                                    onClick = onToggleHideBalances,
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
                            Text(
                                text = if (uiState.hideBalances) {
                                    "${uiState.currencySymbol} •••••"
                                } else {
                                    "${uiState.currencySymbol} ${currencyFormatter.format(uiState.totalNetWorth)}"
                                },
                                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = netBadgeBg
                        ) {
                            Text(
                                text = netBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = netBadgeColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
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
                            amount = if (uiState.hideBalances) {
                                "${uiState.currencySymbol} ••••"
                            } else {
                                "+${uiState.currencySymbol}${currencyFormatter.format(uiState.monthlyTotalIncome)}"
                            },
                            icon = Icons.Default.ArrowDownward,
                            accentColor = incomeGreen,
                            highlightColor = incomeHighlight,
                            modifier = Modifier.weight(1f)
                        )
                        OverviewCashflowTile(
                            label = "Expense",
                            amount = if (uiState.hideBalances) {
                                "${uiState.currencySymbol} ••••"
                            } else {
                                "-${uiState.currencySymbol}${currencyFormatter.format(uiState.monthlyTotalExpense)}"
                            },
                            icon = Icons.Default.ArrowUpward,
                            accentColor = expenseRed,
                            highlightColor = expenseHighlight,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 3. Money Given to Others Callout (Tap navigates to People)
        if (uiState.totalLentPending > 0) {
            item {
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
                                    "${uiState.currencySymbol}${currencyFormatter.format(uiState.totalLentPending)} pending • ${uiState.unsettledLentCount} ${if (uiState.unsettledLentCount == 1) "entry" else "entries"}"
                                },
                                style = MaterialTheme.typography.labelSmall,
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
        item {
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (allSelected) Color(0xFF283548) else cardBg,
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (allSelected) Color.White.copy(alpha = 0.24f) else subtleBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onAccountFilterChange(null) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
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
                    }

                    uiState.accounts.forEach { accWithBal ->
                        val isSelected = uiState.selectedAccountFilterId == accWithBal.account.id
                        val accColor = Color(accWithBal.account.colorHex)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) accColor.copy(alpha = 0.22f) else cardBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.2.dp else 1.dp,
                                color = if (isSelected) accColor else subtleBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onAccountFilterChange(
                                        if (isSelected) null else accWithBal.account.id
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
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
                                    text = "${uiState.currencySymbol}${currencyFormatter.format(accWithBal.calculatedBalance)}",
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
        }

        // 5. Transactions Header & Sleek Single-Line Search Bar
        item {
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
                            text = "Search category, person, or note...",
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
            }
        }

        // 6. Transactions List or Refined Empty State
        if (uiState.filteredTransactions.isEmpty()) {
            item {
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
                            text = if (uiState.searchQuery.isNotBlank()) "No matching entries" else "No entries yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = if (uiState.searchQuery.isNotBlank()) {
                                "Try a different keyword or clear the search filter."
                            } else {
                                "Record your expenses, income, or money given to people to see your activity here."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = mutedText,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(18.dp))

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
        } else {
            items(
                items = uiState.filteredTransactions,
                key = { it.id }
            ) { tx ->
                TransactionItemCard(
                    transaction = tx,
                    accounts = accountsRaw,
                    currencySymbol = uiState.currencySymbol,
                    onClick = { onTransactionClick(tx) },
                    onDelete = { onDeleteTransaction(tx) },
                    onToggleSettled = { onToggleSettled(tx) }
                )
            }
        }
    }
}

@Composable
private fun OverviewCashflowTile(
    label: String,
    amount: String,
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
                Text(
                    text = amount,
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

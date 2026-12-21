package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.DeletedTransactionEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LiquidGlassFilterChip
import com.example.util.FormatCache
import java.text.NumberFormat
import java.util.Locale

private val HistoryCardShape = RoundedCornerShape(16.dp)
private val HistoryIconShape = RoundedCornerShape(11.dp)
private val HistoryCardBg = Color(0xFF1B2432)
private val HistoryCardBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
private val HistoryDividerColor = Color.White.copy(alpha = 0.06f)
private val HistoryMutedText = Color(0xFF94A3B8)
private val HistoryMutedDotColor = Color(0xFF94A3B8).copy(alpha = 0.6f)
private val HistoryNoteColor = Color(0xFFCBD5E1)
private val HistoryDeletedDateColor = Color(0xFF64748B)
private val HistoryIncomeHighlight = Color(0xFF69F0AE)
private val HistoryExpenseHighlight = Color(0xFFFF8A80)
private val HistoryLentAccentBg = Color(0xFFFF6D00).copy(alpha = 0.16f)
private val HistoryGotAccentBg = Color(0xFF00C853).copy(alpha = 0.16f)
private val HistoryLentHighlight = Color(0xFFFFAB40)
private val HistorySkyAccent = Color(0xFF38BDF8)
private val HistorySkyAccentBg = Color(0xFF38BDF8).copy(alpha = 0.16f)
private val HistoryActionBlue = Color(0xFF0284C7)

private enum class HistoryTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Expense"),
    INCOME("Income"),
    PEOPLE("People"),
    TRANSFER("Transfer")
}

@Composable
fun DeletedHistoryDialog(
    items: List<DeletedTransactionEntity>,
    currencySymbol: String,
    hideBalances: Boolean,
    onRestore: (DeletedTransactionEntity) -> Unit,
    onDeletePermanently: (Long) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    var activeFilter by remember { mutableStateOf(HistoryTypeFilter.ALL) }
    var confirmClearAll by remember { mutableStateOf(false) }

    val filteredItems = remember(items, activeFilter) {
        when (activeFilter) {
            HistoryTypeFilter.ALL -> items
            HistoryTypeFilter.EXPENSE -> items.filter { it.type == TransactionType.EXPENSE.name }
            HistoryTypeFilter.INCOME -> items.filter { it.type == TransactionType.INCOME.name }
            HistoryTypeFilter.PEOPLE -> items.filter { it.type == TransactionType.LENT.name }
            HistoryTypeFilter.TRANSFER -> items.filter { it.type == TransactionType.TRANSFER.name }
        }
    }

    val cardBg = Color(0xFF131923)
    val innerBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)
    val skyAccent = Color(0xFF38BDF8)
    val actionBlue = Color(0xFF0284C7)
    val incomeGreen = Color(0xFF00C853)
    val incomeHighlight = Color(0xFF69F0AE)
    val expenseRed = Color(0xFFFF3D57)
    val expenseHighlight = Color(0xFFFF8A80)
    val lentAccent = Color(0xFFFF6D00)
    val lentHighlight = Color(0xFFFFAB40)
    val amberAccent = Color(0xFFF59E0B)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cardBg,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.84f)
                .testTag("deleted_history_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(amberAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = amberAccent,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "History",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (items.isEmpty()) {
                                "Deleted transactions appear here"
                            } else {
                                "${items.size} deleted ${if (items.size == 1) "entry" else "entries"} • Restore independently"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("close_history_dialog_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close History",
                            tint = mutedText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = subtleBorder)
                Spacer(modifier = Modifier.height(10.dp))

                // Type Filter Pills
                if (items.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("history_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HistoryTypeFilter.entries.forEach { filter ->
                            val isSelected = activeFilter == filter
                            val chipAccent = when (filter) {
                                HistoryTypeFilter.ALL -> skyAccent
                                HistoryTypeFilter.EXPENSE -> expenseRed
                                HistoryTypeFilter.INCOME -> incomeGreen
                                HistoryTypeFilter.PEOPLE -> lentAccent
                                HistoryTypeFilter.TRANSFER -> actionBlue
                            }
                            val count = when (filter) {
                                HistoryTypeFilter.ALL -> items.size
                                HistoryTypeFilter.EXPENSE -> items.count { it.type == TransactionType.EXPENSE.name }
                                HistoryTypeFilter.INCOME -> items.count { it.type == TransactionType.INCOME.name }
                                HistoryTypeFilter.PEOPLE -> items.count { it.type == TransactionType.LENT.name }
                                HistoryTypeFilter.TRANSFER -> items.count { it.type == TransactionType.TRANSFER.name }
                            }
                            LiquidGlassFilterChip(
                                selected = isSelected,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    activeFilter = filter
                                },
                                accentColor = chipAccent,
                                idleBgColor = innerBg,
                                modifier = Modifier.testTag("history_filter_${filter.name.lowercase()}")
                            ) {
                                Text(
                                    text = if (count > 0 && filter != HistoryTypeFilter.ALL) {
                                        "${filter.label} ($count)"
                                    } else {
                                        filter.label
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Deleted Transactions List or Empty State
                if (filteredItems.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = 24.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(innerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = null,
                                    tint = amberAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (items.isEmpty()) "History is empty" else "No ${activeFilter.label.lowercase()} entries",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (items.isEmpty()) {
                                    "Deleted expenses, income, transfers, and people entries will be stored here so you can restore any of them anytime."
                                } else {
                                    "No deleted ${activeFilter.label.lowercase()} transactions found."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = mutedText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("deleted_history_list"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(bottom = 8.dp)
                    ) {
                        items(
                            items = filteredItems,
                            key = { it.historyId },
                            contentType = { "history_item_card" }
                        ) { item ->
                            DeletedHistoryItemCard(
                                item = item,
                                currencySymbol = currencySymbol,
                                currencyFormatter = currencyFormatter,
                                hideBalances = hideBalances,
                                onRestore = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onRestore(item)
                                },
                                onDeletePermanently = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onDeletePermanently(item.historyId)
                                },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = tween(220),
                                    fadeOutSpec = tween(180),
                                    placementSpec = spring(dampingRatio = 0.78f, stiffness = 380f)
                                )
                            )
                        }
                    }
                }

                // Inline Clear All Confirmation Banner
                AnimatedVisibility(
                    visible = confirmClearAll && items.isNotEmpty(),
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = expenseRed.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, expenseRed.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Permanently erase all ${items.size} items?",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            FrostedGlassButton(
                                onClick = { confirmClearAll = false },
                                accentColor = Color(0xFF475569),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier.height(34.dp)
                            ) {
                                Text("Cancel", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            FrostedGlassButton(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    confirmClearAll = false
                                    onClearAll()
                                },
                                accentColor = expenseRed,
                                contentColor = Color.White,
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(34.dp)
                                    .testTag("confirm_clear_history_btn")
                            ) {
                                Text("Erase", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Footer Bar
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = subtleBorder)
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (items.isNotEmpty()) {
                        FrostedGlassButton(
                            onClick = { confirmClearAll = !confirmClearAll },
                            accentColor = expenseRed,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(13.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("clear_all_history_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Clear History", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }

                    FrostedGlassButton(
                        onClick = onDismiss,
                        accentColor = Color(0xFF475569),
                        contentColor = Color.White,
                        shape = RoundedCornerShape(13.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun DeletedHistoryItemCard(
    item: DeletedTransactionEntity,
    currencySymbol: String,
    currencyFormatter: NumberFormat,
    hideBalances: Boolean,
    onRestore: () -> Unit,
    onDeletePermanently: () -> Unit,
    modifier: Modifier = Modifier
) {
    val type = remember(item.type) { TransactionType.fromString(item.type) }
    val categoryItem = remember(item.category, type) {
        DefaultCategories.getCategory(item.category, type)
    }
    val originalDateStr = remember(item.timestamp) {
        FormatCache.formatTxTimeFull(item.timestamp)
    }
    val deletedDateStr = remember(item.deletedAt) {
        FormatCache.formatDeletedTime(item.deletedAt)
    }

    val isGotFromPerson = type == TransactionType.LENT &&
        item.category.equals("Got from Person", ignoreCase = true)

    val amountColor = when (type) {
        TransactionType.INCOME -> HistoryIncomeHighlight
        TransactionType.EXPENSE -> HistoryExpenseHighlight
        TransactionType.TRANSFER -> HistorySkyAccent
        TransactionType.LENT -> if (isGotFromPerson) HistoryIncomeHighlight else HistoryLentHighlight
    }

    val prefix = when (type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        TransactionType.TRANSFER -> "⇄ "
        TransactionType.LENT -> if (isGotFromPerson) "+" else "-"
    }

    val title = when (type) {
        TransactionType.TRANSFER -> "Transfer"
        TransactionType.LENT -> item.personName?.takeIf { it.isNotBlank() } ?: "Person"
        else -> item.category
    }

    val iconTint = when {
        type == TransactionType.LENT && isGotFromPerson -> HistoryIncomeHighlight
        type == TransactionType.LENT -> HistoryLentHighlight
        type == TransactionType.TRANSFER -> HistorySkyAccent
        else -> categoryItem.color
    }
    val badgeBg = when {
        type == TransactionType.LENT && isGotFromPerson -> HistoryGotAccentBg
        type == TransactionType.LENT -> HistoryLentAccentBg
        type == TransactionType.TRANSFER -> HistorySkyAccentBg
        else -> remember(categoryItem.color) { categoryItem.color.copy(alpha = 0.16f) }
    }

    val accountDisplay = remember(type, item.accountName, item.toAccountName) {
        if (type == TransactionType.TRANSFER && !item.toAccountName.isNullOrBlank()) {
            "${item.accountName.ifBlank { "Account" }} → ${item.toAccountName}"
        } else {
            item.accountName.ifBlank { "Account" }
        }
    }

    val formattedAmount = remember(hideBalances, item.amount, prefix, currencySymbol) {
        if (hideBalances) {
            "$prefix$currencySymbol ••••"
        } else {
            "$prefix$currencySymbol${FormatCache.formatCurrency(item.amount)}"
        }
    }

    val titleSmall = MaterialTheme.typography.titleSmall
    val amountTextStyle = remember(titleSmall) { titleSmall.copy(fontFeatureSettings = "tnum") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(HistoryCardShape)
            .background(HistoryCardBg, HistoryCardShape)
            .border(HistoryCardBorder, HistoryCardShape)
            .padding(horizontal = 13.dp, vertical = 12.dp)
            .testTag("history_item_${item.historyId}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(HistoryIconShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                if (type != TransactionType.TRANSFER && type != TransactionType.LENT && !categoryItem.emoji.isNullOrBlank()) {
                    Text(
                        text = categoryItem.emoji,
                        fontSize = 19.sp
                    )
                } else {
                    Icon(
                        imageVector = when (type) {
                            TransactionType.TRANSFER -> Icons.Default.SwapHoriz
                            TransactionType.LENT -> Icons.Default.Person
                            else -> categoryItem.icon
                        },
                        contentDescription = title,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.note.isNotBlank()) {
                    Text(
                        text = item.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = HistoryNoteColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.padding(top = 2.dp)
                ) {
                    Text(
                        text = accountDisplay,
                        style = MaterialTheme.typography.labelSmall,
                        color = HistorySkyAccent,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = HistoryMutedDotColor
                    )
                    Text(
                        text = originalDateStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = HistoryMutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = formattedAmount,
                style = amountTextStyle,
                fontWeight = FontWeight.Bold,
                color = amountColor,
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(HistoryDividerColor)
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Deleted $deletedDateStr",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                color = HistoryDeletedDateColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = onDeletePermanently,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("history_perm_delete_${item.historyId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteForever,
                        contentDescription = "Delete permanently",
                        tint = HistoryExpenseHighlight.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }

                FrostedGlassButton(
                    onClick = onRestore,
                    accentColor = HistoryActionBlue,
                    contentColor = Color.White,
                    shape = HistoryIconShape,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier
                        .height(36.dp)
                        .testTag("history_restore_${item.historyId}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Restore,
                        contentDescription = "Restore entry",
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Restore",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

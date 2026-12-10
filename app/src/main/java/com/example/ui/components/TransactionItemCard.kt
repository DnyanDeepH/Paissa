package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TransactionItemCard(
    transaction: TransactionEntity,
    accounts: List<AccountEntity>,
    currencySymbol: String = "₹",
    onClick: () -> Unit,
    onDelete: () -> Unit,
    onToggleSettled: (() -> Unit)? = null,
    showDeleteButton: Boolean = false,
    modifier: Modifier = Modifier
) {
    val type = remember(transaction.type) { TransactionType.fromString(transaction.type) }
    val categoryItem = remember(transaction.category, type) {
        DefaultCategories.getCategory(transaction.category, type)
    }

    val accountName = remember(transaction.accountId, accounts) {
        accounts.firstOrNull { it.id == transaction.accountId }?.name ?: "Account"
    }

    val toAccountName = remember(transaction.toAccountId, accounts) {
        if (transaction.toAccountId != null) {
            accounts.firstOrNull { it.id == transaction.toAccountId }?.name ?: "Account"
        } else null
    }

    val timeFormatted = remember(transaction.timestamp) {
        val sdf = SimpleDateFormat("h:mm a, d MMM", Locale.getDefault())
        sdf.format(Date(transaction.timestamp))
    }

    val currencyFormatter = remember {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
    }

    val cardBg = Color(0xFF131923)
    val subtleBorder = Color.White.copy(alpha = 0.10f)
    val mutedText = Color(0xFF94A3B8)
    val incomeHighlight = Color(0xFF69F0AE)
    val expenseHighlight = Color(0xFFFF8A80)
    val lentAccent = Color(0xFFFF6D00)
    val lentHighlight = Color(0xFFFFAB40)
    val skyAccent = Color(0xFF38BDF8)

    val isGotFromPerson = type == TransactionType.LENT &&
        transaction.category.equals("Got from Person", ignoreCase = true)

    val amountColor = when (type) {
        TransactionType.INCOME -> incomeHighlight
        TransactionType.EXPENSE -> expenseHighlight
        TransactionType.TRANSFER -> skyAccent
        TransactionType.LENT -> if (isGotFromPerson) incomeHighlight else lentHighlight
    }

    val prefix = when (type) {
        TransactionType.INCOME -> "+"
        TransactionType.EXPENSE -> "-"
        TransactionType.TRANSFER -> "⇄ "
        TransactionType.LENT -> if (isGotFromPerson) "+" else "-"
    }

    val title = when (type) {
        TransactionType.TRANSFER -> "Transfer"
        TransactionType.LENT -> transaction.personName?.takeIf { it.isNotBlank() } ?: "Person"
        else -> transaction.category
    }

    val iconTint = when {
        type == TransactionType.LENT && isGotFromPerson -> incomeHighlight
        type == TransactionType.LENT -> lentHighlight
        type == TransactionType.TRANSFER -> skyAccent
        else -> categoryItem.color
    }
    val badgeBg = when {
        type == TransactionType.LENT && isGotFromPerson -> Color(0xFF00C853).copy(alpha = 0.16f)
        type == TransactionType.LENT -> lentAccent.copy(alpha = 0.16f)
        type == TransactionType.TRANSFER -> skyAccent.copy(alpha = 0.16f)
        else -> categoryItem.color.copy(alpha = 0.16f)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("tx_card_${transaction.id}"),
        color = cardBg,
        border = BorderStroke(1.dp, subtleBorder),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Rounded-square Category / Type Icon Badge
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (type) {
                        TransactionType.TRANSFER -> Icons.Default.SwapHoriz
                        TransactionType.LENT -> Icons.Default.Person
                        else -> categoryItem.icon
                    },
                    contentDescription = transaction.category,
                    tint = iconTint,
                    modifier = Modifier.size(21.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details (Title, Note, Account & Date)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (transaction.note.isNotBlank()) {
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCBD5E1),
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
                        text = if (type == TransactionType.TRANSFER && toAccountName != null) {
                            "$accountName → $toAccountName"
                        } else accountName,
                        style = MaterialTheme.typography.labelSmall,
                        color = skyAccent,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText.copy(alpha = 0.6f)
                    )
                    Text(
                        text = timeFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Clean Right-Aligned Amount (swipe left to delete)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "$prefix$currencySymbol${currencyFormatter.format(transaction.amount)}",
                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.Bold,
                    color = amountColor
                )

                if (showDeleteButton) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(28.dp)
                            .testTag("delete_tx_btn_${transaction.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Delete entry",
                            tint = mutedText.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

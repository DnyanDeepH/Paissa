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
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.util.FormatCache

private val TxCardShape = RoundedCornerShape(16.dp)
private val TxBadgeShape = RoundedCornerShape(12.dp)
private val TxCardBg = Color(0xFF131923)
private val TxSubtleBorder = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
private val TxMutedText = Color(0xFF94A3B8)
private val TxMutedDotColor = Color(0xFF94A3B8).copy(alpha = 0.6f)
private val TxNoteColor = Color(0xFFCBD5E1)
private val TxIncomeHighlight = Color(0xFF69F0AE)
private val TxExpenseHighlight = Color(0xFFFF8A80)
private val TxLentAccentBg = Color(0xFFFF6D00).copy(alpha = 0.16f)
private val TxGotAccentBg = Color(0xFF00C853).copy(alpha = 0.16f)
private val TxLentHighlight = Color(0xFFFFAB40)
private val TxSkyAccent = Color(0xFF38BDF8)
private val TxSkyAccentBg = Color(0xFF38BDF8).copy(alpha = 0.16f)

@Composable
fun TransactionItemCard(
    transaction: TransactionEntity,
    accountName: String,
    toAccountName: String? = null,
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

    val timeFormatted = remember(transaction.timestamp) {
        FormatCache.formatTxTimeShort(transaction.timestamp)
    }

    val formattedAmount = remember(transaction.amount) {
        FormatCache.formatCurrency(transaction.amount)
    }

    val isGotFromPerson = type == TransactionType.LENT &&
        transaction.category.equals("Got from Person", ignoreCase = true)

    val amountColor = when (type) {
        TransactionType.INCOME -> TxIncomeHighlight
        TransactionType.EXPENSE -> TxExpenseHighlight
        TransactionType.TRANSFER -> TxSkyAccent
        TransactionType.LENT -> if (isGotFromPerson) TxIncomeHighlight else TxLentHighlight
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
        type == TransactionType.LENT && isGotFromPerson -> TxIncomeHighlight
        type == TransactionType.LENT -> TxLentHighlight
        type == TransactionType.TRANSFER -> TxSkyAccent
        else -> categoryItem.color
    }
    val badgeBg = when {
        type == TransactionType.LENT && isGotFromPerson -> TxGotAccentBg
        type == TransactionType.LENT -> TxLentAccentBg
        type == TransactionType.TRANSFER -> TxSkyAccentBg
        else -> remember(categoryItem.color) { categoryItem.color.copy(alpha = 0.16f) }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(TxCardShape)
            .clickable(onClick = onClick)
            .testTag("tx_card_${transaction.id}"),
        color = TxCardBg,
        border = TxSubtleBorder,
        shape = TxCardShape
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
                    .clip(TxBadgeShape)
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
                        color = TxNoteColor,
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
                        color = TxSkyAccent,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                    Text(
                        text = "•",
                        style = MaterialTheme.typography.labelSmall,
                        color = TxMutedDotColor
                    )
                    Text(
                        text = timeFormatted,
                        style = MaterialTheme.typography.labelSmall,
                        color = TxMutedText,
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
                    text = "$prefix$currencySymbol$formattedAmount",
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
                            tint = TxMutedText.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.FrostedGlassButton
import com.example.util.MathExpressionEvaluator
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddMoneyToPersonDialog(
    personName: String,
    accounts: List<AccountEntity>,
    initialIsYouGot: Boolean = false,
    editingTransaction: TransactionEntity? = null,
    currencySymbol: String = "₹",
    onDismiss: () -> Unit,
    onConfirm: (amount: Double, accountId: Long, note: String, isYouGot: Boolean, timestamp: Long) -> Unit
) {
    val isEditing = editingTransaction != null
    var amountText by remember(editingTransaction) {
        mutableStateOf(
            editingTransaction?.let { MathExpressionEvaluator.formatEditableNumber(it.amount) } ?: ""
        )
    }
    var noteText by remember(editingTransaction) {
        mutableStateOf(editingTransaction?.note ?: "")
    }
    var isYouGot by remember(initialIsYouGot, editingTransaction) {
        mutableStateOf(
            editingTransaction?.category?.equals("Got from Person", ignoreCase = true) ?: initialIsYouGot
        )
    }
    var selectedAccountId by remember(editingTransaction) {
        val preferred = editingTransaction?.accountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
            ?: 0L
        mutableLongStateOf(preferred)
    }
    var timestamp by remember(editingTransaction) {
        mutableLongStateOf(editingTransaction?.timestamp ?: System.currentTimeMillis())
    }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    val formattedEntryDate = remember(timestamp) {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }

    val quickAmounts = listOf(
        500 to "+${currencySymbol}500",
        1000 to "+${currencySymbol}1K",
        2000 to "+${currencySymbol}2K",
        5000 to "+${currencySymbol}5K"
    )

    val dialogBg = Color(0xFF131923)
    val cardBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.14f)
    val slateAccent = Color(0xFF64748B)
    val gaveAccent = Color(0xFFFF6D00)
    val gaveHighlight = Color(0xFFFFAB40)
    val gotAccent = Color(0xFF00C853)
    val gotHighlight = Color(0xFF69F0AE)
    val activeAccent = if (isYouGot) gotAccent else gaveAccent
    val activeHighlight = if (isYouGot) gotHighlight else gaveHighlight

    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = cardBg,
        unfocusedContainerColor = cardBg,
        focusedBorderColor = activeHighlight,
        unfocusedBorderColor = subtleBorder,
        focusedLabelColor = activeHighlight,
        unfocusedLabelColor = Color(0xFF94A3B8),
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        cursorColor = Color.White,
        focusedPlaceholderColor = Color(0xFF64748B),
        unfocusedPlaceholderColor = Color(0xFF64748B)
    )

    val amount = amountText.toDoubleOrNull() ?: 0.0
    val isValid = amount > 0 && selectedAccountId != 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = dialogBg,
            border = BorderStroke(1.dp, subtleBorder),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Header Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(activeAccent.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = personName,
                            tint = activeHighlight,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                isEditing && isYouGot -> "Edit You Got • $personName"
                                isEditing -> "Edit You Gave • $personName"
                                isYouGot -> "You Got • $personName"
                                else -> "You Gave • $personName"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                isEditing && isYouGot -> "Update money received from $personName"
                                isEditing -> "Update money given to $personName"
                                isYouGot -> "Record money received from $personName"
                                else -> "Record money given to $personName"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF94A3B8),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.10f))
                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Mode Toggle: You Gave vs You Got
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (!isYouGot) gaveAccent.copy(alpha = 0.28f) else cardBg,
                            border = BorderStroke(
                                width = if (!isYouGot) 1.4.dp else 1.dp,
                                color = if (!isYouGot) gaveHighlight else subtleBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isYouGot = false }
                                .testTag("dialog_mode_you_gave")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "You Gave ($currencySymbol)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!isYouGot) Color.White else Color(0xFF94A3B8),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isYouGot) gotAccent.copy(alpha = 0.28f) else cardBg,
                            border = BorderStroke(
                                width = if (isYouGot) 1.4.dp else 1.dp,
                                color = if (isYouGot) gotHighlight else subtleBorder
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { isYouGot = true }
                                .testTag("dialog_mode_you_got")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "You Got ($currencySymbol)",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isYouGot) Color.White else Color(0xFF94A3B8),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Amount Input + Equal-Width Quick Amount Pills
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = amountText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() || it == '.' }
                                if (filtered.count { it == '.' } <= 1) {
                                    amountText = filtered
                                }
                            },
                            label = {
                                Text(if (isYouGot) "Amount Received ($currencySymbol)" else "Amount Given ($currencySymbol)")
                            },
                            placeholder = { Text("0") },
                            leadingIcon = {
                                Text(
                                    text = currencySymbol,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = activeHighlight
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(14.dp),
                            colors = textFieldColors,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("person_money_amount_input"),
                            singleLine = true
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            quickAmounts.forEach { (amt, label) ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = cardBg,
                                    border = BorderStroke(1.dp, subtleBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            val current = amountText.toDoubleOrNull() ?: 0.0
                                            amountText = (current + amt).toLong().toString()
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Entry Date Selector (Opens Floating Calendar Window)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        border = BorderStroke(1.dp, subtleBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showDatePickerDialog = true }
                            .testTag("person_money_date_picker_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = "Entry Date",
                                    tint = activeHighlight,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Date",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF94A3B8)
                                    )
                                    Text(
                                        text = formattedEntryDate,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Change",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = activeHighlight
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Choose Date",
                                    tint = activeHighlight,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    // Account Selector Pills
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isYouGot) "Received Into Account" else "Paid From Account",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFCBD5E1)
                        )
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            accounts.forEach { acc ->
                                val isSelected = selectedAccountId == acc.id
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) activeAccent.copy(alpha = 0.28f) else cardBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 1.4.dp else 1.dp,
                                        color = if (isSelected) activeHighlight else subtleBorder
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { selectedAccountId = acc.id }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                        }
                                        Text(
                                            text = acc.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note (Optional)") },
                        placeholder = { Text("e.g. Lunch split, Emergency cash, Repayment") },
                        shape = RoundedCornerShape(14.dp),
                        colors = textFieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("person_money_note_input"),
                        singleLine = true
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Side-by-Side Footer Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FrostedGlassButton(
                        onClick = onDismiss,
                        accentColor = slateAccent,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .height(46.dp)
                    ) {
                        Text(
                            text = "Cancel",
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FrostedGlassButton(
                        onClick = {
                            if (isValid) {
                                onConfirm(amount, selectedAccountId, noteText.trim(), isYouGot, timestamp)
                            }
                        },
                        enabled = isValid,
                        accentColor = activeAccent,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1.15f)
                            .height(46.dp)
                            .testTag("confirm_give_money_btn")
                    ) {
                        Text(
                            text = when {
                                isEditing -> "Update Entry"
                                isYouGot -> "Save You Got"
                                else -> "Save You Gave"
                            },
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showDatePickerDialog) {
        FloatingCalendarDialog(
            initialTimeMillis = timestamp,
            isSpecificDaySelected = true,
            showFullMonthOption = false,
            onDismiss = { showDatePickerDialog = false },
            onDateSelected = { year, monthZeroBased, dayOfMonth, _ ->
                val cal = Calendar.getInstance().apply {
                    timeInMillis = timestamp
                    set(Calendar.YEAR, year)
                    set(Calendar.MONTH, monthZeroBased)
                    val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
                    set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
                }
                timestamp = cal.timeInMillis
                showDatePickerDialog = false
            }
        )
    }
}

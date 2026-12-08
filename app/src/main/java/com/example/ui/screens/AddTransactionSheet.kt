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
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CategoryItem
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.FrostedGlassButton
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddTransactionSheet(
    accounts: List<AccountEntity>,
    editingTransaction: TransactionEntity?,
    currencySymbol: String = "₹",
    defaultAccountId: Long? = null,
    expenseCategories: List<CategoryItem> = DefaultCategories.expenseCategories,
    incomeCategories: List<CategoryItem> = DefaultCategories.incomeCategories,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        accountId: Long,
        toAccountId: Long?,
        amount: Double,
        type: TransactionType,
        category: String,
        note: String,
        timestamp: Long,
        personName: String?,
        isSettled: Boolean
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val selectableTypes = remember {
        listOf(TransactionType.EXPENSE, TransactionType.INCOME, TransactionType.LENT)
    }

    var selectedType by remember {
        val initial = if (editingTransaction != null) {
            val parsed = TransactionType.fromString(editingTransaction.type)
            if (parsed == TransactionType.TRANSFER) TransactionType.EXPENSE else parsed
        } else {
            TransactionType.EXPENSE
        }
        mutableStateOf(initial)
    }

    var amountText by remember {
        mutableStateOf(
            if (editingTransaction != null) {
                if (editingTransaction.amount % 1.0 == 0.0) editingTransaction.amount.toLong().toString()
                else editingTransaction.amount.toString()
            } else ""
        )
    }

    val availableCategories = remember(selectedType, expenseCategories, incomeCategories) {
        if (selectedType == TransactionType.INCOME) incomeCategories
        else expenseCategories
    }

    var selectedCategory by remember {
        mutableStateOf(
            editingTransaction?.category ?: availableCategories.firstOrNull()?.name ?: "Other"
        )
    }

    var selectedAccountId by remember {
        val preferredAccountId = editingTransaction?.accountId
            ?: defaultAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
            ?: 0L
        mutableLongStateOf(preferredAccountId)
    }

    var personNameText by remember {
        mutableStateOf(editingTransaction?.personName ?: "")
    }

    val isSettledState = remember {
        editingTransaction?.isSettled ?: false
    }

    var noteText by remember {
        mutableStateOf(editingTransaction?.note ?: "")
    }

    var timestamp by remember {
        mutableLongStateOf(editingTransaction?.timestamp ?: System.currentTimeMillis())
    }

    var showDatePickerDialog by remember { mutableStateOf(false) }

    val formattedEntryDate = remember(timestamp) {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(timestamp))
    }

    // Midnight Slate Dark Mode palette + semantic per-type accents
    val sheetBg = Color(0xFF131923)
    val cardBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.14f)

    val expenseAccent = Color(0xFFFF3D57)
    val expenseHighlight = Color(0xFFFF8A80)
    val incomeAccent = Color(0xFF00C853)
    val incomeHighlight = Color(0xFF69F0AE)
    val lentAccent = Color(0xFFFF6D00)
    val lentHighlight = Color(0xFFFFAB40)

    val activeAccent = when (selectedType) {
        TransactionType.EXPENSE -> expenseAccent
        TransactionType.INCOME -> incomeAccent
        TransactionType.LENT -> lentAccent
        else -> expenseAccent
    }
    val activeHighlight = when (selectedType) {
        TransactionType.EXPENSE -> expenseHighlight
        TransactionType.INCOME -> incomeHighlight
        TransactionType.LENT -> lentHighlight
        else -> expenseHighlight
    }

    val standardFieldColors = OutlinedTextFieldDefaults.colors(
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

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = sheetBg,
        modifier = Modifier.testTag("add_transaction_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .imePadding()
                .verticalScroll(rememberScrollState())
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (editingTransaction != null) "Edit Entry" else "New Entry",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        text = when (selectedType) {
                            TransactionType.EXPENSE -> "Record a spending transaction"
                            TransactionType.INCOME -> "Record incoming money"
                            TransactionType.LENT -> "Record money given to a person"
                            else -> "Record transaction"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF94A3B8)
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Close",
                        tint = Color(0xFF94A3B8)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Semantic 3-Tab Segmented Selector (Expense, Income, Gave)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    selectableTypes.forEach { type ->
                        val isSelected = selectedType == type
                        val tabAccent = when (type) {
                            TransactionType.EXPENSE -> expenseAccent
                            TransactionType.INCOME -> incomeAccent
                            TransactionType.LENT -> lentAccent
                            else -> expenseAccent
                        }
                        val tabHighlight = when (type) {
                            TransactionType.EXPENSE -> expenseHighlight
                            TransactionType.INCOME -> incomeHighlight
                            TransactionType.LENT -> lentHighlight
                            else -> expenseHighlight
                        }
                        val tabLabel = when (type) {
                            TransactionType.EXPENSE -> "Expense"
                            TransactionType.INCOME -> "Income"
                            TransactionType.LENT -> "Gave"
                            else -> "Expense"
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) tabAccent.copy(alpha = 0.28f) else Color.Transparent,
                            border = if (isSelected) BorderStroke(1.2.dp, tabHighlight) else null,
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    selectedType = type
                                    val cats = if (type == TransactionType.INCOME) incomeCategories
                                    else expenseCategories
                                    selectedCategory = cats.firstOrNull()?.name ?: "Other"
                                }
                                .testTag("type_seg_${type.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color(0xFF94A3B8),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Directly Typeable Amount Window with always-visible currency symbol
            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() || it == '.' }
                    if (filtered.count { it == '.' } <= 1) {
                        amountText = filtered
                    }
                },
                label = {
                    Text(
                        text = if (selectedType == TransactionType.LENT) "Amount Given" else "Amount"
                    )
                },
                leadingIcon = {
                    Text(
                        text = currencySymbol,
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 24.sp),
                        fontWeight = FontWeight.Bold,
                        color = activeHighlight
                    )
                },
                placeholder = {
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.30f)
                    )
                },
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = cardBg,
                    unfocusedContainerColor = cardBg,
                    focusedBorderColor = activeHighlight,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                    focusedLabelColor = activeHighlight,
                    unfocusedLabelColor = Color(0xFF94A3B8),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = activeHighlight
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Entry Date Selector (Opens Floating Calendar Window)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cardBg,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showDatePickerDialog = true }
                    .testTag("tx_date_picker_button")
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
                            contentDescription = "Transaction Date",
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

            // Person Name Field (when LENT is selected)
            if (selectedType == TransactionType.LENT) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Person's Name",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = personNameText,
                    onValueChange = { personNameText = it },
                    label = { Text("Who did you give money to?") },
                    placeholder = { Text("e.g. Ramesh, Priya, Amit") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = activeHighlight
                        )
                    },
                    colors = standardFieldColors,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("person_name_input"),
                    shape = RoundedCornerShape(14.dp),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Account Selection Pills
            Text(
                text = if (selectedType == TransactionType.LENT) "Paid From Account" else "Account",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFCBD5E1)
            )
            Spacer(modifier = Modifier.height(8.dp))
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
                            .testTag("chip_account_${acc.id}")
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

            // Categories (if not lent)
            if (selectedType != TransactionType.LENT) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFCBD5E1)
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat.name
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) cat.color.copy(alpha = 0.26f) else cardBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) cat.color else Color.White.copy(alpha = 0.10f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedCategory = cat.name }
                                .testTag("cat_chip_${cat.name.replace(" ", "_").lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(cat.color.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = cat.name,
                                        tint = cat.color,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else Color(0xFFE2E8F0),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Note TextField
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Note (Optional)") },
                placeholder = { Text(if (selectedType == TransactionType.LENT) "Reason or return deadline" else "e.g. Dinner, Grocery shopping, Fuel") },
                colors = standardFieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input"),
                shape = RoundedCornerShape(14.dp),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(22.dp))

            // Save Button
            val finalAmount = amountText.toDoubleOrNull() ?: 0.0
            val isValid = finalAmount > 0 && selectedAccountId != 0L &&
                    (selectedType != TransactionType.LENT || personNameText.isNotBlank())

            FrostedGlassButton(
                onClick = {
                    if (isValid) {
                        onSave(
                            editingTransaction?.id ?: 0L,
                            selectedAccountId,
                            null,
                            finalAmount,
                            selectedType,
                            if (selectedType == TransactionType.LENT) "Gave to Person"
                            else selectedCategory,
                            noteText.trim(),
                            timestamp,
                            if (selectedType == TransactionType.LENT) personNameText.trim() else null,
                            isSettledState
                        )
                    }
                },
                enabled = isValid,
                accentColor = activeAccent,
                contentColor = Color.White,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_transaction_button"),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    text = if (editingTransaction != null) "Update Entry" else "Save Entry",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

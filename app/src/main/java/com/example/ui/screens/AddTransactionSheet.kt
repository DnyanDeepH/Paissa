package com.example.ui.screens

import androidx.activity.OnBackPressedCallback
import androidx.activity.findViewTreeOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CategoryItem
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.ui.components.CategoryPickerSheet
import com.example.ui.components.FloatingCalendarDialog
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.LiquidGlassCircleIconButton
import com.example.ui.components.LiquidGlassSegmentItem
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.paisaLiquidGlassCardSurface
import com.example.util.MathExpressionEvaluator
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
    customExpenseCategoryNames: Set<String> = emptySet(),
    customIncomeCategoryNames: Set<String> = emptySet(),
    onAddCategory: (name: String, type: TransactionType, emoji: String, colorHex: Long) -> Boolean = { _, _, _, _ -> false },
    onDeleteCustomCategory: (name: String, type: TransactionType) -> Unit = { _, _ -> },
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
    val haptic = LocalHapticFeedback.current

    val isEditingLent = remember(editingTransaction) {
        editingTransaction != null && TransactionType.fromString(editingTransaction.type) == TransactionType.LENT
    }
    val selectableTypes = remember {
        listOf(TransactionType.EXPENSE, TransactionType.INCOME)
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

    var amountFieldValue by remember {
        val initialText = if (editingTransaction != null) {
            MathExpressionEvaluator.formatEditableNumber(editingTransaction.amount)
        } else ""
        mutableStateOf(TextFieldValue(text = initialText, selection = TextRange(initialText.length)))
    }
    val rawAmountText = amountFieldValue.text
    val hasMathExpression = remember(rawAmountText) {
        MathExpressionEvaluator.hasMathOperator(rawAmountText)
    }
    val evaluatedAmount = remember(rawAmountText) {
        MathExpressionEvaluator.evaluate(rawAmountText)
    }

    val availableCategories = remember(selectedType, expenseCategories, incomeCategories, editingTransaction) {
        val base = if (selectedType == TransactionType.INCOME) incomeCategories
        else expenseCategories
        val editCat = editingTransaction?.category?.trim()
        val editType = editingTransaction?.let { TransactionType.fromString(it.type) }
        if (!editCat.isNullOrBlank() &&
            editType == selectedType &&
            base.none { it.name.equals(editCat, ignoreCase = true) }
        ) {
            base + DefaultCategories.getCategory(editCat, selectedType)
        } else {
            base
        }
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
    var showCategoryPickerSheet by remember { mutableStateOf(false) }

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

    if (showCategoryPickerSheet && selectedType != TransactionType.LENT) {
        val activeCustomNames = if (selectedType == TransactionType.INCOME) {
            customIncomeCategoryNames
        } else {
            customExpenseCategoryNames
        }
        CategoryPickerSheet(
            categories = availableCategories,
            customCategoryNames = activeCustomNames,
            selectedCategory = selectedCategory,
            transactionType = selectedType,
            onSelectCategory = { selectedCategory = it },
            onAddCategory = onAddCategory,
            onDeleteCustomCategory = { name, type ->
                onDeleteCustomCategory(name, type)
                if (selectedCategory.equals(name, ignoreCase = true)) {
                    selectedCategory = availableCategories
                        .firstOrNull { !it.name.equals(name, ignoreCase = true) }
                        ?.name ?: "Other"
                }
            },
            onDismiss = { showCategoryPickerSheet = false }
        )
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        val focusManager = LocalFocusManager.current
        val keyboardController = LocalSoftwareKeyboardController.current
        val currentOnDismiss by rememberUpdatedState(onDismiss)
        val currentShowCategoryPicker by rememberUpdatedState(showCategoryPickerSheet)

        // Intercept Back inside the floating card's Dialog window:
        // Hide keyboard first if open; close Category Picker if open; else dismiss card.
        DisposableEffect(dialogView) {
            val backDispatcher = dialogView.findViewTreeOnBackPressedDispatcherOwner()?.onBackPressedDispatcher
            val callback = object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val rootInsets = ViewCompat.getRootWindowInsets(dialogView)
                    val isKeyboardOpen = rootInsets?.isVisible(WindowInsetsCompat.Type.ime()) == true ||
                        (rootInsets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0) > 0
                    if (isKeyboardOpen) {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    } else if (currentShowCategoryPicker) {
                        showCategoryPickerSheet = false
                    } else {
                        currentOnDismiss()
                    }
                }
            }
            backDispatcher?.addCallback(callback)
            onDispose {
                callback.remove()
            }
        }

        Box(
            modifier = Modifier
                .imePadding()
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 720.dp)
                .paisaLiquidGlassCardSurface(cornerRadius = 26)
                .testTag("add_transaction_bottom_sheet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (editingTransaction != null) "Edit Entry" else "New Entry",
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when (selectedType) {
                                TransactionType.EXPENSE -> "Record a spending transaction"
                                TransactionType.INCOME -> "Record incoming money"
                                TransactionType.LENT -> "Record money given to a person"
                                else -> "Record transaction"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF94A3B8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    LiquidGlassCircleIconButton(
                        onClick = onDismiss,
                        contentDescription = "Close"
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {

            if (!isEditingLent) {
                // Sliding Apple-style Liquid Glass 2-Tab Switcher (Expense / Income)
                val modeSegments = remember {
                    listOf(
                        LiquidGlassSegmentItem(
                            label = "Expense",
                            tintColor = Color(0xFFFF3D57),
                            icon = Icons.Default.Check,
                            testTag = "type_seg_expense"
                        ),
                        LiquidGlassSegmentItem(
                            label = "Income",
                            tintColor = Color(0xFF00C853),
                            icon = Icons.Default.Check,
                            testTag = "type_seg_income"
                        )
                    )
                }
                val selectedTypeIdx = selectableTypes.indexOf(selectedType).coerceAtLeast(0)
                LiquidGlassSegmentedControl(
                    items = modeSegments,
                    selectedIndex = selectedTypeIdx,
                    onSelect = { idx ->
                        val type = selectableTypes[idx]
                        selectedType = type
                        val cats = if (type == TransactionType.INCOME) incomeCategories
                        else expenseCategories
                        selectedCategory = cats.firstOrNull()?.name ?: "Other"
                    },
                    height = 46.dp,
                    cornerRadius = 16.dp
                )

                Spacer(modifier = Modifier.height(16.dp))
            }

            // Directly Typeable Amount Window with Inline Quick Calculator support
            OutlinedTextField(
                value = amountFieldValue,
                onValueChange = { incoming ->
                    val sanitized = MathExpressionEvaluator.sanitizeInput(incoming.text)
                    val safeSelection = if (sanitized == incoming.text) {
                        incoming.selection
                    } else {
                        TextRange(
                            start = incoming.selection.start.coerceIn(0, sanitized.length),
                            end = incoming.selection.end.coerceIn(0, sanitized.length)
                        )
                    }
                    amountFieldValue = incoming.copy(
                        text = sanitized,
                        selection = safeSelection
                    )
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
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (hasMathExpression && evaluatedAmount != null && evaluatedAmount > 0.0) {
                            val resolved = MathExpressionEvaluator.formatEditableNumber(evaluatedAmount)
                            amountFieldValue = TextFieldValue(
                                text = resolved,
                                selection = TextRange(resolved.length)
                            )
                        }
                        keyboardController?.hide()
                        focusManager.clearFocus()
                    }
                ),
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

            Spacer(modifier = Modifier.height(8.dp))

            // Compact Quick Math Operator Strip (+ − × ÷) + Live "= ₹570" Preview Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_quick_math_row"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val canInsertOp = rawAmountText.isNotEmpty()
                    listOf(
                        '+' to "+",
                        '-' to "−",
                        '×' to "×",
                        '÷' to "÷"
                    ).forEach { (opChar, label) ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (canInsertOp) cardBg else cardBg.copy(alpha = 0.55f),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (canInsertOp) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.07f)
                            ),
                            modifier = Modifier
                                .width(42.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(enabled = canInsertOp) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    val updated = MathExpressionEvaluator.appendOperator(rawAmountText, opChar)
                                    amountFieldValue = TextFieldValue(
                                        text = updated,
                                        selection = TextRange(updated.length)
                                    )
                                }
                                .testTag("math_op_${opChar}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                    fontWeight = FontWeight.Bold,
                                    color = if (canInsertOp) Color.White else Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                AnimatedContent(
                    targetState = hasMathExpression to evaluatedAmount,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "math_preview_state"
                ) { (isExpr, result) ->
                    when {
                        isExpr && result != null -> {
                            val isPositive = result > 0.0
                            val previewText = "= ${MathExpressionEvaluator.formatPreview(result, currencySymbol)}"
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isPositive) activeAccent.copy(alpha = 0.22f) else Color(0xFFFF3D57).copy(alpha = 0.16f),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isPositive) activeHighlight.copy(alpha = 0.65f) else Color(0xFFFF8A80).copy(alpha = 0.50f)
                                ),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = isPositive) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        val resolved = MathExpressionEvaluator.formatEditableNumber(result)
                                        amountFieldValue = TextFieldValue(
                                            text = resolved,
                                            selection = TextRange(resolved.length)
                                        )
                                    }
                                    .testTag("tx_math_preview_pill")
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 11.dp)
                                ) {
                                    Text(
                                        text = previewText,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPositive) Color.White else Color(0xFFFF8A80),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        isExpr -> {
                            Text(
                                text = "= ...",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B),
                                maxLines = 1
                            )
                        }
                        else -> Unit
                    }
                }
            }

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
                    placeholder = { Text("e.g. Deep") },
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

            // Category Selector Card (fixed height so Expense & Income tabs match size)
            if (selectedType != TransactionType.LENT) {
                val activeCatItem = remember(selectedCategory, selectedType, availableCategories) {
                    availableCategories.firstOrNull { it.name.equals(selectedCategory, ignoreCase = true) }
                        ?: DefaultCategories.getCategory(selectedCategory, selectedType)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, subtleBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showCategoryPickerSheet = true
                        }
                        .testTag("tx_category_picker_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(activeCatItem.color.copy(alpha = 0.22f))
                            ) {
                                if (!activeCatItem.emoji.isNullOrBlank()) {
                                    Text(
                                        text = activeCatItem.emoji,
                                        fontSize = 18.sp
                                    )
                                } else {
                                    Icon(
                                        imageVector = activeCatItem.icon,
                                        contentDescription = activeCatItem.name,
                                        tint = activeCatItem.color,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Category",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF94A3B8),
                                    maxLines = 1
                                )
                                Text(
                                    text = activeCatItem.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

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
                                contentDescription = "Choose Category",
                                tint = activeHighlight,
                                modifier = Modifier.size(18.dp)
                            )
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

            } // End scrollable body

            Spacer(modifier = Modifier.height(18.dp))

            // Pinned Save Button
            val finalAmount = evaluatedAmount ?: 0.0
            val isValid = finalAmount > 0 && selectedAccountId != 0L &&
                    (selectedType != TransactionType.LENT || personNameText.isNotBlank())

            FrostedGlassButton(
                onClick = {
                    if (isValid) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSave(
                            editingTransaction?.id ?: 0L,
                            selectedAccountId,
                            null,
                            finalAmount,
                            selectedType,
                            if (selectedType == TransactionType.LENT) {
                                editingTransaction?.category?.takeIf {
                                    it.equals("Got from Person", ignoreCase = true) ||
                                        it.equals("Gave to Person", ignoreCase = true)
                                } ?: "Gave to Person"
                            } else selectedCategory,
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
        }
    }
    }
}

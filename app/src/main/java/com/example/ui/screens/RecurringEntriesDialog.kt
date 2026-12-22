package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.model.CategoryItem
import com.example.data.model.TransactionType
import com.example.ui.components.FrostedGlassButton
import com.example.ui.components.IosSpringSwitch
import com.example.ui.components.LiquidGlassSegmentItem
import com.example.ui.components.LiquidGlassSegmentedControl
import com.example.ui.components.paisaLiquidGlassCardSurface
import com.example.util.FormatCache

@Composable
fun RecurringEntriesDialog(
    entries: List<RecurringEntryEntity>,
    accounts: List<AccountEntity>,
    defaultAccountId: Long?,
    currencySymbol: String,
    expenseCategories: List<CategoryItem>,
    incomeCategories: List<CategoryItem>,
    onAddRecurring: (
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        accountId: Long,
        dayOfMonth: Int,
        note: String
    ) -> Unit,
    onToggleActive: (RecurringEntryEntity) -> Unit,
    onLogNow: (RecurringEntryEntity) -> Unit,
    onDelete: (RecurringEntryEntity) -> Unit,
    onDismiss: () -> Unit
) {
    var showAddForm by remember { mutableStateOf(entries.isEmpty()) }
    var titleText by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(TransactionType.EXPENSE) }
    val activeCats = remember(selectedType, expenseCategories, incomeCategories) {
        if (selectedType == TransactionType.INCOME) incomeCategories else expenseCategories
    }
    var selectedCategory by remember(selectedType, activeCats) {
        mutableStateOf(activeCats.firstOrNull()?.name ?: "Bills & Utilities")
    }
    var selectedAccountId by remember(accounts, defaultAccountId) {
        mutableLongStateOf(
            defaultAccountId?.takeIf { id -> accounts.any { it.id == id } }
                ?: accounts.firstOrNull()?.id
                ?: 0L
        )
    }
    var dayOfMonth by remember { mutableIntStateOf(1) }
    var noteText by remember { mutableStateOf("") }

    val innerBg = Color(0xFF1B2432)
    val subtleBorder = Color.White.copy(alpha = 0.12f)
    val mutedText = Color(0xFF94A3B8)
    val skyAccent = Color(0xFF38BDF8)
    val actionBlue = Color(0xFF0284C7)
    val expenseRed = Color(0xFFFF3D57)
    val incomeGreen = Color(0xFF00C853)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            decorFitsSystemWindows = false
        )
    ) {
        DialogKeyboardFirstBackHandler(
            onBack = {
                if (showAddForm && entries.isNotEmpty()) {
                    showAddForm = false
                } else {
                    onDismiss()
                }
            }
        )

        Box(
            modifier = Modifier
                .imePadding()
                .padding(vertical = 16.dp)
                .fillMaxWidth(0.92f)
                .heightIn(max = 720.dp)
                .paisaLiquidGlassCardSurface(cornerRadius = 26)
                .testTag("recurring_entries_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                SettingsDialogHeader(
                    title = "Recurring Entries",
                    subtitle = "Auto-log rent, salary & subscriptions monthly",
                    onDismiss = onDismiss
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = showAddForm,
                    transitionSpec = {
                        if (targetState) {
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { (it * 0.10f).toInt() }) togetherWith
                                (fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { -(it * 0.06f).toInt() })
                        } else {
                            (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                                slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) { -(it * 0.06f).toInt() }) togetherWith
                                (fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                                    slideOutHorizontally(tween(170, easing = FastOutSlowInEasing)) { (it * 0.10f).toInt() })
                        }
                    },
                    label = "recurring_form_list_transition",
                    modifier = Modifier.weight(1f, fill = false)
                ) { isAddMode ->
                Column(modifier = Modifier.fillMaxWidth()) {
                if (isAddMode) {
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Sliding Apple-style Liquid Glass 2-Tab Switcher (Monthly Expense / Monthly Income)
                        val modeSegments = remember {
                            listOf(
                                LiquidGlassSegmentItem(
                                    label = "Monthly Expense",
                                    tintColor = expenseRed,
                                    icon = Icons.Default.Check,
                                    testTag = "recurring_type_expense"
                                ),
                                LiquidGlassSegmentItem(
                                    label = "Monthly Income",
                                    tintColor = incomeGreen,
                                    icon = Icons.Default.Check,
                                    testTag = "recurring_type_income"
                                )
                            )
                        }
                        LiquidGlassSegmentedControl(
                            items = modeSegments,
                            selectedIndex = if (selectedType == TransactionType.INCOME) 1 else 0,
                            onSelect = { idx ->
                                selectedType = if (idx == 1) TransactionType.INCOME else TransactionType.EXPENSE
                            },
                            height = 46.dp,
                            cornerRadius = 16.dp
                        )

                        OutlinedTextField(
                            value = titleText,
                            onValueChange = { if (it.length <= 40) titleText = it },
                            label = { Text("Title", color = mutedText) },
                            placeholder = { Text("e.g. House Rent, Salary, Netflix", color = Color(0xFF64748B)) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = skyAccent,
                                unfocusedBorderColor = subtleBorder,
                                focusedContainerColor = innerBg,
                                unfocusedContainerColor = innerBg
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("recurring_title_input")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { raw ->
                                    val cleaned = raw.filter { it.isDigit() || it == '.' }
                                    if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 10) {
                                        amountText = cleaned
                                    }
                                },
                                label = { Text("Amount ($currencySymbol)", color = mutedText) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = skyAccent,
                                    unfocusedBorderColor = subtleBorder,
                                    focusedContainerColor = innerBg,
                                    unfocusedContainerColor = innerBg
                                ),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .testTag("recurring_amount_input")
                            )

                            // Day of Month Stepper (1..28)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = innerBg,
                                border = BorderStroke(1.dp, subtleBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = { dayOfMonth = if (dayOfMonth <= 1) 28 else dayOfMonth - 1 },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "Previous day", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Day", style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = mutedText)
                                        Text("$dayOfMonth", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = skyAccent)
                                    }
                                    IconButton(
                                        onClick = { dayOfMonth = if (dayOfMonth >= 28) 1 else dayOfMonth + 1 },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "Next day", tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }

                        // Category Chips
                        Text("Category", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = mutedText)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeCats.forEach { cat ->
                                val active = selectedCategory == cat.name
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) cat.color.copy(alpha = 0.25f) else innerBg,
                                    border = BorderStroke(1.dp, if (active) cat.color else subtleBorder),
                                    modifier = Modifier
                                        .height(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { selectedCategory = cat.name }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                                        Text(
                                            text = cat.name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                            color = if (active) Color.White else mutedText
                                        )
                                    }
                                }
                            }
                        }

                        // Account Chips
                        if (accounts.isNotEmpty()) {
                            Text("Account", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = mutedText)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                accounts.forEach { acc ->
                                    val active = selectedAccountId == acc.id
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (active) actionBlue.copy(alpha = 0.24f) else innerBg,
                                        border = BorderStroke(1.dp, if (active) skyAccent else subtleBorder),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedAccountId = acc.id }
                                    ) {
                                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 11.dp)) {
                                            Text(
                                                text = acc.name,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                color = if (active) Color.White else mutedText
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = noteText,
                            onValueChange = { if (it.length <= 60) noteText = it },
                            placeholder = { Text("Optional note", color = Color(0xFF64748B)) },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = skyAccent,
                                unfocusedBorderColor = subtleBorder,
                                focusedContainerColor = innerBg,
                                unfocusedContainerColor = innerBg
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
                    val canSave = titleText.isNotBlank() && parsedAmount > 0.0 && selectedAccountId > 0L

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (entries.isNotEmpty()) {
                            FrostedGlassButton(
                                onClick = { showAddForm = false },
                                accentColor = Color(0xFF475569),
                                contentColor = Color.White,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(46.dp)
                            ) {
                                Text("Back", fontWeight = FontWeight.SemiBold)
                            }
                        }
                        FrostedGlassButton(
                            onClick = {
                                if (canSave) {
                                    onAddRecurring(
                                        titleText.trim(),
                                        parsedAmount,
                                        selectedType,
                                        selectedCategory,
                                        selectedAccountId,
                                        dayOfMonth,
                                        noteText.trim()
                                    )
                                    titleText = ""
                                    amountText = ""
                                    noteText = ""
                                    showAddForm = false
                                }
                            },
                            enabled = canSave,
                            accentColor = actionBlue,
                            contentColor = Color.White,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.2f)
                                .height(46.dp)
                                .testTag("save_recurring_btn")
                        ) {
                            Text("Save Recurring", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    // Recurring Entries List
                    val accountNameById = remember(accounts) { accounts.associate { it.id to it.name } }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(
                            items = entries,
                            key = { it.id },
                            contentType = { "recurring_entry_card" }
                        ) { item ->
                            val isIncome = item.type == TransactionType.INCOME.name
                            val accName = accountNameById[item.accountId] ?: "Account"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = innerBg,
                                border = BorderStroke(1.dp, subtleBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(9.dp),
                                            color = (if (isIncome) incomeGreen else expenseRed).copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "Day ${item.dayOfMonth}",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isIncome) Color(0xFF69F0AE) else Color(0xFFFF8A80),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.category} • $accName",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = mutedText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${if (isIncome) "+" else "-"}$currencySymbol${FormatCache.formatCurrency(item.amount)}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isIncome) Color(0xFF69F0AE) else Color(0xFFFF8A80)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    HorizontalDivider(color = Color.White.copy(alpha = 0.06f))
                                    Spacer(modifier = Modifier.height(6.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IosSpringSwitch(
                                                checked = item.isActive,
                                                onCheckedChange = { onToggleActive(item) },
                                                activeColor = actionBlue
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = if (item.isActive) "Auto monthly" else "Paused",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (item.isActive) skyAccent else mutedText
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = actionBlue.copy(alpha = 0.20f),
                                                border = BorderStroke(1.dp, skyAccent.copy(alpha = 0.45f)),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable { onLogNow(item) }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(3.dp))
                                                    Text(
                                                        text = "Log Now",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }

                                            IconButton(
                                                onClick = { onDelete(item) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.DeleteOutline,
                                                    contentDescription = "Delete recurring entry",
                                                    tint = Color(0xFFFF8A80),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    FrostedGlassButton(
                        onClick = { showAddForm = true },
                        accentColor = actionBlue,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("add_recurring_entry_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add Recurring Entry", fontWeight = FontWeight.Bold)
                    }
                }
                }
                }
            }
        }
    }
}

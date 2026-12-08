package com.example.widget

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.example.data.local.AppDatabase
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.data.repository.PaisaRepository
import com.example.ui.components.FrostedGlassButton
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.NumberFormat
import java.util.Locale

class QuickExpenseActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        val initialType = when (intent?.getStringExtra(EXTRA_TX_TYPE)) {
            TransactionType.INCOME.name -> TransactionType.INCOME
            TransactionType.LENT.name -> TransactionType.LENT
            else -> TransactionType.EXPENSE
        }

        val db = AppDatabase.getDatabase(this)
        val repository = PaisaRepository(
            accountDao = db.accountDao(),
            transactionDao = db.transactionDao(),
            budgetDao = db.budgetDao()
        )

        val prefsManager = com.example.settings.PaisaPreferencesManager.getInstance(this)
        val currentSettings = prefsManager.settings.value
        val currencySymbol = currentSettings.currencySymbol
        val expenseCats = currentSettings.getActiveCategories(TransactionType.EXPENSE)
        val incomeCats = currentSettings.getActiveCategories(TransactionType.INCOME)
        val preferredDefaultAccountId = currentSettings.defaultAccountId

        setContent {
            MyApplicationTheme {
                QuickLogOverlayContent(
                    initialType = initialType,
                    currencySymbol = currencySymbol,
                    expenseCategories = expenseCats,
                    incomeCategories = incomeCats,
                    preferredDefaultAccountId = preferredDefaultAccountId,
                    loadInitialData = {
                        withContext(Dispatchers.IO) {
                            repository.ensureDefaultAccountsExist()
                            val accounts = db.accountDao().getAllAccountsSnapshot()
                            val recentPeople = db.transactionDao()
                                .getAllTransactionsSnapshot()
                                .filter { it.type == TransactionType.LENT.name && !it.personName.isNullOrBlank() }
                                .map { it.personName!!.trim() }
                                .distinctBy { it.lowercase(Locale.getDefault()) }
                            Pair(accounts, recentPeople)
                        }
                    },
                    onDismiss = { finish() },
                    onSave = { amount, type, category, accountId, note, personName ->
                        lifecycleScope.launch {
                            val cleanPerson = personName?.trim()?.ifBlank { null }
                            val finalCategory = if (type == TransactionType.LENT) "Gave to Person" else category
                            repository.insertTransaction(
                                TransactionEntity(
                                    accountId = accountId,
                                    amount = amount,
                                    type = type.name,
                                    category = finalCategory,
                                    note = note.trim(),
                                    timestamp = System.currentTimeMillis(),
                                    personName = if (type == TransactionType.LENT) cleanPerson else null,
                                    isSettled = false
                                )
                            )
                            PaisaWidgetProvider.updateAllWidgets(applicationContext)
                            val fmt = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                                maximumFractionDigits = 2
                                minimumFractionDigits = 0
                            }
                            val toastText = when (type) {
                                TransactionType.INCOME -> "Logged +$currencySymbol${fmt.format(amount)} • $finalCategory"
                                TransactionType.LENT -> "Logged $currencySymbol${fmt.format(amount)} • ${cleanPerson ?: "Person"}"
                                else -> "Logged -$currencySymbol${fmt.format(amount)} • $finalCategory"
                            }
                            Toast.makeText(applicationContext, toastText, Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_TX_TYPE = "extra_tx_type"
    }
}

@Composable
private fun QuickLogOverlayContent(
    initialType: TransactionType,
    currencySymbol: String,
    expenseCategories: List<com.example.data.model.CategoryItem>,
    incomeCategories: List<com.example.data.model.CategoryItem>,
    preferredDefaultAccountId: Long?,
    loadInitialData: suspend () -> Pair<List<AccountEntity>, List<String>>,
    onDismiss: () -> Unit,
    onSave: (amount: Double, type: TransactionType, category: String, accountId: Long, note: String, personName: String?) -> Unit
) {
    var selectedType by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var personNameText by remember { mutableStateOf("") }
    var accounts by remember { mutableStateOf<List<AccountEntity>>(emptyList()) }
    var existingPeople by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedAccountId by remember { mutableStateOf<Long?>(null) }

    val categories = remember(selectedType, expenseCategories, incomeCategories) {
        if (selectedType == TransactionType.INCOME) incomeCategories else expenseCategories
    }
    var selectedCategory by remember(selectedType, categories) {
        mutableStateOf(categories.firstOrNull()?.name ?: "Other")
    }
    var isSaving by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val (loadedAccounts, loadedPeople) = loadInitialData()
        accounts = loadedAccounts
        existingPeople = loadedPeople
        selectedAccountId = preferredDefaultAccountId
            ?.takeIf { id -> loadedAccounts.any { it.id == id } }
            ?: loadedAccounts.firstOrNull()?.id
    }

    val parsedAmount = amountText.toDoubleOrNull() ?: 0.0
    val isPersonValid = selectedType != TransactionType.LENT || personNameText.trim().isNotEmpty()
    val canSave = parsedAmount > 0.0 && selectedAccountId != null && isPersonValid && !isSaving

    val cardBg = Color(0xFF131923)
    val recessedBg = Color(0xFF0E141F)
    val pillIdleBg = Color(0xFF1B2432)
    val expenseAccent = Color(0xFFFF3D57)
    val expenseHighlight = Color(0xFFFF8A80)
    val incomeAccent = Color(0xFF00C853)
    val incomeHighlight = Color(0xFF69F0AE)
    val gaveAccent = Color(0xFFF97316)
    val gaveHighlight = Color(0xFFFDBA74)
    val skyAccent = Color(0xFF38BDF8)
    val mutedText = Color(0xFF94A3B8)

    val activeAccent = when (selectedType) {
        TransactionType.INCOME -> incomeAccent
        TransactionType.LENT -> gaveAccent
        else -> expenseAccent
    }
    val activeHighlight = when (selectedType) {
        TransactionType.INCOME -> incomeHighlight
        TransactionType.LENT -> gaveHighlight
        else -> expenseHighlight
    }

    val quickAmounts = remember { listOf(50, 100, 500, 1000) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = cardBg,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .testTag("quick_expense_overlay")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(activeAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (selectedType == TransactionType.LENT) Icons.Default.Person else Icons.Default.Bolt,
                            contentDescription = null,
                            tint = activeHighlight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Paisa Quick Log",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Text(
                            text = if (selectedType == TransactionType.LENT) {
                                "Record money given to a person"
                            } else {
                                "Log straight from Home Screen"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedText
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = pillIdleBg,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        modifier = Modifier.size(34.dp)
                    ) {
                        IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = mutedText,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Expense / Income / Gave Segmented Toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = recessedBg,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf(
                            TransactionType.EXPENSE to "Expense",
                            TransactionType.INCOME to "Income",
                            TransactionType.LENT to "Gave"
                        ).forEach { (type, label) ->
                            val isSelected = selectedType == type
                            val pillColor = when (type) {
                                TransactionType.INCOME -> incomeAccent
                                TransactionType.LENT -> gaveAccent
                                else -> expenseAccent
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) pillColor.copy(alpha = 0.24f) else Color.Transparent,
                                border = if (isSelected) BorderStroke(1.dp, pillColor.copy(alpha = 0.7f)) else null,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedType = type }
                                    .testTag("quick_type_${type.name.lowercase()}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else mutedText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Amount Input
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1 && cleaned.length <= 10) {
                            amountText = cleaned
                        }
                    },
                    label = { Text("Amount", color = mutedText) },
                    prefix = {
                        Text(
                            text = "$currencySymbol ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = activeHighlight
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = activeAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.14f),
                        focusedContainerColor = recessedBg,
                        unfocusedContainerColor = recessedBg,
                        cursorColor = skyAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_amount_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Quick Amount Chips (+₹50, +₹100, +₹500, +₹1K)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickAmounts.forEach { addVal ->
                        val label = if (addVal >= 1000) "+$currencySymbol${addVal / 1000}K" else "+$currencySymbol$addVal"
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = pillIdleBg,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f)),
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val updated = (amountText.toDoubleOrNull() ?: 0.0) + addVal
                                    amountText = if (updated % 1.0 == 0.0) {
                                        updated.toLong().toString()
                                    } else {
                                        updated.toString()
                                    }
                                }
                                .testTag("quick_add_$addVal")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Person Name Selector (Gave Mode) OR Category Chips (Expense/Income Mode)
                if (selectedType == TransactionType.LENT) {
                    Text(
                        text = "Person Name",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = mutedText
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    OutlinedTextField(
                        value = personNameText,
                        onValueChange = { if (it.length <= 50) personNameText = it },
                        placeholder = { Text("Enter name (e.g., Rahul)", color = Color(0xFF64748B), fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = gaveHighlight,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        ),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = gaveAccent,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.12f),
                            focusedContainerColor = recessedBg,
                            unfocusedContainerColor = recessedBg,
                            cursorColor = gaveHighlight
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_person_name_input")
                    )

                    // Quick-pick existing people (names only — balances remain private)
                    if (existingPeople.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            existingPeople.forEach { name ->
                                val isSelected = personNameText.trim().equals(name, ignoreCase = true)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) gaveAccent.copy(alpha = 0.24f) else pillIdleBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) gaveAccent else Color.White.copy(alpha = 0.08f)
                                    ),
                                    modifier = Modifier
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { personNameText = name }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 11.dp)
                                    ) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = "Category",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = mutedText
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        categories.forEach { cat ->
                            val isSelected = selectedCategory == cat.name
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) cat.color.copy(alpha = 0.25f) else pillIdleBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) cat.color else Color.White.copy(alpha = 0.08f)
                                ),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedCategory = cat.name }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp)
                                ) {
                                    Icon(
                                        imageVector = cat.icon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else cat.color,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFFCBD5E1),
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Account Selector (names only — balances stay private)
                if (accounts.isNotEmpty()) {
                    Text(
                        text = "Account",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = mutedText
                    )
                    Spacer(modifier = Modifier.height(7.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        accounts.forEach { acc ->
                            val isSelected = selectedAccountId == acc.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) Color(0xFF0284C7).copy(alpha = 0.24f) else pillIdleBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isSelected) skyAccent else Color.White.copy(alpha = 0.08f)
                                ),
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedAccountId = acc.id }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = acc.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else mutedText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Compact Optional Note
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { if (it.length <= 80) noteText = it },
                    placeholder = {
                        Text(
                            text = if (selectedType == TransactionType.LENT) {
                                "Optional note (e.g., Lunch split, Tickets)"
                            } else {
                                "Optional note (e.g., Coffee, Uber)"
                            },
                            color = Color(0xFF64748B),
                            fontSize = 13.sp
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = skyAccent,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.10f),
                        focusedContainerColor = recessedBg,
                        unfocusedContainerColor = recessedBg,
                        cursorColor = skyAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_note_input")
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f))
                Spacer(modifier = Modifier.height(14.dp))

                // Save CTA
                FrostedGlassButton(
                    onClick = {
                        val accId = selectedAccountId
                        if (canSave && accId != null) {
                            isSaving = true
                            scope.launch {
                                onSave(
                                    parsedAmount,
                                    selectedType,
                                    selectedCategory,
                                    accId,
                                    noteText,
                                    if (selectedType == TransactionType.LENT) personNameText else null
                                )
                            }
                        }
                    },
                    enabled = canSave,
                    accentColor = activeAccent,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("quick_save_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (selectedType) {
                            TransactionType.INCOME -> "Save Income"
                            TransactionType.LENT -> "Save Record"
                            else -> "Save Expense"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

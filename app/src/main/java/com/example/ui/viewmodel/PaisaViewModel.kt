package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.DeletedTransactionEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import com.example.data.repository.PaisaRepository
import com.example.reminder.DailyReminderScheduler
import com.example.settings.PaisaPreferencesManager
import com.example.settings.PaisaSettings
import com.example.util.BackupRestoreSummary
import com.example.util.DataPortabilityManager
import com.example.widget.PaisaWidgetProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PaisaViewModel(
    private val repository: PaisaRepository,
    private val context: Context? = null
) : ViewModel() {

    private val preferencesManager: PaisaPreferencesManager? = context?.let {
        PaisaPreferencesManager.getInstance(it)
    }
    private val fallbackSettingsFlow = MutableStateFlow(PaisaSettings())
    private val settingsFlow: StateFlow<PaisaSettings> =
        preferencesManager?.settings ?: fallbackSettingsFlow

    private val currentCalendar = Calendar.getInstance()
    private val selectedCalendar = MutableStateFlow(
        Calendar.getInstance().apply { set(Calendar.MILLISECOND, 0) }
    )

    private val _selectedTab = MutableStateFlow(PaisaTab.OVERVIEW)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedTypeFilter = MutableStateFlow(OverviewTypeFilter.ALL)
    private val _selectedAccountFilterId = MutableStateFlow<Long?>(null)
    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)

    private val _showAddTransactionSheet = MutableStateFlow(false)
    private val _editingTransaction = MutableStateFlow<TransactionEntity?>(null)
    private val _showAddAccountDialog = MutableStateFlow(false)
    private val _editingAccount = MutableStateFlow<AccountEntity?>(null)
    private val _transactionPendingDelete = MutableStateFlow<TransactionEntity?>(null)

    private val _selectedPersonForRecord = MutableStateFlow<String?>(null)
    private val _personForAddingMoney = MutableStateFlow<String?>(null)
    private val _isPersonMoneyGotMode = MutableStateFlow(false)
    private val _editingPersonTransaction = MutableStateFlow<TransactionEntity?>(null)
    private val _showAddNewPersonDialog = MutableStateFlow(false)
    private val _showExportPdfDialog = MutableStateFlow(false)
    private val _personForExportPdf = MutableStateFlow<String?>(null)
    private val _showSettingsScreen = MutableStateFlow(false)
    private val _undoBanner = MutableStateFlow<UndoBannerState?>(null)
    private var undoDismissJob: Job? = null

    init {
        viewModelScope.launch(Dispatchers.IO) {
            repository.ensureDefaultAccountsExist()
            delay(350L)
            processDueRecurringEntries()
            pruneExpiredDeletedHistory()
        }
    }

    private val coreDataFlow = combine(
        repository.allAccounts,
        repository.allTransactions,
        repository.allRecurringEntries,
        repository.allDeletedTransactions,
        settingsFlow
    ) { accounts, tx, recurring, deletedTx, settings ->
        CoreLedgerBundle(accounts, tx, recurring, deletedTx, settings)
    }

    val uiState: StateFlow<PaisaUiState> = combine(
        coreDataFlow,
        selectedCalendar,
        _selectedTab,
        _searchQuery,
        _selectedAccountFilterId,
        _selectedCategoryFilter,
        _showAddTransactionSheet,
        _editingTransaction,
        _showAddAccountDialog,
        _editingAccount,
        _transactionPendingDelete,
        _selectedPersonForRecord,
        _personForAddingMoney,
        _isPersonMoneyGotMode,
        _showAddNewPersonDialog,
        _showExportPdfDialog,
        _personForExportPdf,
        _showSettingsScreen,
        _selectedTypeFilter,
        _undoBanner,
        _editingPersonTransaction
    ) { params ->
        val bundle = params[0] as CoreLedgerBundle
        val accounts = bundle.accounts
        val allTx = bundle.transactions
        val recurringEntries = bundle.recurringEntries
        val deletedTransactions = bundle.deletedTransactions
        val settings = bundle.settings
        val cal = params[1] as Calendar
        val tab = params[2] as PaisaTab
        val search = params[3] as String
        val accountFilter = params[4] as Long?
        val categoryFilter = params[5] as String?
        val showAdd = params[6] as Boolean
        val editingTx = params[7] as TransactionEntity?
        val showAccount = params[8] as Boolean
        val editingAcc = params[9] as AccountEntity?
        val pendingDelete = params[10] as TransactionEntity?
        val selectedPersonRecord = params[11] as String?
        val personAddingMoney = params[12] as String?
        val isGotMode = params[13] as Boolean
        val showNewPerson = params[14] as Boolean
        val showExportDialog = params[15] as Boolean
        val exportPerson = params[16] as String?
        val showSettings = params[17] as Boolean
        val typeFilter = params[18] as OverviewTypeFilter
        val undoBanner = params[19] as UndoBannerState?
        val editingPersonTx = params[20] as TransactionEntity?

        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val isDayFiltered = cal.get(Calendar.MILLISECOND) == 1
        val monthYearKey = String.format(Locale.US, "%04d-%02d", year, month)
        val displayFormat = if (isDayFiltered) {
            SimpleDateFormat("d MMM yyyy", Locale.getDefault())
        } else {
            SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        }
        val monthDisplayName = displayFormat.format(cal.time)

        // Period boundary millis (Specific Day if filtered by day, otherwise Entire Month)
        val startCal = Calendar.getInstance().apply {
            time = cal.time
            if (!isDayFiltered) {
                set(Calendar.DAY_OF_MONTH, 1)
            }
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val endCal = Calendar.getInstance().apply {
            time = cal.time
            if (!isDayFiltered) {
                set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
            }
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }
        val startMonthMillis = startCal.timeInMillis
        val endMonthMillis = endCal.timeInMillis

        // Compute balances for each account
        val accountsWithBalance = accounts.map { account ->
            val accountId = account.id
            var balance = account.initialBalance
            for (tx in allTx) {
                if (tx.accountId == accountId) {
                    when (tx.type) {
                        TransactionType.INCOME.name -> balance += tx.amount
                        TransactionType.EXPENSE.name -> balance -= tx.amount
                        TransactionType.TRANSFER.name -> balance -= tx.amount
                        TransactionType.LENT.name -> {
                            if (tx.category.equals("Got from Person", ignoreCase = true)) {
                                balance += tx.amount
                            } else {
                                balance -= tx.amount
                            }
                        }
                    }
                }
                if (tx.toAccountId == accountId && tx.type == TransactionType.TRANSFER.name) {
                    balance += tx.amount
                }
            }
            AccountWithBalance(account, balance)
        }

        val totalNetWorth = accountsWithBalance.sumOf { it.calculatedBalance }

        // Filter transactions for the selected month
        val currentMonthTx = allTx.filter { it.timestamp in startMonthMillis..endMonthMillis }

        var monthlyIncome = 0.0
        var monthlyExpense = 0.0
        for (tx in currentMonthTx) {
            when (tx.type) {
                TransactionType.INCOME.name -> monthlyIncome += tx.amount
                TransactionType.EXPENSE.name -> monthlyExpense += tx.amount
            }
        }
        val monthlyNetSavings = monthlyIncome - monthlyExpense

        // Category breakdown for monthly expenses
        val expenseTx = currentMonthTx.filter { it.type == TransactionType.EXPENSE.name }
        val categoryGrouped = expenseTx.groupBy { it.category }
        val categorySpendings = categoryGrouped.map { (catName, txList) ->
            val totalCatSpend = txList.sumOf { it.amount }
            val pct = if (monthlyExpense > 0) (totalCatSpend / monthlyExpense).toFloat() else 0f
            val catItem = DefaultCategories.getCategory(catName, TransactionType.EXPENSE)
            CategorySpending(
                categoryName = catName,
                totalAmount = totalCatSpend,
                percentage = pct,
                color = catItem.color,
                icon = catItem.icon,
                transactionCount = txList.size,
                emoji = catItem.emoji
            )
        }.sortedByDescending { it.totalAmount }

        // Last 7 days spending trends for weekly bar chart + exact Today's Spend
        val weeklyTrends = mutableListOf<DailySpending>()
        val dayFormat = SimpleDateFormat("EEE", Locale.getDefault())
        val todayCal = Calendar.getInstance()
        val todayStartMillis = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val todayEndMillis = todayStartMillis + 86400000L - 1L
        val todaySpend = allTx.filter {
            it.type == TransactionType.EXPENSE.name && it.timestamp in todayStartMillis..todayEndMillis
        }.sumOf { it.amount }

        for (i in 6 downTo 0) {
            val dCal = Calendar.getInstance().apply {
                time = cal.time
                add(Calendar.DAY_OF_YEAR, -i)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val dStart = dCal.timeInMillis
            val dEnd = dStart + 86400000L - 1L
            val dayLabel = dayFormat.format(dCal.time)
            val isToday = dCal.get(Calendar.DAY_OF_YEAR) == todayCal.get(Calendar.DAY_OF_YEAR) &&
                    dCal.get(Calendar.YEAR) == todayCal.get(Calendar.YEAR)

            val dayTotal = allTx.filter {
                it.type == TransactionType.EXPENSE.name && it.timestamp in dStart..dEnd
            }.sumOf { it.amount }

            weeklyTrends.add(
                DailySpending(
                    dayLabel = dayLabel,
                    dateEpoch = dStart,
                    amount = dayTotal,
                    isToday = isToday
                )
            )
        }

        // Lent Money calculations & People Section grouping
        val lentTransactions = allTx.filter { it.type == TransactionType.LENT.name }
        val unsettledLentTx = lentTransactions.filter { !it.isSettled }

        // Group by person name
        val peopleGrouped = lentTransactions
            .filter { !it.personName.isNullOrBlank() }
            .groupBy { it.personName!!.trim() }

        val peopleList = peopleGrouped.map { (name, txList) ->
            val gaveTx = txList.filter { !it.category.equals("Got from Person", ignoreCase = true) }
            val gotTx = txList.filter { it.category.equals("Got from Person", ignoreCase = true) }

            val totalLent = gaveTx.sumOf { it.amount }
            val totalGot = gotTx.sumOf { it.amount }

            val netBalance = totalLent - totalGot
            val pending = kotlin.math.abs(netBalance)

            PersonWithDebts(
                personName = name,
                totalLent = totalLent,
                totalPending = pending,
                isFullySettled = pending < 0.01,
                transactions = txList.sortedByDescending { it.timestamp },
                totalGot = totalGot,
                netBalance = netBalance
            )
        }.sortedWith(
            compareByDescending<PersonWithDebts> { !it.isFullySettled }
                .thenByDescending { it.totalPending }
                .thenBy { it.personName.lowercase() }
        )

        val totalLentPending = peopleList.sumOf { if (it.netBalance > 0) it.netBalance else 0.0 }
        val unsettledLentCount = peopleList.count { !it.isFullySettled }

        // Smart Search + Type & Account filtering for list display (newest first for date grouping)
        val accountNameById = accounts.associate { it.id to it.name }
        val normalizedSearch = search.trim()
        val filtered = currentMonthTx.filter { tx ->
            val matchesAccount = accountFilter == null || tx.accountId == accountFilter || tx.toAccountId == accountFilter
            val matchesCategory = categoryFilter == null || tx.category.equals(categoryFilter, ignoreCase = true)
            val matchesType = when (typeFilter) {
                OverviewTypeFilter.ALL -> true
                OverviewTypeFilter.EXPENSE -> tx.type == TransactionType.EXPENSE.name
                OverviewTypeFilter.INCOME -> tx.type == TransactionType.INCOME.name
                OverviewTypeFilter.PEOPLE -> tx.type == TransactionType.LENT.name
            }
            val matchesSearch = if (normalizedSearch.isEmpty()) {
                true
            } else {
                val accName = accountNameById[tx.accountId].orEmpty()
                val cleanAmount = if (tx.amount % 1.0 == 0.0) tx.amount.toLong().toString() else tx.amount.toString()
                val typeKeyword = when (tx.type) {
                    TransactionType.EXPENSE.name -> "expense spent"
                    TransactionType.INCOME.name -> "income received"
                    TransactionType.LENT.name -> {
                        val statusWord = if (tx.isSettled) "settled" else "pending"
                        if (tx.category.equals("Got from Person", ignoreCase = true)) {
                            "people got received $statusWord"
                        } else {
                            "people gave lent $statusWord"
                        }
                    }
                    else -> "transfer"
                }
                tx.category.contains(normalizedSearch, ignoreCase = true) ||
                        tx.note.contains(normalizedSearch, ignoreCase = true) ||
                        (tx.personName?.contains(normalizedSearch, ignoreCase = true) == true) ||
                        accName.contains(normalizedSearch, ignoreCase = true) ||
                        cleanAmount.contains(normalizedSearch) ||
                        tx.amount.toString().contains(normalizedSearch) ||
                        typeKeyword.contains(normalizedSearch, ignoreCase = true)
            }
            matchesAccount && matchesCategory && matchesType && matchesSearch
        }.sortedByDescending { it.timestamp }

        val resolvedDefaultAccountId = settings.defaultAccountId
            ?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id

        PaisaUiState(
            accounts = accountsWithBalance,
            allTransactions = allTx,
            currentMonthTransactions = currentMonthTx,
            filteredTransactions = filtered,
            recurringEntries = recurringEntries,
            deletedTransactions = deletedTransactions,
            totalNetWorth = totalNetWorth,
            monthlyTotalIncome = monthlyIncome,
            monthlyTotalExpense = monthlyExpense,
            monthlyNetSavings = monthlyNetSavings,
            todaySpend = todaySpend,
            categorySpendings = categorySpendings,
            weeklyDailyTrends = weeklyTrends,
            selectedMonthYear = monthYearKey,
            selectedMonthDisplayName = monthDisplayName,
            selectedDateMillis = cal.timeInMillis,
            isSpecificDayFiltered = isDayFiltered,
            selectedAccountFilterId = accountFilter,
            searchQuery = search,
            selectedTypeFilter = typeFilter,
            selectedCategoryFilter = categoryFilter,
            currentTab = tab,
            showAddTransactionSheet = showAdd,
            editingTransaction = editingTx,
            showAddAccountDialog = showAccount,
            editingAccount = editingAcc,
            currencySymbol = settings.currencySymbol,
            hideBalances = settings.hideBalances,
            defaultAccountId = resolvedDefaultAccountId,
            pdfAccountHolderName = settings.pdfAccountHolderName,
            pdfDateFormat = settings.pdfDateFormat,
            settings = settings,
            activeExpenseCategories = settings.getActiveCategories(TransactionType.EXPENSE),
            activeIncomeCategories = settings.getActiveCategories(TransactionType.INCOME),
            totalLentPending = totalLentPending,
            unsettledLentCount = unsettledLentCount,
            transactionPendingDelete = pendingDelete,
            undoBanner = undoBanner,
            peopleList = peopleList,
            selectedPersonForRecord = selectedPersonRecord,
            personForAddingMoney = personAddingMoney,
            isPersonMoneyGotMode = isGotMode,
            editingPersonTransaction = editingPersonTx,
            showAddNewPersonDialog = showNewPerson,
            showExportPdfDialog = showExportDialog,
            personForExportPdf = exportPerson,
            showSettingsScreen = showSettings
        )
    }.flowOn(Dispatchers.Default).stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PaisaUiState()
    )

    fun setTab(tab: PaisaTab) {
        if (_selectedTab.value == tab && tab == PaisaTab.PEOPLE) {
            _selectedPersonForRecord.value = null
        } else if (tab != PaisaTab.PEOPLE) {
            _selectedPersonForRecord.value = null
        }
        _showSettingsScreen.value = false
        _selectedTab.value = tab
    }

    fun openSettingsScreen() {
        _showSettingsScreen.value = true
    }

    fun closeSettingsScreen() {
        _showSettingsScreen.value = false
    }

    fun nextMonth() {
        val isDay = selectedCalendar.value.get(Calendar.MILLISECOND) == 1
        val newCal = Calendar.getInstance().apply {
            time = selectedCalendar.value.time
            if (isDay) {
                add(Calendar.DAY_OF_MONTH, 1)
                set(Calendar.MILLISECOND, 1)
            } else {
                add(Calendar.MONTH, 1)
                set(Calendar.MILLISECOND, 0)
            }
        }
        selectedCalendar.value = newCal
    }

    fun previousMonth() {
        val isDay = selectedCalendar.value.get(Calendar.MILLISECOND) == 1
        val newCal = Calendar.getInstance().apply {
            time = selectedCalendar.value.time
            if (isDay) {
                add(Calendar.DAY_OF_MONTH, -1)
                set(Calendar.MILLISECOND, 1)
            } else {
                add(Calendar.MONTH, -1)
                set(Calendar.MILLISECOND, 0)
            }
        }
        selectedCalendar.value = newCal
    }

    fun resetToCurrentMonth() {
        selectedCalendar.value = Calendar.getInstance().apply {
            set(Calendar.MILLISECOND, 0)
        }
    }

    fun selectCalendarDate(year: Int, monthZeroBased: Int, dayOfMonth: Int, filterByDay: Boolean) {
        val newCal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroBased)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, dayOfMonth.coerceIn(1, maxDay))
            set(Calendar.MILLISECOND, if (filterByDay) 1 else 0)
        }
        selectedCalendar.value = newCal
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setTypeFilter(filter: OverviewTypeFilter) {
        _selectedTypeFilter.value = filter
        if (filter != OverviewTypeFilter.EXPENSE) {
            _selectedCategoryFilter.value = null
        }
    }

    fun setAccountFilter(accountId: Long?) {
        _selectedAccountFilterId.value = accountId
    }

    fun setCategoryFilter(category: String?) {
        _selectedCategoryFilter.value = category
    }

    fun openAddTransactionSheet(editing: TransactionEntity? = null) {
        _editingTransaction.value = editing
        _showAddTransactionSheet.value = true
    }

    fun closeAddTransactionSheet() {
        _showAddTransactionSheet.value = false
        _editingTransaction.value = null
    }

    fun openAddAccountDialog(editing: AccountEntity? = null) {
        _editingAccount.value = editing
        _showAddAccountDialog.value = true
    }

    fun closeAddAccountDialog() {
        _showAddAccountDialog.value = false
        _editingAccount.value = null
    }

    fun openPersonRecord(personName: String) {
        _selectedPersonForRecord.value = personName
    }

    fun closePersonRecord() {
        _selectedPersonForRecord.value = null
    }

    fun openAddMoneyToPerson(
        personName: String,
        isYouGot: Boolean = false,
        editingTransaction: TransactionEntity? = null
    ) {
        _editingPersonTransaction.value = editingTransaction
        _isPersonMoneyGotMode.value = editingTransaction?.category?.equals("Got from Person", ignoreCase = true) ?: isYouGot
        _personForAddingMoney.value = personName
    }

    fun closeAddMoneyToPerson() {
        _personForAddingMoney.value = null
        _editingPersonTransaction.value = null
    }

    fun openAddNewPersonDialog() {
        _showAddNewPersonDialog.value = true
    }

    fun closeAddNewPersonDialog() {
        _showAddNewPersonDialog.value = false
    }

    fun openExportPdfDialog(personName: String? = null) {
        _personForExportPdf.value = personName
        _showExportPdfDialog.value = true
    }

    fun closeExportPdfDialog() {
        _showExportPdfDialog.value = false
        _personForExportPdf.value = null
    }

    fun requestDeleteTransaction(transaction: TransactionEntity) {
        _transactionPendingDelete.value = transaction
    }

    private fun notifyWidgets() {
        context?.let { PaisaWidgetProvider.updateAllWidgets(it) }
    }

    private fun buildDeletedHistoryEntity(
        tx: TransactionEntity,
        accountNames: Map<Long, String>,
        deletedAt: Long = System.currentTimeMillis()
    ): DeletedTransactionEntity {
        return DeletedTransactionEntity(
            originalTransactionId = tx.id,
            accountId = tx.accountId,
            accountName = accountNames[tx.accountId] ?: "Account",
            toAccountId = tx.toAccountId,
            toAccountName = tx.toAccountId?.let { accountNames[it] ?: "Account" },
            amount = tx.amount,
            type = tx.type,
            category = tx.category,
            note = tx.note,
            timestamp = tx.timestamp,
            personName = tx.personName,
            isSettled = tx.isSettled,
            deletedAt = deletedAt
        )
    }

    fun confirmDeleteTransaction() {
        val tx = _transactionPendingDelete.value
        if (tx != null) {
            viewModelScope.launch {
                val accountNames = repository.getAllAccountsSnapshot().associate { it.id to it.name }
                repository.insertDeletedTransaction(buildDeletedHistoryEntity(tx, accountNames))
                repository.deleteTransaction(tx)
                _transactionPendingDelete.value = null
                notifyWidgets()
            }
        }
    }

    fun cancelDeleteTransaction() {
        _transactionPendingDelete.value = null
    }

    private fun formatUndoAmount(amount: Double): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 2
            minimumFractionDigits = 0
        }
        return "${settingsFlow.value.currencySymbol}${formatter.format(amount)}"
    }

    private fun showUndoBanner(banner: UndoBannerState) {
        undoDismissJob?.cancel()
        _undoBanner.value = banner
        undoDismissJob = viewModelScope.launch {
            delay(4800L)
            if (_undoBanner.value?.id == banner.id) {
                _undoBanner.value = null
            }
        }
    }

    fun deleteTransactionWithUndo(transaction: TransactionEntity) {
        viewModelScope.launch {
            val accountNames = repository.getAllAccountsSnapshot().associate { it.id to it.name }
            val historyId = repository.insertDeletedTransaction(buildDeletedHistoryEntity(transaction, accountNames))
            repository.deleteTransaction(transaction)
            notifyWidgets()
            val label = when (transaction.type) {
                TransactionType.LENT.name -> transaction.personName?.takeIf { it.isNotBlank() } ?: "Person entry"
                TransactionType.TRANSFER.name -> "Transfer"
                else -> transaction.category
            }
            showUndoBanner(
                UndoBannerState(
                    message = "Deleted $label • ${formatUndoAmount(transaction.amount)}",
                    actionType = UndoActionType.DELETED,
                    deletedTransaction = transaction,
                    deletedHistoryId = historyId.takeIf { it > 0L }
                )
            )
        }
    }

    fun duplicateTransaction(transaction: TransactionEntity) {
        viewModelScope.launch {
            val duplicated = transaction.copy(
                id = 0L,
                timestamp = System.currentTimeMillis()
            )
            val newId = repository.insertTransaction(duplicated)
            notifyWidgets()
            val label = when (transaction.type) {
                TransactionType.LENT.name -> transaction.personName?.takeIf { it.isNotBlank() } ?: "Person entry"
                TransactionType.TRANSFER.name -> "Transfer"
                else -> transaction.category
            }
            showUndoBanner(
                UndoBannerState(
                    message = "Duplicated $label • ${formatUndoAmount(transaction.amount)}",
                    actionType = UndoActionType.DUPLICATED,
                    duplicatedTransactionId = newId
                )
            )
        }
    }

    fun undoLastAction() {
        val banner = _undoBanner.value ?: return
        undoDismissJob?.cancel()
        _undoBanner.value = null
        viewModelScope.launch {
            when (banner.actionType) {
                UndoActionType.DELETED -> {
                    banner.deletedTransaction?.let { tx ->
                        repository.insertTransaction(tx)
                        banner.deletedHistoryId?.let { histId ->
                            repository.deleteDeletedHistoryItem(histId)
                        }
                        notifyWidgets()
                    }
                }
                UndoActionType.DUPLICATED -> {
                    banner.duplicatedTransactionId?.let { newId ->
                        repository.deleteTransactionById(newId)
                        notifyWidgets()
                    }
                }
                UndoActionType.SETTLED -> {
                    banner.settledTransactionId?.let { settleId ->
                        repository.deleteTransactionById(settleId)
                        notifyWidgets()
                    }
                }
            }
        }
    }

    fun dismissUndoBanner() {
        undoDismissJob?.cancel()
        _undoBanner.value = null
    }

    fun toggleTransactionSettled(transaction: TransactionEntity) {
        viewModelScope.launch {
            repository.updateSettledStatus(transaction.id, !transaction.isSettled)
            notifyWidgets()
        }
    }

    fun settleAllForPerson(personName: String) {
        viewModelScope.launch {
            val person = uiState.value.peopleList.firstOrNull {
                it.personName.trim().equals(personName.trim(), ignoreCase = true)
            } ?: return@launch

            val diff = person.netBalance
            if (kotlin.math.abs(diff) >= 0.01) {
                val defaultAccountId = person.transactions.firstOrNull()?.accountId
                    ?: uiState.value.accounts.firstOrNull()?.account?.id
                    ?: 1L
                val isYouGot = diff > 0
                val settledAmount = kotlin.math.abs(diff)
                val settledName = person.personName.trim()
                val settleTx = TransactionEntity(
                    accountId = defaultAccountId,
                    amount = settledAmount,
                    type = TransactionType.LENT.name,
                    category = if (isYouGot) "Got from Person" else "Gave to Person",
                    note = "Settled balance",
                    timestamp = System.currentTimeMillis(),
                    personName = settledName,
                    isSettled = true
                )
                val settleId = repository.insertTransaction(settleTx)
                notifyWidgets()
                showUndoBanner(
                    UndoBannerState(
                        message = "Settled $settledName • ${formatUndoAmount(settledAmount)}",
                        actionType = UndoActionType.SETTLED,
                        settledTransactionId = settleId
                    )
                )
            }
        }
    }

    fun deletePerson(personName: String) {
        viewModelScope.launch {
            val allTx = repository.getAllTransactionsSnapshot()
            val accountNames = repository.getAllAccountsSnapshot().associate { it.id to it.name }
            val personTx = allTx.filter {
                it.type == TransactionType.LENT.name &&
                it.personName?.trim().equals(personName.trim(), ignoreCase = true)
            }
            val now = System.currentTimeMillis()
            if (personTx.isNotEmpty()) {
                repository.insertDeletedTransactions(
                    personTx.map { buildDeletedHistoryEntity(it, accountNames, deletedAt = now) }
                )
            }
            personTx.forEach {
                repository.deleteTransaction(it)
            }
            if (_selectedPersonForRecord.value?.trim().equals(personName.trim(), ignoreCase = true)) {
                _selectedPersonForRecord.value = null
            }
            notifyWidgets()
        }
    }

    fun giveMoneyToPerson(
        personName: String,
        amount: Double,
        accountId: Long,
        note: String,
        isYouGot: Boolean = false,
        timestamp: Long = System.currentTimeMillis(),
        editingId: Long = 0L,
        isSettled: Boolean = false
    ) {
        viewModelScope.launch {
            val tx = TransactionEntity(
                id = editingId,
                accountId = accountId,
                amount = amount,
                type = TransactionType.LENT.name,
                category = if (isYouGot) "Got from Person" else "Gave to Person",
                note = note.trim(),
                timestamp = timestamp,
                personName = personName.trim(),
                isSettled = isSettled
            )
            if (editingId == 0L) {
                repository.insertTransaction(tx)
            } else {
                repository.updateTransaction(tx)
            }
            closeAddMoneyToPerson()
            closeAddNewPersonDialog()
            notifyWidgets()
        }
    }

    fun saveTransaction(
        id: Long = 0,
        accountId: Long,
        toAccountId: Long? = null,
        amount: Double,
        type: TransactionType,
        category: String,
        note: String,
        timestamp: Long,
        personName: String? = null,
        isSettled: Boolean = false
    ) {
        viewModelScope.launch {
            val tx = TransactionEntity(
                id = id,
                accountId = accountId,
                toAccountId = if (type == TransactionType.TRANSFER) toAccountId else null,
                amount = amount,
                type = type.name,
                category = category,
                note = note.trim(),
                timestamp = timestamp,
                personName = personName?.trim()?.ifBlank { null },
                isSettled = isSettled
            )
            if (id == 0L) {
                repository.insertTransaction(tx)
            } else {
                repository.updateTransaction(tx)
            }
            closeAddTransactionSheet()
            notifyWidgets()
        }
    }

    fun deleteTransaction(transaction: TransactionEntity) {
        requestDeleteTransaction(transaction)
    }

    fun createAccount(name: String, type: String, initialBalance: Double, colorHex: Long) {
        viewModelScope.launch {
            val account = AccountEntity(
                name = name.trim(),
                type = type,
                initialBalance = initialBalance,
                colorHex = colorHex
            )
            repository.insertAccount(account)
            closeAddAccountDialog()
            notifyWidgets()
        }
    }

    fun updateAccount(id: Long, name: String, type: String, initialBalance: Double, colorHex: Long) {
        viewModelScope.launch {
            val updated = AccountEntity(
                id = id,
                name = name.trim(),
                type = type,
                initialBalance = initialBalance,
                colorHex = colorHex
            )
            repository.updateAccount(updated)
            closeAddAccountDialog()
            notifyWidgets()
        }
    }

    fun deleteAccount(account: AccountEntity) {
        viewModelScope.launch {
            val allAccounts = repository.getAllAccountsSnapshot()
            val accountNames = allAccounts.associate { it.id to it.name }
            val affectedTx = repository.getAllTransactionsSnapshot().filter {
                it.accountId == account.id || it.toAccountId == account.id
            }
            val now = System.currentTimeMillis()
            if (affectedTx.isNotEmpty()) {
                repository.insertDeletedTransactions(
                    affectedTx.map { buildDeletedHistoryEntity(it, accountNames, deletedAt = now) }
                )
            }
            repository.deleteAccount(account)
            notifyWidgets()
        }
    }

    fun restoreDeletedTransaction(item: DeletedTransactionEntity) {
        viewModelScope.launch {
            var currentAccounts = repository.getAllAccountsSnapshot()
            if (currentAccounts.isEmpty()) {
                repository.ensureDefaultAccountsExist()
                currentAccounts = repository.getAllAccountsSnapshot()
            }
            val accountIds = currentAccounts.map { it.id }.toSet()
            val fallbackAccountId = settingsFlow.value.defaultAccountId?.takeIf { it in accountIds }
                ?: currentAccounts.firstOrNull()?.id
                ?: return@launch

            val targetAccountId = if (item.accountId in accountIds) item.accountId else fallbackAccountId
            val targetToAccountId = if (item.type == TransactionType.TRANSFER.name) {
                item.toAccountId?.takeIf { it in accountIds && it != targetAccountId }
                    ?: currentAccounts.firstOrNull { it.id != targetAccountId }?.id
            } else {
                null
            }

            val restoredTx = TransactionEntity(
                id = 0L,
                accountId = targetAccountId,
                toAccountId = targetToAccountId,
                amount = item.amount,
                type = item.type,
                category = item.category,
                note = item.note,
                timestamp = item.timestamp,
                personName = item.personName,
                isSettled = item.isSettled
            )
            repository.insertTransaction(restoredTx)
            repository.deleteDeletedHistoryItem(item.historyId)
            notifyWidgets()
        }
    }

    fun permanentlyDeleteHistoryItem(historyId: Long) {
        viewModelScope.launch {
            repository.deleteDeletedHistoryItem(historyId)
        }
    }

    fun clearDeletedHistory() {
        viewModelScope.launch {
            repository.clearDeletedHistory()
        }
    }

    fun loadDemoData() {
        viewModelScope.launch {
            repository.seedDemoData(uiState.value.selectedMonthYear)
            notifyWidgets()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            notifyWidgets()
        }
    }

    // ---- Settings & Preferences Actions ----

    fun setDefaultAccountId(accountId: Long?) {
        preferencesManager?.setDefaultAccountId(accountId)
    }

    fun setHideBalances(hide: Boolean) {
        preferencesManager?.setHideBalances(hide)
        notifyWidgets()
    }

    fun toggleHideBalances() {
        val current = settingsFlow.value.hideBalances
        setHideBalances(!current)
    }

    fun setAutoLockDelaySeconds(seconds: Int) {
        preferencesManager?.setAutoLockDelaySeconds(seconds)
    }

    fun setDailyReminder(enabled: Boolean, hour: Int = settingsFlow.value.dailyReminderHour, minute: Int = settingsFlow.value.dailyReminderMinute) {
        preferencesManager?.setDailyReminder(enabled, hour, minute)
        context?.let { ctx ->
            if (enabled) {
                DailyReminderScheduler.ensureNotificationChannel(ctx)
                DailyReminderScheduler.scheduleDailyReminder(ctx, hour, minute)
            } else {
                DailyReminderScheduler.cancelDailyReminder(ctx)
            }
        }
    }

    fun setPdfDefaults(holderName: String, currencySymbol: String, dateFormat: String) {
        preferencesManager?.setPdfDefaults(holderName, currencySymbol, dateFormat)
        notifyWidgets()
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        preferencesManager?.setHapticFeedbackEnabled(enabled)
    }

    fun setHistoryRetentionDays(days: Int) {
        preferencesManager?.setHistoryRetentionDays(days)
        if (days > 0) {
            viewModelScope.launch {
                repository.pruneDeletedHistoryOlderThan(days)
            }
        }
    }

    fun setMonthlyBackupReminder(enabled: Boolean) {
        preferencesManager?.setMonthlyBackupReminder(enabled)
        context?.let { ctx ->
            if (enabled) {
                DailyReminderScheduler.ensureBackupNotificationChannel(ctx)
                DailyReminderScheduler.scheduleMonthlyBackupReminder(
                    context = ctx,
                    lastBackupMillis = settingsFlow.value.lastBackupTimestampMillis
                )
            } else {
                DailyReminderScheduler.cancelMonthlyBackupReminder(ctx)
            }
        }
    }

    private suspend fun pruneExpiredDeletedHistory() {
        val retentionDays = settingsFlow.value.historyRetentionDays
        if (retentionDays > 0) {
            repository.pruneDeletedHistoryOlderThan(retentionDays)
        }
    }

    fun addCustomCategory(
        name: String,
        type: TransactionType,
        emoji: String? = null,
        colorHex: Long? = null
    ): Boolean {
        return preferencesManager?.addCustomCategory(name, type, emoji, colorHex) ?: false
    }

    fun renameCategory(originalKey: String, newName: String, isCustom: Boolean, type: TransactionType) {
        val oldDisplayName = preferencesManager?.renameCategory(originalKey, newName, isCustom, type) ?: return
        val cleanNew = newName.trim()
        if (cleanNew.isNotBlank() && !oldDisplayName.equals(cleanNew, ignoreCase = false)) {
            viewModelScope.launch {
                repository.renameCategoryInTransactions(oldDisplayName, cleanNew, type)
            }
        }
    }

    fun toggleCategoryHidden(key: String, type: TransactionType) {
        preferencesManager?.toggleCategoryHidden(key, type)
    }

    fun deleteCustomCategory(name: String, type: TransactionType) {
        preferencesManager?.deleteCustomCategory(name, type)
    }

    // ---- Recurring Entries Actions ----

    fun addRecurringEntry(
        title: String,
        amount: Double,
        type: TransactionType,
        category: String,
        accountId: Long,
        dayOfMonth: Int,
        note: String,
        logImmediatelyIfDue: Boolean = true
    ) {
        viewModelScope.launch {
            val cleanDay = dayOfMonth.coerceIn(1, 28)
            val now = Calendar.getInstance()
            val currentMonthKey = String.format(
                Locale.US,
                "%04d-%02d",
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1
            )
            val isDueTodayOrEarlier = now.get(Calendar.DAY_OF_MONTH) >= cleanDay
            val shouldLogNow = logImmediatelyIfDue && isDueTodayOrEarlier

            val entry = RecurringEntryEntity(
                title = title.trim(),
                amount = amount,
                type = type.name,
                category = category,
                accountId = accountId,
                dayOfMonth = cleanDay,
                note = note.trim(),
                isActive = true,
                lastLoggedMonth = if (shouldLogNow) currentMonthKey else null
            )
            repository.insertRecurringEntry(entry)

            if (shouldLogNow) {
                insertTransactionForRecurring(entry)
            }
            notifyWidgets()
        }
    }

    fun toggleRecurringEntryActive(entry: RecurringEntryEntity) {
        viewModelScope.launch {
            repository.updateRecurringEntry(entry.copy(isActive = !entry.isActive))
        }
    }

    fun deleteRecurringEntry(entry: RecurringEntryEntity) {
        viewModelScope.launch {
            repository.deleteRecurringEntry(entry)
        }
    }

    fun logRecurringEntryNow(entry: RecurringEntryEntity) {
        viewModelScope.launch {
            val now = Calendar.getInstance()
            val currentMonthKey = String.format(
                Locale.US,
                "%04d-%02d",
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH) + 1
            )
            insertTransactionForRecurring(entry)
            repository.updateRecurringEntry(entry.copy(lastLoggedMonth = currentMonthKey))
            notifyWidgets()
        }
    }

    private suspend fun processDueRecurringEntries() {
        val entries = repository.getAllRecurringEntriesSnapshot()
        if (entries.isEmpty()) return

        val accounts = repository.getAllAccountsSnapshot()
        val fallbackAccountId = accounts.firstOrNull()?.id ?: return

        val now = Calendar.getInstance()
        val todayDay = now.get(Calendar.DAY_OF_MONTH)
        val currentMonthKey = String.format(
            Locale.US,
            "%04d-%02d",
            now.get(Calendar.YEAR),
            now.get(Calendar.MONTH) + 1
        )

        var loggedAny = false
        entries.forEach { entry ->
            if (entry.isActive && entry.lastLoggedMonth != currentMonthKey && todayDay >= entry.dayOfMonth) {
                val targetAccId = if (accounts.any { it.id == entry.accountId }) entry.accountId else fallbackAccountId
                val scheduledCal = Calendar.getInstance().apply {
                    set(Calendar.DAY_OF_MONTH, entry.dayOfMonth.coerceAtMost(getActualMaximum(Calendar.DAY_OF_MONTH)))
                    set(Calendar.HOUR_OF_DAY, 9)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                insertTransactionForRecurring(
                    entry.copy(accountId = targetAccId),
                    timestampMillis = scheduledCal.timeInMillis
                )
                repository.updateRecurringEntry(entry.copy(lastLoggedMonth = currentMonthKey))
                loggedAny = true
            }
        }
        if (loggedAny) {
            notifyWidgets()
        }
    }

    private suspend fun insertTransactionForRecurring(
        entry: RecurringEntryEntity,
        timestampMillis: Long = System.currentTimeMillis()
    ) {
        val combinedNote = buildString {
            append(entry.title)
            if (entry.note.isNotBlank()) {
                append(" • ")
                append(entry.note)
            }
            append(" (Recurring)")
        }
        repository.insertTransaction(
            TransactionEntity(
                accountId = entry.accountId,
                amount = entry.amount,
                type = entry.type,
                category = entry.category,
                note = combinedNote,
                timestamp = timestampMillis
            )
        )
    }

    // ---- Backup / Restore & CSV Export Actions ----

    fun exportBackupJson(uri: Uri, onComplete: (Result<BackupRestoreSummary>) -> Unit) {
        val ctx = context ?: return
        val prefs = preferencesManager ?: return
        viewModelScope.launch {
            val result = DataPortabilityManager.exportBackupJson(ctx, uri, repository, prefs)
            if (result.isSuccess) {
                val now = System.currentTimeMillis()
                prefs.recordLastBackupTimestamp(now)
                if (prefs.settings.value.monthlyBackupReminderEnabled) {
                    DailyReminderScheduler.ensureBackupNotificationChannel(ctx)
                    DailyReminderScheduler.scheduleMonthlyBackupReminder(ctx, now)
                }
            }
            onComplete(result)
        }
    }

    fun importBackupJson(uri: Uri, onComplete: (Result<BackupRestoreSummary>) -> Unit) {
        val ctx = context ?: return
        val prefs = preferencesManager ?: return
        viewModelScope.launch {
            val result = DataPortabilityManager.importBackupJson(ctx, uri, repository, prefs)
            if (result.isSuccess) {
                val s = prefs.settings.value
                if (s.dailyReminderEnabled) {
                    DailyReminderScheduler.ensureNotificationChannel(ctx)
                    DailyReminderScheduler.scheduleDailyReminder(ctx, s.dailyReminderHour, s.dailyReminderMinute)
                } else {
                    DailyReminderScheduler.cancelDailyReminder(ctx)
                }
                if (s.monthlyBackupReminderEnabled) {
                    DailyReminderScheduler.ensureBackupNotificationChannel(ctx)
                    DailyReminderScheduler.scheduleMonthlyBackupReminder(ctx, s.lastBackupTimestampMillis)
                } else {
                    DailyReminderScheduler.cancelMonthlyBackupReminder(ctx)
                }
                pruneExpiredDeletedHistory()
                notifyWidgets()
            }
            onComplete(result)
        }
    }

    fun exportCsv(uri: Uri, onComplete: (Result<Int>) -> Unit) {
        val ctx = context ?: return
        val prefs = preferencesManager ?: return
        viewModelScope.launch {
            val result = DataPortabilityManager.exportCsv(ctx, uri, repository, prefs)
            onComplete(result)
        }
    }
}

private data class CoreLedgerBundle(
    val accounts: List<AccountEntity>,
    val transactions: List<TransactionEntity>,
    val recurringEntries: List<RecurringEntryEntity>,
    val deletedTransactions: List<DeletedTransactionEntity>,
    val settings: PaisaSettings
)

class PaisaViewModelFactory(
    private val repository: PaisaRepository,
    private val context: Context? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PaisaViewModel::class.java)) {
            return PaisaViewModel(repository, context) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

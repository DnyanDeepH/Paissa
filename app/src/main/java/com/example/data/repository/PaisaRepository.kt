package com.example.data.repository

import com.example.data.local.dao.AccountDao
import com.example.data.local.dao.BudgetDao
import com.example.data.local.dao.DeletedTransactionDao
import com.example.data.local.dao.RecurringEntryDao
import com.example.data.local.dao.TransactionDao
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.BudgetEntity
import com.example.data.local.entity.DeletedTransactionEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.AccountType
import com.example.data.model.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.util.Calendar

class PaisaRepository(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val budgetDao: BudgetDao,
    private val recurringEntryDao: RecurringEntryDao? = null,
    private val deletedTransactionDao: DeletedTransactionDao? = null
) {
    val allAccounts: Flow<List<AccountEntity>> = accountDao.getAllAccounts()
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.getAllTransactions()
    val allRecurringEntries: Flow<List<RecurringEntryEntity>> =
        recurringEntryDao?.getAllRecurringEntries() ?: flowOf(emptyList())
    val allDeletedTransactions: Flow<List<DeletedTransactionEntity>> =
        deletedTransactionDao?.getAllDeletedTransactions() ?: flowOf(emptyList())

    fun getTransactionsBetween(startTime: Long, endTime: Long): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsBetween(startTime, endTime)
    }

    fun getTransactionsForAccount(accountId: Long): Flow<List<TransactionEntity>> {
        return transactionDao.getTransactionsForAccount(accountId)
    }

    fun getBudgetForMonth(monthYear: String): Flow<BudgetEntity?> {
        return budgetDao.getBudgetForMonth(monthYear)
    }

    suspend fun insertTransaction(transaction: TransactionEntity): Long = withContext(Dispatchers.IO) {
        transactionDao.insertTransaction(transaction)
    }

    suspend fun updateTransaction(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        transactionDao.updateTransaction(transaction)
    }

    suspend fun deleteTransaction(transaction: TransactionEntity) = withContext(Dispatchers.IO) {
        transactionDao.deleteTransaction(transaction)
    }

    suspend fun deleteTransactionById(id: Long) = withContext(Dispatchers.IO) {
        transactionDao.deleteTransactionById(id)
    }

    suspend fun updateSettledStatus(id: Long, isSettled: Boolean) = withContext(Dispatchers.IO) {
        transactionDao.updateSettledStatus(id, isSettled)
    }

    suspend fun renameCategoryInTransactions(oldName: String, newName: String, type: TransactionType) = withContext(Dispatchers.IO) {
        transactionDao.updateCategoryName(oldName, newName, type.name)
    }

    suspend fun insertAccount(account: AccountEntity): Long = withContext(Dispatchers.IO) {
        accountDao.insertAccount(account)
    }

    suspend fun updateAccount(account: AccountEntity) = withContext(Dispatchers.IO) {
        accountDao.updateAccount(account)
    }

    suspend fun deleteAccount(account: AccountEntity) = withContext(Dispatchers.IO) {
        accountDao.deleteAccount(account)
    }

    suspend fun insertRecurringEntry(entry: RecurringEntryEntity): Long = withContext(Dispatchers.IO) {
        recurringEntryDao?.insertRecurringEntry(entry) ?: 0L
    }

    suspend fun updateRecurringEntry(entry: RecurringEntryEntity) = withContext(Dispatchers.IO) {
        recurringEntryDao?.updateRecurringEntry(entry)
    }

    suspend fun deleteRecurringEntry(entry: RecurringEntryEntity) = withContext(Dispatchers.IO) {
        recurringEntryDao?.deleteRecurringEntry(entry)
    }

    suspend fun insertDeletedTransaction(item: DeletedTransactionEntity): Long = withContext(Dispatchers.IO) {
        deletedTransactionDao?.insertDeletedTransaction(item) ?: 0L
    }

    suspend fun insertDeletedTransactions(items: List<DeletedTransactionEntity>) = withContext(Dispatchers.IO) {
        if (items.isNotEmpty()) {
            deletedTransactionDao?.insertDeletedTransactions(items)
        }
    }

    suspend fun deleteDeletedHistoryItem(historyId: Long) = withContext(Dispatchers.IO) {
        deletedTransactionDao?.deleteByHistoryId(historyId)
    }

    suspend fun clearDeletedHistory() = withContext(Dispatchers.IO) {
        deletedTransactionDao?.clearAll()
    }

    suspend fun pruneDeletedHistoryOlderThan(days: Int) = withContext(Dispatchers.IO) {
        if (days <= 0) return@withContext
        val cutoffMillis = System.currentTimeMillis() - (days.toLong() * 86_400_000L)
        deletedTransactionDao?.deleteOlderThan(cutoffMillis)
    }

    suspend fun getAllRecurringEntriesSnapshot(): List<RecurringEntryEntity> = withContext(Dispatchers.IO) {
        recurringEntryDao?.getAllRecurringEntriesSnapshot() ?: emptyList()
    }

    suspend fun getAllAccountsSnapshot(): List<AccountEntity> = withContext(Dispatchers.IO) {
        accountDao.getAllAccountsSnapshot()
    }

    suspend fun getAllTransactionsSnapshot(): List<TransactionEntity> = withContext(Dispatchers.IO) {
        transactionDao.getAllTransactionsSnapshot()
    }

    suspend fun replaceAllFromBackup(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>,
        recurringEntries: List<RecurringEntryEntity>
    ) = withContext(Dispatchers.IO) {
        transactionDao.clearTransactions()
        accountDao.clearAccounts()
        recurringEntryDao?.clearRecurringEntries()
        if (accounts.isNotEmpty()) {
            accountDao.insertAccounts(accounts)
        } else {
            ensureDefaultAccountsExist()
        }
        if (transactions.isNotEmpty()) {
            transactionDao.insertTransactions(transactions)
        }
        if (recurringEntries.isNotEmpty()) {
            recurringEntryDao?.insertRecurringEntries(recurringEntries)
        }
    }

    suspend fun setBudget(monthYear: String, limit: Double, thresholdPercent: Int = 80) = withContext(Dispatchers.IO) {
        val existing = budgetDao.getBudgetForMonthDirect(monthYear)
        if (existing != null) {
            budgetDao.updateBudget(existing.copy(monthlyLimit = limit, alertThresholdPercent = thresholdPercent))
        } else {
            budgetDao.insertOrUpdateBudget(
                BudgetEntity(
                    monthYear = monthYear,
                    monthlyLimit = limit,
                    alertThresholdPercent = thresholdPercent
                )
            )
        }
    }

    suspend fun ensureDefaultAccountsExist() = withContext(Dispatchers.IO) {
        if (accountDao.getAccountCount() == 0) {
            accountDao.insertAccounts(
                listOf(
                    AccountEntity(name = "Main Bank", type = AccountType.BANK.name, initialBalance = 0.0, colorHex = 0xFF006D40),
                    AccountEntity(name = "Cash Wallet", type = AccountType.CASH.name, initialBalance = 0.0, colorHex = 0xFF43A047),
                    AccountEntity(name = "Credit Card", type = AccountType.CREDIT_CARD.name, initialBalance = 0.0, colorHex = 0xFFAB47BC)
                )
            )
        }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        transactionDao.clearTransactions()
        accountDao.clearAccounts()
        budgetDao.clearBudgets()
        recurringEntryDao?.clearRecurringEntries()
        deletedTransactionDao?.clearAll()
        ensureDefaultAccountsExist()
    }

    suspend fun seedDemoData(monthYear: String) = withContext(Dispatchers.IO) {
        transactionDao.clearTransactions()
        accountDao.clearAccounts()
        budgetDao.clearBudgets()

        val bankId = accountDao.insertAccount(
            AccountEntity(name = "Salary Bank", type = AccountType.BANK.name, initialBalance = 45000.0, colorHex = 0xFF006D40)
        )
        val cashId = accountDao.insertAccount(
            AccountEntity(name = "Cash Wallet", type = AccountType.CASH.name, initialBalance = 6000.0, colorHex = 0xFF43A047)
        )
        val cardId = accountDao.insertAccount(
            AccountEntity(name = "Credit Card", type = AccountType.CREDIT_CARD.name, initialBalance = 0.0, colorHex = 0xFFAB47BC)
        )

        // Set monthly budget
        budgetDao.insertOrUpdateBudget(
            BudgetEntity(monthYear = monthYear, monthlyLimit = 25000.0, alertThresholdPercent = 80)
        )

        val cal = Calendar.getInstance()
        val now = cal.timeInMillis

        // Add demo transactions across current week
        val demoTxList = listOf(
            TransactionEntity(accountId = bankId, amount = 65000.0, type = TransactionType.INCOME.name, category = "Salary", note = "Monthly salary credit", timestamp = now - 5 * 86400000L),
            TransactionEntity(accountId = bankId, amount = 4500.0, type = TransactionType.EXPENSE.name, category = "Bills & Utilities", note = "Electricity & WiFi bill", timestamp = now - 4 * 86400000L),
            TransactionEntity(accountId = bankId, amount = 3200.0, type = TransactionType.EXPENSE.name, category = "Groceries", note = "Supermarket restock", timestamp = now - 3 * 86400000L),
            TransactionEntity(accountId = cashId, amount = 850.0, type = TransactionType.EXPENSE.name, category = "Food & Dining", note = "Dinner with friends", timestamp = now - 2 * 86400000L),
            TransactionEntity(accountId = cardId, amount = 4200.0, type = TransactionType.EXPENSE.name, category = "Shopping", note = "New running shoes", timestamp = now - 1 * 86400000L),
            TransactionEntity(accountId = cashId, amount = 350.0, type = TransactionType.EXPENSE.name, category = "Transport", note = "Metro & cab recharge", timestamp = now - 12 * 3600000L),
            TransactionEntity(accountId = bankId, amount = 1200.0, type = TransactionType.EXPENSE.name, category = "Entertainment", note = "Movie tickets & snacks", timestamp = now - 4 * 3600000L),
            TransactionEntity(accountId = bankId, amount = 5000.0, type = TransactionType.INCOME.name, category = "Freelance", note = "UI Design project milestone", timestamp = now - 2 * 86400000L),
            TransactionEntity(accountId = cashId, amount = 2000.0, type = TransactionType.LENT.name, category = "Gave to Person", note = "Lent for travel tickets", personName = "Rahul Sharma", isSettled = false, timestamp = now - 1 * 86400000L)
        )
        transactionDao.insertTransactions(demoTxList)
    }
}

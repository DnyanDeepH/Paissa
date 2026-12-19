package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.DeletedTransactionEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.CategoryItem
import com.example.data.model.DefaultCategories
import com.example.settings.PaisaSettings

enum class PaisaTab(val title: String) {
    OVERVIEW("Overview"),
    ANALYTICS("Analytics"),
    PEOPLE("People"),
    ACCOUNTS("Accounts")
}

enum class OverviewTypeFilter(val label: String) {
    ALL("All"),
    EXPENSE("Expense"),
    INCOME("Income"),
    PEOPLE("People")
}

@Immutable
data class AccountWithBalance(
    val account: AccountEntity,
    val calculatedBalance: Double
)

@Immutable
data class CategorySpending(
    val categoryName: String,
    val totalAmount: Double,
    val percentage: Float,
    val color: Color,
    val icon: ImageVector,
    val transactionCount: Int,
    val emoji: String? = null
)

@Immutable
data class DailySpending(
    val dayLabel: String,
    val dateEpoch: Long,
    val amount: Double,
    val isToday: Boolean
)

@Immutable
data class PersonWithDebts(
    val personName: String,
    val totalLent: Double,
    val totalPending: Double,
    val isFullySettled: Boolean,
    val transactions: List<TransactionEntity>,
    val totalGot: Double = 0.0,
    val netBalance: Double = totalPending
)

enum class UndoActionType {
    DELETED,
    DUPLICATED,
    SETTLED
}

@Immutable
data class UndoBannerState(
    val id: Long = System.nanoTime(),
    val message: String,
    val actionType: UndoActionType,
    val deletedTransaction: TransactionEntity? = null,
    val deletedHistoryId: Long? = null,
    val duplicatedTransactionId: Long? = null,
    val settledTransactionId: Long? = null
)

@Immutable
data class PaisaUiState(
    val accounts: List<AccountWithBalance> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val currentMonthTransactions: List<TransactionEntity> = emptyList(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val recurringEntries: List<RecurringEntryEntity> = emptyList(),
    val deletedTransactions: List<DeletedTransactionEntity> = emptyList(),
    val totalNetWorth: Double = 0.0,
    val monthlyTotalIncome: Double = 0.0,
    val monthlyTotalExpense: Double = 0.0,
    val monthlyNetSavings: Double = 0.0,
    val todaySpend: Double = 0.0,
    val categorySpendings: List<CategorySpending> = emptyList(),
    val weeklyDailyTrends: List<DailySpending> = emptyList(),
    val selectedMonthYear: String = "",
    val selectedMonthDisplayName: String = "",
    val selectedDateMillis: Long = System.currentTimeMillis(),
    val isSpecificDayFiltered: Boolean = false,
    val selectedAccountFilterId: Long? = null,
    val searchQuery: String = "",
    val selectedTypeFilter: OverviewTypeFilter = OverviewTypeFilter.ALL,
    val selectedCategoryFilter: String? = null,
    val currentTab: PaisaTab = PaisaTab.OVERVIEW,
    val showAddTransactionSheet: Boolean = false,
    val editingTransaction: TransactionEntity? = null,
    val showAddAccountDialog: Boolean = false,
    val editingAccount: AccountEntity? = null,
    val currencySymbol: String = "₹",
    val hideBalances: Boolean = false,
    val defaultAccountId: Long? = null,
    val pdfAccountHolderName: String = "",
    val pdfDateFormat: String = "dd MMM yyyy",
    val settings: PaisaSettings = PaisaSettings(),
    val activeExpenseCategories: List<CategoryItem> = DefaultCategories.expenseCategories,
    val activeIncomeCategories: List<CategoryItem> = DefaultCategories.incomeCategories,
    val totalLentPending: Double = 0.0,
    val unsettledLentCount: Int = 0,
    val transactionPendingDelete: TransactionEntity? = null,
    val undoBanner: UndoBannerState? = null,
    val peopleList: List<PersonWithDebts> = emptyList(),
    val selectedPersonForRecord: String? = null,
    val personForAddingMoney: String? = null,
    val isPersonMoneyGotMode: Boolean = false,
    val editingPersonTransaction: TransactionEntity? = null,
    val showAddNewPersonDialog: Boolean = false,
    val showExportPdfDialog: Boolean = false,
    val personForExportPdf: String? = null,
    val showSettingsScreen: Boolean = false
)

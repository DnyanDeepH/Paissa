package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.AppDatabase
import com.example.data.model.TransactionType
import com.example.security.AppLockManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class PaisaWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val views = buildWidgetRemoteViews(context)
                appWidgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val componentName = ComponentName(context, PaisaWidgetProvider::class.java)
            val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (widgetIds.isNotEmpty()) {
                onUpdate(context, appWidgetManager, widgetIds)
            }
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val appWidgetManager = AppWidgetManager.getInstance(appContext)
            val componentName = ComponentName(appContext, PaisaWidgetProvider::class.java)
            val widgetIds = appWidgetManager.getAppWidgetIds(componentName)
            if (widgetIds.isEmpty()) return

            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val views = buildWidgetRemoteViews(appContext)
                widgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            }
        }

        fun isPinWidgetSupported(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported
            } else {
                false
            }
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val appWidgetManager = AppWidgetManager.getInstance(context)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
            val provider = ComponentName(context, PaisaWidgetProvider::class.java)
            return appWidgetManager.requestPinAppWidget(provider, null, null)
        }

        private suspend fun buildWidgetRemoteViews(context: Context): RemoteViews {
            val db = AppDatabase.getDatabase(context)
            val accounts = db.accountDao().getAllAccountsSnapshot()
            val allTx = db.transactionDao().getAllTransactionsSnapshot()

            val todayStartCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val todayStart = todayStartCal.timeInMillis
            val todayEnd = todayStart + 86_400_000L - 1L

            val todayExpenses = allTx.filter {
                it.type == TransactionType.EXPENSE.name && it.timestamp in todayStart..todayEnd
            }
            val todaySpendTotal = todayExpenses.sumOf { it.amount }
            val todayCount = todayExpenses.size

            // Compute Net Worth identically to PaisaViewModel
            val totalNetWorth = accounts.sumOf { account ->
                var balance = account.initialBalance
                for (tx in allTx) {
                    if (tx.accountId == account.id) {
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
                    if (tx.toAccountId == account.id && tx.type == TransactionType.TRANSFER.name) {
                        balance += tx.amount
                    }
                }
                balance
            }

            val isLocked = AppLockManager(context).config.value.isLockEnabled
            val settings = com.example.settings.PaisaPreferencesManager.getInstance(context).settings.value
            val cur = settings.currencySymbol
            val maskBalance = isLocked || settings.hideBalances

            val fmt = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
                maximumFractionDigits = 2
                minimumFractionDigits = 0
            }
            val dateLabel = "• ${SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date())}"

            val views = RemoteViews(context.packageName, R.layout.widget_paisa_quick)
            views.setTextViewText(R.id.widget_date_label, dateLabel)
            views.setTextViewText(R.id.widget_today_spend, "$cur ${fmt.format(todaySpendTotal)}")
            views.setTextViewText(
                R.id.widget_today_count,
                if (todayCount == 1) "1 entry today" else "$todayCount entries today"
            )

            if (maskBalance) {
                views.setTextViewText(R.id.widget_net_balance, "$cur •••••")
                views.setTextViewText(
                    R.id.widget_balance_subtitle,
                    if (isLocked) "App Lock active" else "Balance hidden"
                )
            } else {
                val netPrefix = if (totalNetWorth < 0) "-$cur " else "$cur "
                views.setTextViewText(
                    R.id.widget_net_balance,
                    "$netPrefix${fmt.format(kotlin.math.abs(totalNetWorth))}"
                )
                views.setTextViewText(
                    R.id.widget_balance_subtitle,
                    if (accounts.size == 1) "1 account" else "${accounts.size} accounts"
                )
            }

            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

            // Open main app when tapping header or metrics
            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            val openAppPi = PendingIntent.getActivity(context, 1001, openAppIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_header, openAppPi)
            views.setOnClickPendingIntent(R.id.widget_metrics_row, openAppPi)

            // Refresh widget manually
            val refreshIntent = Intent(context, PaisaWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPi = PendingIntent.getBroadcast(context, 1002, refreshIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

            // Quick-Add Expense directly from Home Screen
            val expenseIntent = Intent(context, QuickExpenseActivity::class.java).apply {
                putExtra(QuickExpenseActivity.EXTRA_TX_TYPE, TransactionType.EXPENSE.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            val expensePi = PendingIntent.getActivity(context, 1003, expenseIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_btn_add_expense, expensePi)

            // Quick-Add Income directly from Home Screen
            val incomeIntent = Intent(context, QuickExpenseActivity::class.java).apply {
                putExtra(QuickExpenseActivity.EXTRA_TX_TYPE, TransactionType.INCOME.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            val incomePi = PendingIntent.getActivity(context, 1004, incomeIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_btn_add_income, incomePi)

            // Quick-Add Money Gave to Person directly from Home Screen
            val gaveIntent = Intent(context, QuickExpenseActivity::class.java).apply {
                putExtra(QuickExpenseActivity.EXTRA_TX_TYPE, TransactionType.LENT.name)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            val gavePi = PendingIntent.getActivity(context, 1005, gaveIntent, flags)
            views.setOnClickPendingIntent(R.id.widget_btn_add_gave, gavePi)

            return views
        }
    }
}

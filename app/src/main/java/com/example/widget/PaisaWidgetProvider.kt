package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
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
                val snapshot = loadWidgetSnapshot(context)
                appWidgetIds.forEach { widgetId ->
                    val options = appWidgetManager.getAppWidgetOptions(widgetId)
                    val views = buildResponsiveRemoteViews(context, snapshot, options)
                    appWidgetManager.updateAppWidget(widgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val snapshot = loadWidgetSnapshot(context)
                val views = buildResponsiveRemoteViews(context, snapshot, newOptions)
                appWidgetManager.updateAppWidget(appWidgetId, views)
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

    private data class WidgetSnapshot(
        val dateLabel: String,
        val spendText: String,
        val spendSubtitle: String,
        val balanceText: String,
        val balanceSubtitle: String,
        val isNetNegative: Boolean
    )

    private enum class WidgetTier(val layoutRes: Int, val baseAmountSp: Float) {
        COMPACT(R.layout.widget_paisa_compact, 14f),
        STANDARD(R.layout.widget_paisa_quick, 16f),
        EXPANDED(R.layout.widget_paisa_expanded, 20f)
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
                val snapshot = loadWidgetSnapshot(appContext)
                widgetIds.forEach { widgetId ->
                    val options = appWidgetManager.getAppWidgetOptions(widgetId)
                    val views = buildResponsiveRemoteViews(appContext, snapshot, options)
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

        private suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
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
            val spendText = "$cur ${fmt.format(todaySpendTotal)}"
            val spendSubtitle = if (todayCount == 1) "1 entry today" else "$todayCount entries today"

            val balanceText: String
            val balanceSubtitle: String
            val isNegative: Boolean
            if (maskBalance) {
                balanceText = "$cur •••••"
                balanceSubtitle = if (isLocked) "App Lock active" else "Balance hidden"
                isNegative = false
            } else {
                val netPrefix = if (totalNetWorth < 0) "-$cur " else "$cur "
                balanceText = "$netPrefix${fmt.format(kotlin.math.abs(totalNetWorth))}"
                balanceSubtitle = if (accounts.size == 1) "1 account" else "${accounts.size} accounts"
                isNegative = totalNetWorth < 0
            }

            return WidgetSnapshot(
                dateLabel = dateLabel,
                spendText = spendText,
                spendSubtitle = spendSubtitle,
                balanceText = balanceText,
                balanceSubtitle = balanceSubtitle,
                isNetNegative = isNegative
            )
        }

        private fun buildResponsiveRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            options: Bundle?
        ): RemoteViews {
            // Android 12+ (API 31+): Provide exact multi-size mapping so the launcher smoothly
            // adapts layouts in real time during live resize dragging with zero text clipping.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val sizeMap = mapOf(
                    SizeF(160f, 90f) to buildTierRemoteViews(
                        context = context,
                        snapshot = snapshot,
                        tier = WidgetTier.COMPACT,
                        isNarrow = true
                    ),
                    SizeF(235f, 90f) to buildTierRemoteViews(
                        context = context,
                        snapshot = snapshot,
                        tier = WidgetTier.COMPACT,
                        isNarrow = false
                    ),
                    SizeF(160f, 160f) to buildTierRemoteViews(
                        context = context,
                        snapshot = snapshot,
                        tier = WidgetTier.STANDARD,
                        isNarrow = true
                    ),
                    SizeF(235f, 160f) to buildTierRemoteViews(
                        context = context,
                        snapshot = snapshot,
                        tier = WidgetTier.STANDARD,
                        isNarrow = false
                    ),
                    SizeF(235f, 220f) to buildTierRemoteViews(
                        context = context,
                        snapshot = snapshot,
                        tier = WidgetTier.EXPANDED,
                        isNarrow = false
                    )
                )
                return RemoteViews(sizeMap)
            }

            // API 24–30 fallback: pick exact layout based on current widget dimensions
            val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) ?: 250
            val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160) ?: 160

            val isNarrow = minWidth < 235
            val tier = when {
                minHeight < 160 -> WidgetTier.COMPACT
                minHeight >= 220 && !isNarrow -> WidgetTier.EXPANDED
                else -> WidgetTier.STANDARD
            }
            return buildTierRemoteViews(context, snapshot, tier, isNarrow)
        }

        private fun buildTierRemoteViews(
            context: Context,
            snapshot: WidgetSnapshot,
            tier: WidgetTier,
            isNarrow: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, tier.layoutRes)

            views.setTextViewText(R.id.widget_date_label, snapshot.dateLabel)
            views.setTextViewText(
                R.id.widget_spend_title,
                if (isNarrow) "TODAY" else "TODAY'S SPEND"
            )
            views.setTextViewText(
                R.id.widget_balance_title,
                if (isNarrow) "BALANCE" else "NET BALANCE"
            )

            views.setTextViewText(R.id.widget_today_spend, snapshot.spendText)
            views.setTextViewText(R.id.widget_today_count, snapshot.spendSubtitle)
            views.setTextViewText(R.id.widget_net_balance, snapshot.balanceText)
            views.setTextViewText(R.id.widget_balance_subtitle, snapshot.balanceSubtitle)

            // Match app semantic coloring for negative net balance
            views.setTextColor(
                R.id.widget_net_balance,
                if (snapshot.isNetNegative) Color.parseColor("#FF8A80") else Color.WHITE
            )

            // Dynamically scale amount font sizes for long rupee figures or narrow widgets
            val spendSizeSp = computeAmountTextSizeSp(
                text = snapshot.spendText,
                baseSp = tier.baseAmountSp,
                isNarrow = isNarrow
            )
            val balanceSizeSp = computeAmountTextSizeSp(
                text = snapshot.balanceText,
                baseSp = tier.baseAmountSp,
                isNarrow = isNarrow
            )
            views.setTextViewTextSize(R.id.widget_today_spend, TypedValue.COMPLEX_UNIT_SP, spendSizeSp)
            views.setTextViewTextSize(R.id.widget_net_balance, TypedValue.COMPLEX_UNIT_SP, balanceSizeSp)

            // Adapt quick-action labels cleanly on narrow widgets so text never clips horizontally
            if (isNarrow) {
                views.setTextViewText(R.id.widget_btn_add_expense, "+ Exp")
                views.setTextViewText(R.id.widget_btn_add_income, "+ Inc")
                views.setTextViewText(R.id.widget_btn_add_gave, "+ Gave")
            } else {
                views.setTextViewText(
                    R.id.widget_btn_add_expense,
                    context.getString(R.string.widget_action_expense)
                )
                views.setTextViewText(
                    R.id.widget_btn_add_income,
                    context.getString(R.string.widget_action_income)
                )
                views.setTextViewText(
                    R.id.widget_btn_add_gave,
                    context.getString(R.string.widget_action_gave)
                )
            }

            bindWidgetIntents(context, views)
            return views
        }

        private fun computeAmountTextSizeSp(
            text: String,
            baseSp: Float,
            isNarrow: Boolean
        ): Float {
            val narrowPenalty = if (isNarrow) 1.5f else 0f
            val lengthPenalty = when {
                text.length >= 13 -> 3.5f
                text.length >= 10 -> 2.0f
                text.length >= 8 -> 1.0f
                else -> 0f
            }
            return (baseSp - narrowPenalty - lengthPenalty).coerceAtLeast(11.5f)
        }

        private fun bindWidgetIntents(context: Context, views: RemoteViews) {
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
        }
    }
}

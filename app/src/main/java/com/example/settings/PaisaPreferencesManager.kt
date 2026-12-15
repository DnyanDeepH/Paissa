package com.example.settings

import android.content.Context
import com.example.data.model.CategoryItem
import com.example.data.model.DefaultCategories
import com.example.data.model.TransactionType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

data class PaisaSettings(
    val defaultAccountId: Long? = null,
    val hideBalances: Boolean = false,
    val autoLockDelaySeconds: Int = 10,
    val dailyReminderEnabled: Boolean = false,
    val dailyReminderHour: Int = 21,
    val dailyReminderMinute: Int = 0,
    val pdfAccountHolderName: String = "",
    val currencySymbol: String = "₹",
    val pdfDateFormat: String = "dd MMM yyyy",
    val customExpenseCategories: List<String> = emptyList(),
    val customIncomeCategories: List<String> = emptyList(),
    val hiddenExpenseCategories: Set<String> = emptySet(),
    val hiddenIncomeCategories: Set<String> = emptySet(),
    val renamedExpenseCategories: Map<String, String> = emptyMap(),
    val renamedIncomeCategories: Map<String, String> = emptyMap(),
    val hapticFeedbackEnabled: Boolean = true,
    val historyRetentionDays: Int = 0,
    val monthlyBackupReminderEnabled: Boolean = false,
    val lastBackupTimestampMillis: Long = 0L
) {
    fun getActiveCategories(type: TransactionType): List<CategoryItem> {
        val defaults = if (type == TransactionType.INCOME) {
            DefaultCategories.incomeCategories
        } else {
            DefaultCategories.expenseCategories
        }
        val hidden = if (type == TransactionType.INCOME) hiddenIncomeCategories else hiddenExpenseCategories
        val renamed = if (type == TransactionType.INCOME) renamedIncomeCategories else renamedExpenseCategories
        val custom = if (type == TransactionType.INCOME) customIncomeCategories else customExpenseCategories

        val result = mutableListOf<CategoryItem>()
        defaults.forEach { item ->
            if (!hidden.contains(item.name)) {
                val displayName = renamed[item.name]?.takeIf { it.isNotBlank() } ?: item.name
                result.add(item.copy(name = displayName))
            }
        }
        custom.forEach { name ->
            if (name.isNotBlank() && !hidden.contains(name) && result.none { it.name.equals(name, ignoreCase = true) }) {
                result.add(DefaultCategories.getCategory(name, type))
            }
        }
        // Always guarantee at least 1 category so pickers never become empty
        return result.ifEmpty { listOf(defaults.last()) }
    }

    fun getAllManagedCategories(type: TransactionType): List<ManagedCategoryRow> {
        val defaults = if (type == TransactionType.INCOME) {
            DefaultCategories.incomeCategories
        } else {
            DefaultCategories.expenseCategories
        }
        val hidden = if (type == TransactionType.INCOME) hiddenIncomeCategories else hiddenExpenseCategories
        val renamed = if (type == TransactionType.INCOME) renamedIncomeCategories else renamedExpenseCategories
        val custom = if (type == TransactionType.INCOME) customIncomeCategories else customExpenseCategories

        val list = mutableListOf<ManagedCategoryRow>()
        defaults.forEach { item ->
            val currentName = renamed[item.name]?.takeIf { it.isNotBlank() } ?: item.name
            list.add(
                ManagedCategoryRow(
                    key = item.name,
                    displayName = currentName,
                    isCustom = false,
                    isHidden = hidden.contains(item.name),
                    categoryItem = item.copy(name = currentName)
                )
            )
        }
        custom.forEach { name ->
            if (name.isNotBlank()) {
                list.add(
                    ManagedCategoryRow(
                        key = name,
                        displayName = name,
                        isCustom = true,
                        isHidden = hidden.contains(name),
                        categoryItem = DefaultCategories.getCategory(name, type)
                    )
                )
            }
        }
        return list
    }
}

data class ManagedCategoryRow(
    val key: String,
    val displayName: String,
    val isCustom: Boolean,
    val isHidden: Boolean,
    val categoryItem: CategoryItem
)

class PaisaPreferencesManager private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
    private val stateLock = Any()
    @Volatile
    private var hasLoadedInitial = false

    private val _settings = MutableStateFlow(PaisaSettings())
    val settings: StateFlow<PaisaSettings> = _settings.asStateFlow()

    init {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            synchronized(stateLock) {
                if (!hasLoadedInitial) {
                    _settings.value = readSettings()
                    hasLoadedInitial = true
                }
            }
        }
    }

    /**
     * Ensures settings are loaded from SharedPreferences (intended for background IO callers).
     */
    fun getSettingsBlocking(): PaisaSettings {
        if (hasLoadedInitial) return _settings.value
        return synchronized(stateLock) {
            if (!hasLoadedInitial) {
                _settings.value = readSettings()
                hasLoadedInitial = true
            }
            _settings.value
        }
    }

    fun refresh() {
        synchronized(stateLock) {
            _settings.value = readSettings()
            hasLoadedInitial = true
        }
    }

    private fun readSettings(): PaisaSettings {
        val defAcc = prefs.getLong(KEY_DEFAULT_ACCOUNT_ID, -1L).takeIf { it > 0L }
        return PaisaSettings(
            defaultAccountId = defAcc,
            hideBalances = prefs.getBoolean(KEY_HIDE_BALANCES, false),
            autoLockDelaySeconds = prefs.getInt(KEY_AUTO_LOCK_DELAY, 10),
            dailyReminderEnabled = prefs.getBoolean(KEY_REMINDER_ENABLED, false),
            dailyReminderHour = prefs.getInt(KEY_REMINDER_HOUR, 21),
            dailyReminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0),
            pdfAccountHolderName = prefs.getString(KEY_PDF_HOLDER_NAME, "") ?: "",
            currencySymbol = prefs.getString(KEY_CURRENCY_SYMBOL, "₹") ?: "₹",
            pdfDateFormat = prefs.getString(KEY_PDF_DATE_FORMAT, "dd MMM yyyy") ?: "dd MMM yyyy",
            customExpenseCategories = readStringList(KEY_CUSTOM_EXPENSE_CATS),
            customIncomeCategories = readStringList(KEY_CUSTOM_INCOME_CATS),
            hiddenExpenseCategories = readStringList(KEY_HIDDEN_EXPENSE_CATS).toSet(),
            hiddenIncomeCategories = readStringList(KEY_HIDDEN_INCOME_CATS).toSet(),
            renamedExpenseCategories = readStringMap(KEY_RENAMED_EXPENSE_CATS),
            renamedIncomeCategories = readStringMap(KEY_RENAMED_INCOME_CATS),
            hapticFeedbackEnabled = prefs.getBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, true),
            historyRetentionDays = prefs.getInt(KEY_HISTORY_RETENTION_DAYS, 0),
            monthlyBackupReminderEnabled = prefs.getBoolean(KEY_MONTHLY_BACKUP_REMINDER_ENABLED, false),
            lastBackupTimestampMillis = prefs.getLong(KEY_LAST_BACKUP_TIMESTAMP, 0L)
        )
    }

    private inline fun mutatePrefs(block: () -> Unit) {
        synchronized(stateLock) {
            block()
            hasLoadedInitial = true
            _settings.value = readSettings()
        }
    }

    fun setDefaultAccountId(accountId: Long?) = mutatePrefs {
        prefs.edit().putLong(KEY_DEFAULT_ACCOUNT_ID, accountId ?: -1L).apply()
    }

    fun setHideBalances(hide: Boolean) = mutatePrefs {
        prefs.edit().putBoolean(KEY_HIDE_BALANCES, hide).apply()
    }

    fun setAutoLockDelaySeconds(seconds: Int) = mutatePrefs {
        prefs.edit().putInt(KEY_AUTO_LOCK_DELAY, seconds).apply()
    }

    fun setDailyReminder(enabled: Boolean, hour: Int = _settings.value.dailyReminderHour, minute: Int = _settings.value.dailyReminderMinute) = mutatePrefs {
        prefs.edit()
            .putBoolean(KEY_REMINDER_ENABLED, enabled)
            .putInt(KEY_REMINDER_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_REMINDER_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    fun setPdfDefaults(holderName: String, currencySymbol: String, dateFormat: String) = mutatePrefs {
        prefs.edit()
            .putString(KEY_PDF_HOLDER_NAME, holderName.trim())
            .putString(KEY_CURRENCY_SYMBOL, currencySymbol.ifBlank { "₹" })
            .putString(KEY_PDF_DATE_FORMAT, dateFormat.ifBlank { "dd MMM yyyy" })
            .apply()
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) = mutatePrefs {
        prefs.edit().putBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, enabled).apply()
    }

    fun setHistoryRetentionDays(days: Int) = mutatePrefs {
        val validDays = if (days in listOf(0, 30, 90)) days else 0
        prefs.edit().putInt(KEY_HISTORY_RETENTION_DAYS, validDays).apply()
    }

    fun setMonthlyBackupReminder(enabled: Boolean) = mutatePrefs {
        prefs.edit().putBoolean(KEY_MONTHLY_BACKUP_REMINDER_ENABLED, enabled).apply()
    }

    fun recordLastBackupTimestamp(timestampMillis: Long = System.currentTimeMillis()) = mutatePrefs {
        prefs.edit().putLong(KEY_LAST_BACKUP_TIMESTAMP, timestampMillis).apply()
    }

    fun addCustomCategory(name: String, type: TransactionType): Boolean {
        val clean = name.trim()
        if (clean.isBlank()) return false
        return synchronized(stateLock) {
            val current = getSettingsBlocking()
            val existingAll = current.getAllManagedCategories(type)
            if (existingAll.any { it.displayName.equals(clean, ignoreCase = true) || it.key.equals(clean, ignoreCase = true) }) {
                return@synchronized false
            }
            val key = if (type == TransactionType.INCOME) KEY_CUSTOM_INCOME_CATS else KEY_CUSTOM_EXPENSE_CATS
            val updated = readStringList(key) + clean
            writeStringList(key, updated)
            hasLoadedInitial = true
            _settings.value = readSettings()
            true
        }
    }

    fun renameCategory(originalKey: String, newName: String, isCustom: Boolean, type: TransactionType): String? {
        val clean = newName.trim()
        if (clean.isBlank()) return null
        return synchronized(stateLock) {
            val current = getSettingsBlocking()
            val previousDisplayName = current.getAllManagedCategories(type)
                .firstOrNull { it.key == originalKey }?.displayName ?: originalKey

            if (isCustom) {
                val listKey = if (type == TransactionType.INCOME) KEY_CUSTOM_INCOME_CATS else KEY_CUSTOM_EXPENSE_CATS
                val hiddenKey = if (type == TransactionType.INCOME) KEY_HIDDEN_INCOME_CATS else KEY_HIDDEN_EXPENSE_CATS
                val list = readStringList(listKey).map { if (it == originalKey) clean else it }
                writeStringList(listKey, list)
                val hidden = readStringList(hiddenKey).map { if (it == originalKey) clean else it }
                writeStringList(hiddenKey, hidden)
            } else {
                val mapKey = if (type == TransactionType.INCOME) KEY_RENAMED_INCOME_CATS else KEY_RENAMED_EXPENSE_CATS
                val map = readStringMap(mapKey).toMutableMap()
                if (clean == originalKey) {
                    map.remove(originalKey)
                } else {
                    map[originalKey] = clean
                }
                writeStringMap(mapKey, map)
            }
            hasLoadedInitial = true
            _settings.value = readSettings()
            previousDisplayName
        }
    }

    fun toggleCategoryHidden(key: String, type: TransactionType) {
        synchronized(stateLock) {
            val current = getSettingsBlocking()
            val hiddenKey = if (type == TransactionType.INCOME) KEY_HIDDEN_INCOME_CATS else KEY_HIDDEN_EXPENSE_CATS
            val set = readStringList(hiddenKey).toMutableSet()
            if (set.contains(key)) {
                set.remove(key)
            } else {
                // Keep at least one visible category
                val activeCount = current.getActiveCategories(type).size
                if (activeCount <= 1) return
                set.add(key)
            }
            writeStringList(hiddenKey, set.toList())
            hasLoadedInitial = true
            _settings.value = readSettings()
        }
    }

    fun deleteCustomCategory(name: String, type: TransactionType) = mutatePrefs {
        val listKey = if (type == TransactionType.INCOME) KEY_CUSTOM_INCOME_CATS else KEY_CUSTOM_EXPENSE_CATS
        val hiddenKey = if (type == TransactionType.INCOME) KEY_HIDDEN_INCOME_CATS else KEY_HIDDEN_EXPENSE_CATS
        writeStringList(listKey, readStringList(listKey).filterNot { it == name })
        writeStringList(hiddenKey, readStringList(hiddenKey).filterNot { it == name })
    }

    fun toBackupJson(): JSONObject {
        val s = getSettingsBlocking()
        return JSONObject().apply {
            put("defaultAccountId", s.defaultAccountId ?: -1L)
            put("hideBalances", s.hideBalances)
            put("autoLockDelaySeconds", s.autoLockDelaySeconds)
            put("dailyReminderEnabled", s.dailyReminderEnabled)
            put("dailyReminderHour", s.dailyReminderHour)
            put("dailyReminderMinute", s.dailyReminderMinute)
            put("pdfAccountHolderName", s.pdfAccountHolderName)
            put("currencySymbol", s.currencySymbol)
            put("pdfDateFormat", s.pdfDateFormat)
            put("customExpenseCategories", JSONArray(s.customExpenseCategories))
            put("customIncomeCategories", JSONArray(s.customIncomeCategories))
            put("hiddenExpenseCategories", JSONArray(s.hiddenExpenseCategories.toList()))
            put("hiddenIncomeCategories", JSONArray(s.hiddenIncomeCategories.toList()))
            put("renamedExpenseCategories", JSONObject(s.renamedExpenseCategories))
            put("renamedIncomeCategories", JSONObject(s.renamedIncomeCategories))
            put("hapticFeedbackEnabled", s.hapticFeedbackEnabled)
            put("historyRetentionDays", s.historyRetentionDays)
            put("monthlyBackupReminderEnabled", s.monthlyBackupReminderEnabled)
        }
    }

    fun restoreFromBackupJson(json: JSONObject) = mutatePrefs {
        val editor = prefs.edit()
        if (json.has("defaultAccountId")) editor.putLong(KEY_DEFAULT_ACCOUNT_ID, json.optLong("defaultAccountId", -1L))
        if (json.has("hideBalances")) editor.putBoolean(KEY_HIDE_BALANCES, json.optBoolean("hideBalances", false))
        if (json.has("autoLockDelaySeconds")) editor.putInt(KEY_AUTO_LOCK_DELAY, json.optInt("autoLockDelaySeconds", 10))
        if (json.has("dailyReminderEnabled")) editor.putBoolean(KEY_REMINDER_ENABLED, json.optBoolean("dailyReminderEnabled", false))
        if (json.has("dailyReminderHour")) editor.putInt(KEY_REMINDER_HOUR, json.optInt("dailyReminderHour", 21))
        if (json.has("dailyReminderMinute")) editor.putInt(KEY_REMINDER_MINUTE, json.optInt("dailyReminderMinute", 0))
        if (json.has("pdfAccountHolderName")) editor.putString(KEY_PDF_HOLDER_NAME, json.optString("pdfAccountHolderName", ""))
        if (json.has("currencySymbol")) editor.putString(KEY_CURRENCY_SYMBOL, json.optString("currencySymbol", "₹"))
        if (json.has("pdfDateFormat")) editor.putString(KEY_PDF_DATE_FORMAT, json.optString("pdfDateFormat", "dd MMM yyyy"))
        if (json.has("hapticFeedbackEnabled")) editor.putBoolean(KEY_HAPTIC_FEEDBACK_ENABLED, json.optBoolean("hapticFeedbackEnabled", true))
        if (json.has("historyRetentionDays")) editor.putInt(KEY_HISTORY_RETENTION_DAYS, json.optInt("historyRetentionDays", 0))
        if (json.has("monthlyBackupReminderEnabled")) editor.putBoolean(KEY_MONTHLY_BACKUP_REMINDER_ENABLED, json.optBoolean("monthlyBackupReminderEnabled", false))
        editor.apply()

        json.optJSONArray("customExpenseCategories")?.let { writeStringList(KEY_CUSTOM_EXPENSE_CATS, jsonArrayToList(it)) }
        json.optJSONArray("customIncomeCategories")?.let { writeStringList(KEY_CUSTOM_INCOME_CATS, jsonArrayToList(it)) }
        json.optJSONArray("hiddenExpenseCategories")?.let { writeStringList(KEY_HIDDEN_EXPENSE_CATS, jsonArrayToList(it)) }
        json.optJSONArray("hiddenIncomeCategories")?.let { writeStringList(KEY_HIDDEN_INCOME_CATS, jsonArrayToList(it)) }
        json.optJSONObject("renamedExpenseCategories")?.let { writeStringMap(KEY_RENAMED_EXPENSE_CATS, jsonObjectToMap(it)) }
        json.optJSONObject("renamedIncomeCategories")?.let { writeStringMap(KEY_RENAMED_INCOME_CATS, jsonObjectToMap(it)) }
    }

    private fun readStringList(key: String): List<String> {
        val raw = prefs.getString(key, null) ?: return emptyList()
        return try {
            jsonArrayToList(JSONArray(raw))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeStringList(key: String, list: List<String>) {
        prefs.edit().putString(key, JSONArray(list).toString()).apply()
    }

    private fun readStringMap(key: String): Map<String, String> {
        val raw = prefs.getString(key, null) ?: return emptyMap()
        return try {
            jsonObjectToMap(JSONObject(raw))
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun writeStringMap(key: String, map: Map<String, String>) {
        prefs.edit().putString(key, JSONObject(map).toString()).apply()
    }

    private fun jsonArrayToList(arr: JSONArray): List<String> {
        return List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
    }

    private fun jsonObjectToMap(obj: JSONObject): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k)
            if (k.isNotBlank() && v.isNotBlank()) map[k] = v
        }
        return map
    }

    companion object {
        private const val PREFS_NAME = "paisa_app_settings"
        private const val KEY_DEFAULT_ACCOUNT_ID = "default_account_id"
        private const val KEY_HIDE_BALANCES = "hide_balances"
        private const val KEY_AUTO_LOCK_DELAY = "auto_lock_delay_seconds"
        private const val KEY_REMINDER_ENABLED = "daily_reminder_enabled"
        private const val KEY_REMINDER_HOUR = "daily_reminder_hour"
        private const val KEY_REMINDER_MINUTE = "daily_reminder_minute"
        private const val KEY_PDF_HOLDER_NAME = "pdf_account_holder_name"
        private const val KEY_CURRENCY_SYMBOL = "currency_symbol"
        private const val KEY_PDF_DATE_FORMAT = "pdf_date_format"
        private const val KEY_CUSTOM_EXPENSE_CATS = "custom_expense_categories"
        private const val KEY_CUSTOM_INCOME_CATS = "custom_income_categories"
        private const val KEY_HIDDEN_EXPENSE_CATS = "hidden_expense_categories"
        private const val KEY_HIDDEN_INCOME_CATS = "hidden_income_categories"
        private const val KEY_RENAMED_EXPENSE_CATS = "renamed_expense_categories"
        private const val KEY_RENAMED_INCOME_CATS = "renamed_income_categories"
        private const val KEY_HAPTIC_FEEDBACK_ENABLED = "haptic_feedback_enabled"
        private const val KEY_HISTORY_RETENTION_DAYS = "history_retention_days"
        private const val KEY_MONTHLY_BACKUP_REMINDER_ENABLED = "monthly_backup_reminder_enabled"
        private const val KEY_LAST_BACKUP_TIMESTAMP = "last_backup_timestamp_millis"

        @Volatile
        private var INSTANCE: PaisaPreferencesManager? = null

        fun getInstance(context: Context): PaisaPreferencesManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: PaisaPreferencesManager(context).also { INSTANCE = it }
            }
        }

        val SUPPORTED_CURRENCIES = listOf(
            "₹" to "INR (₹)",
            "$" to "USD ($)",
            "€" to "EUR (€)",
            "£" to "GBP (£)",
            "AED" to "AED"
        )

        val SUPPORTED_DATE_FORMATS = listOf(
            "dd MMM yyyy" to "08 Dec 2026",
            "dd/MM/yyyy" to "08/12/2026",
            "MM/dd/yyyy" to "12/08/2026",
            "yyyy-MM-dd" to "2026-12-08"
        )

        val AUTO_LOCK_OPTIONS = listOf(
            0 to "Immediately",
            10 to "10 sec",
            60 to "1 min",
            300 to "5 min"
        )

        val HISTORY_RETENTION_OPTIONS = listOf(
            0 to "Keep Forever",
            30 to "30 Days",
            90 to "90 Days"
        )
    }
}

package com.example.util

import android.content.Context
import android.net.Uri
import com.example.data.local.entity.AccountEntity
import com.example.data.local.entity.RecurringEntryEntity
import com.example.data.local.entity.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.PaisaRepository
import com.example.settings.PaisaPreferencesManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupRestoreSummary(
    val accountCount: Int,
    val transactionCount: Int,
    val recurringCount: Int
)

object DataPortabilityManager {

    private const val BACKUP_SCHEMA_VERSION = 1

    fun suggestedJsonFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "Paisa_Backup_$stamp.json"
    }

    fun suggestedCsvFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "Paisa_Ledger_$stamp.csv"
    }

    suspend fun exportBackupJson(
        context: Context,
        uri: Uri,
        repository: PaisaRepository,
        preferencesManager: PaisaPreferencesManager
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        try {
            val accounts = repository.getAllAccountsSnapshot()
            val transactions = repository.getAllTransactionsSnapshot()
            val recurring = repository.getAllRecurringEntriesSnapshot()

            val expenseCategoriesInLedger = buildList {
                transactions.forEach { if (it.type == TransactionType.EXPENSE.name && it.category.isNotBlank()) add(it.category.trim()) }
                recurring.forEach { if (it.type == TransactionType.EXPENSE.name && it.category.isNotBlank()) add(it.category.trim()) }
            }
            val incomeCategoriesInLedger = buildList {
                transactions.forEach { if (it.type == TransactionType.INCOME.name && it.category.isNotBlank()) add(it.category.trim()) }
                recurring.forEach { if (it.type == TransactionType.INCOME.name && it.category.isNotBlank()) add(it.category.trim()) }
            }

            val settingsJson = preferencesManager.toBackupJson(
                extraExpenseCategories = expenseCategoriesInLedger,
                extraIncomeCategories = incomeCategoriesInLedger
            )

            val root = JSONObject().apply {
                put("app", "Paisa")
                put("schemaVersion", BACKUP_SCHEMA_VERSION)
                put("exportedAt", System.currentTimeMillis())

                put("accounts", JSONArray().apply {
                    accounts.forEach { acc ->
                        put(JSONObject().apply {
                            put("id", acc.id)
                            put("name", acc.name)
                            put("type", acc.type)
                            put("initialBalance", acc.initialBalance)
                            put("colorHex", acc.colorHex)
                        })
                    }
                })

                put("transactions", JSONArray().apply {
                    transactions.forEach { tx ->
                        put(JSONObject().apply {
                            put("id", tx.id)
                            put("accountId", tx.accountId)
                            if (tx.toAccountId != null) put("toAccountId", tx.toAccountId)
                            put("amount", tx.amount)
                            put("type", tx.type)
                            put("category", tx.category.trim())
                            put("note", tx.note)
                            put("timestamp", tx.timestamp)
                            if (tx.personName != null) put("personName", tx.personName)
                            put("isSettled", tx.isSettled)
                        })
                    }
                })

                put("recurringEntries", JSONArray().apply {
                    recurring.forEach { rec ->
                        put(JSONObject().apply {
                            put("id", rec.id)
                            put("title", rec.title)
                            put("amount", rec.amount)
                            put("type", rec.type)
                            put("category", rec.category.trim())
                            put("accountId", rec.accountId)
                            put("dayOfMonth", rec.dayOfMonth)
                            put("note", rec.note)
                            put("isActive", rec.isActive)
                            if (rec.lastLoggedMonth != null) put("lastLoggedMonth", rec.lastLoggedMonth)
                        })
                    }
                })

                put("settings", settingsJson)
                put("categories", JSONObject().apply {
                    put("customExpenseCategories", settingsJson.optJSONArray("customExpenseCategories") ?: JSONArray())
                    put("customIncomeCategories", settingsJson.optJSONArray("customIncomeCategories") ?: JSONArray())
                    put("hiddenExpenseCategories", settingsJson.optJSONArray("hiddenExpenseCategories") ?: JSONArray())
                    put("hiddenIncomeCategories", settingsJson.optJSONArray("hiddenIncomeCategories") ?: JSONArray())
                    put("renamedExpenseCategories", settingsJson.optJSONObject("renamedExpenseCategories") ?: JSONObject())
                    put("renamedIncomeCategories", settingsJson.optJSONObject("renamedIncomeCategories") ?: JSONObject())
                    put("customExpenseCategoryStyles", settingsJson.optJSONObject("customExpenseCategoryStyles") ?: JSONObject())
                    put("customIncomeCategoryStyles", settingsJson.optJSONObject("customIncomeCategoryStyles") ?: JSONObject())
                })
            }

            val outputStream = try {
                context.contentResolver.openOutputStream(uri, "wt")
            } catch (_: Exception) {
                null
            } ?: context.contentResolver.openOutputStream(uri)
                ?: return@withContext Result.failure(IllegalStateException("Unable to open destination file"))

            outputStream.use { out ->
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.write(root.toString(2))
                }
            }

            Result.success(
                BackupRestoreSummary(
                    accountCount = accounts.size,
                    transactionCount = transactions.size,
                    recurringCount = recurring.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importBackupJson(
        context: Context,
        uri: Uri,
        repository: PaisaRepository,
        preferencesManager: PaisaPreferencesManager
    ): Result<BackupRestoreSummary> = withContext(Dispatchers.IO) {
        try {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file"))

            val root = JSONObject(content)
            if (!root.has("accounts") && !root.has("transactions")) {
                return@withContext Result.failure(IllegalArgumentException("Not a valid Paisa backup file"))
            }

            val accounts = mutableListOf<AccountEntity>()
            val accountsArr = root.optJSONArray("accounts")
            if (accountsArr != null) {
                for (i in 0 until accountsArr.length()) {
                    val obj = accountsArr.optJSONObject(i) ?: continue
                    accounts.add(
                        AccountEntity(
                            id = obj.optLong("id", 0L),
                            name = obj.optString("name", "Account"),
                            type = obj.optString("type", "BANK"),
                            initialBalance = obj.optDouble("initialBalance", 0.0),
                            colorHex = obj.optLong("colorHex", 0xFF006D40)
                        )
                    )
                }
            }

            val transactions = mutableListOf<TransactionEntity>()
            val txArr = root.optJSONArray("transactions")
            if (txArr != null) {
                for (i in 0 until txArr.length()) {
                    val obj = txArr.optJSONObject(i) ?: continue
                    val toAcc = if (obj.has("toAccountId") && !obj.isNull("toAccountId")) {
                        obj.optLong("toAccountId")
                    } else null
                    val person = if (obj.has("personName") && !obj.isNull("personName")) {
                        obj.optString("personName").takeIf { it.isNotBlank() }
                    } else null
                    val rawType = obj.optString("type", TransactionType.EXPENSE.name).trim()
                    val parsedType = TransactionType.fromString(rawType.ifBlank { TransactionType.EXPENSE.name }).name
                    val fallbackCategory = when (parsedType) {
                        TransactionType.INCOME.name -> "Other Income"
                        TransactionType.LENT.name -> "Gave to Person"
                        TransactionType.TRANSFER.name -> "Transfer"
                        else -> "Other Expense"
                    }
                    val parsedCategory = parseCategoryName(obj, fallbackCategory)
                    transactions.add(
                        TransactionEntity(
                            id = obj.optLong("id", 0L),
                            accountId = obj.optLong("accountId", 1L),
                            toAccountId = toAcc,
                            amount = obj.optDouble("amount", 0.0),
                            type = parsedType,
                            category = parsedCategory,
                            note = obj.optString("note", ""),
                            timestamp = obj.optLong("timestamp", System.currentTimeMillis()),
                            personName = person,
                            isSettled = obj.optBoolean("isSettled", false)
                        )
                    )
                }
            }

            val recurring = mutableListOf<RecurringEntryEntity>()
            val recArr = root.optJSONArray("recurringEntries")
            if (recArr != null) {
                for (i in 0 until recArr.length()) {
                    val obj = recArr.optJSONObject(i) ?: continue
                    val lastLogged = if (obj.has("lastLoggedMonth") && !obj.isNull("lastLoggedMonth")) {
                        obj.optString("lastLoggedMonth").takeIf { it.isNotBlank() }
                    } else null
                    val rawType = obj.optString("type", TransactionType.EXPENSE.name).trim()
                    val parsedType = TransactionType.fromString(rawType.ifBlank { TransactionType.EXPENSE.name }).name
                    val fallbackCategory = if (parsedType == TransactionType.INCOME.name) {
                        "Other Income"
                    } else {
                        "Bills & Utilities"
                    }
                    recurring.add(
                        RecurringEntryEntity(
                            id = obj.optLong("id", 0L),
                            title = obj.optString("title", "Recurring"),
                            amount = obj.optDouble("amount", 0.0),
                            type = parsedType,
                            category = parseCategoryName(obj, fallbackCategory),
                            accountId = obj.optLong("accountId", 1L),
                            dayOfMonth = obj.optInt("dayOfMonth", 1).coerceIn(1, 28),
                            note = obj.optString("note", ""),
                            isActive = obj.optBoolean("isActive", true),
                            lastLoggedMonth = lastLogged
                        )
                    )
                }
            }

            val restoredExpenseCategories = buildList {
                transactions.forEach { if (it.type == TransactionType.EXPENSE.name) add(it.category) }
                recurring.forEach { if (it.type == TransactionType.EXPENSE.name) add(it.category) }
            }
            val restoredIncomeCategories = buildList {
                transactions.forEach { if (it.type == TransactionType.INCOME.name) add(it.category) }
                recurring.forEach { if (it.type == TransactionType.INCOME.name) add(it.category) }
            }

            // Restore settings & custom categories atomically before emitting new Room rows
            preferencesManager.restoreFromBackupJson(
                json = root.optJSONObject("settings"),
                categoriesJson = root.optJSONObject("categories"),
                expenseCategoriesInLedger = restoredExpenseCategories,
                incomeCategoriesInLedger = restoredIncomeCategories
            )

            repository.replaceAllFromBackup(
                accounts = accounts,
                transactions = transactions,
                recurringEntries = recurring
            )

            Result.success(
                BackupRestoreSummary(
                    accountCount = accounts.size,
                    transactionCount = transactions.size,
                    recurringCount = recurring.size
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseCategoryName(obj: JSONObject, fallback: String): String {
        val direct = if (obj.has("category") && !obj.isNull("category")) {
            obj.optString("category", "").trim()
        } else ""
        if (direct.isNotBlank()) return direct

        val alt = if (obj.has("categoryName") && !obj.isNull("categoryName")) {
            obj.optString("categoryName", "").trim()
        } else ""
        if (alt.isNotBlank()) return alt

        return fallback
    }

    suspend fun exportCsv(
        context: Context,
        uri: Uri,
        repository: PaisaRepository,
        preferencesManager: PaisaPreferencesManager
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val settings = preferencesManager.settings.value
            val accounts = repository.getAllAccountsSnapshot().associateBy { it.id }
            val transactions = repository.getAllTransactionsSnapshot().sortedByDescending { it.timestamp }

            val datePattern = settings.pdfDateFormat.ifBlank { "dd MMM yyyy" }
            val dateFmt = try {
                SimpleDateFormat(datePattern, Locale.getDefault())
            } catch (_: Exception) {
                SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
            }
            val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())

            val sb = StringBuilder()
            // UTF-8 BOM so Microsoft Excel detects currency symbols (₹, €, £) cleanly
            sb.append('\uFEFF')
            sb.append("Date,Time,Type,Category,Person,Account,Amount,Currency,Status,Note\r\n")

            transactions.forEach { tx ->
                val date = Date(tx.timestamp)
                val accountName = accounts[tx.accountId]?.name ?: "Account"
                val displayType = when (tx.type) {
                    TransactionType.INCOME.name -> "Income"
                    TransactionType.LENT.name -> {
                        if (tx.category.equals("Got from Person", ignoreCase = true)) "Received" else "Gave"
                    }
                    TransactionType.TRANSFER.name -> "Transfer"
                    else -> "Expense"
                }
                val displayCategory = if (tx.type == TransactionType.LENT.name) {
                    tx.personName?.takeIf { it.isNotBlank() } ?: "Person"
                } else {
                    tx.category
                }
                val status = if (tx.type == TransactionType.LENT.name) {
                    if (tx.isSettled) "Settled" else "Pending"
                } else {
                    "Completed"
                }

                val row = listOf(
                    dateFmt.format(date),
                    timeFmt.format(date),
                    displayType,
                    displayCategory,
                    tx.personName.orEmpty(),
                    accountName,
                    String.format(Locale.US, "%.2f", tx.amount),
                    settings.currencySymbol,
                    status,
                    tx.note
                ).joinToString(",") { escapeCsv(it) }

                sb.append(row).append("\r\n")
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                OutputStreamWriter(out, Charsets.UTF_8).use { writer ->
                    writer.write(sb.toString())
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open destination file"))

            Result.success(transactions.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun escapeCsv(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        val needsQuotes = clean.contains(',') || clean.contains('"') || clean.startsWith(' ') || clean.endsWith(' ')
        return if (needsQuotes) {
            "\"${clean.replace("\"", "\"\"")}\""
        } else {
            clean
        }
    }
}

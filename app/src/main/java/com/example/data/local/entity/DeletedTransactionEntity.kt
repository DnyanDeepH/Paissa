package com.example.data.local.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Immutable
@Entity(
    tableName = "deleted_transactions",
    indices = [
        Index(value = ["deletedAt"])
    ]
)
data class DeletedTransactionEntity(
    @PrimaryKey(autoGenerate = true)
    val historyId: Long = 0,
    val originalTransactionId: Long = 0,
    val accountId: Long,
    val accountName: String = "",
    val toAccountId: Long? = null,
    val toAccountName: String? = null,
    val amount: Double,
    val type: String, // EXPENSE, INCOME, TRANSFER, LENT
    val category: String,
    val note: String = "",
    val timestamp: Long,
    val personName: String? = null,
    val isSettled: Boolean = false,
    val deletedAt: Long = System.currentTimeMillis()
)

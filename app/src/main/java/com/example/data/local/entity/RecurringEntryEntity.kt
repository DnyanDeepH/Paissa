package com.example.data.local.entity

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "recurring_entries")
data class RecurringEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val amount: Double,
    val type: String, // "EXPENSE" or "INCOME"
    val category: String,
    val accountId: Long,
    val dayOfMonth: Int = 1, // 1..28
    val note: String = "",
    val isActive: Boolean = true,
    val lastLoggedMonth: String? = null // "YYYY-MM"
)

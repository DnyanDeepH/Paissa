package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entity.RecurringEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringEntryDao {
    @Query("SELECT * FROM recurring_entries ORDER BY dayOfMonth ASC, id ASC")
    fun getAllRecurringEntries(): Flow<List<RecurringEntryEntity>>

    @Query("SELECT * FROM recurring_entries ORDER BY dayOfMonth ASC, id ASC")
    suspend fun getAllRecurringEntriesSnapshot(): List<RecurringEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringEntry(entry: RecurringEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecurringEntries(entries: List<RecurringEntryEntity>)

    @Update
    suspend fun updateRecurringEntry(entry: RecurringEntryEntity)

    @Delete
    suspend fun deleteRecurringEntry(entry: RecurringEntryEntity)

    @Query("DELETE FROM recurring_entries")
    suspend fun clearRecurringEntries()
}

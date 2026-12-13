package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.local.entity.DeletedTransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DeletedTransactionDao {
    @Query("SELECT * FROM deleted_transactions ORDER BY deletedAt DESC")
    fun getAllDeletedTransactions(): Flow<List<DeletedTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeletedTransaction(item: DeletedTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDeletedTransactions(items: List<DeletedTransactionEntity>)

    @Query("DELETE FROM deleted_transactions WHERE historyId = :historyId")
    suspend fun deleteByHistoryId(historyId: Long)

    @Query("DELETE FROM deleted_transactions WHERE deletedAt < :cutoffMillis")
    suspend fun deleteOlderThan(cutoffMillis: Long)

    @Query("DELETE FROM deleted_transactions")
    suspend fun clearAll()
}

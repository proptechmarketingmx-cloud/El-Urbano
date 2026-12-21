package com.elurbano.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingReportDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: PendingReportEntity): Long

    @Query("SELECT * FROM pending_reports ORDER BY createdAtMillis ASC")
    suspend fun getAllPending(): List<PendingReportEntity>

    @Query("DELETE FROM pending_reports WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM pending_reports")
    fun observePendingCount(): Flow<Int>
}

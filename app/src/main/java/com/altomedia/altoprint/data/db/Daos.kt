package com.altomedia.altoprint.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PrintJobDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(job: PrintJobEntity): Long

    @Update
    suspend fun update(job: PrintJobEntity)

    @Query("SELECT * FROM print_jobs ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<PrintJobEntity>>

    @Query("SELECT * FROM print_jobs WHERE id = :id")
    suspend fun byId(id: Long): PrintJobEntity?

    @Query("SELECT * FROM print_jobs WHERE status = 'QUEUED' ORDER BY createdAt ASC LIMIT 1")
    suspend fun nextPending(): PrintJobEntity?

    @Query("DELETE FROM print_jobs WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE print_jobs SET status = 'CANCELLED', updatedAt = :now WHERE id = :id")
    suspend fun cancel(id: Long, now: Long)

    @Query("SELECT COUNT(*) FROM print_jobs WHERE status IN ('QUEUED','RENDERING','SENDING','PAUSED')")
    fun observeActiveCount(): Flow<Int>

    @Query("UPDATE print_jobs SET status='QUEUED', progress=0, error='Dipulihkan setelah aplikasi ditutup', updatedAt=:now WHERE status IN ('RENDERING','SENDING')")
    suspend fun resetInterrupted(now: Long)
}

@Dao
interface PrintHistoryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PrintHistoryEntity): Long

    @Query("SELECT * FROM print_history ORDER BY printedAt DESC")
    fun observeAll(): Flow<List<PrintHistoryEntity>>

    @Query("DELETE FROM print_history WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("DELETE FROM print_history")
    suspend fun clear()

    @Query("DELETE FROM print_history WHERE printedAt < :before")
    suspend fun deleteOlderThan(before: Long)
}

@Dao
interface PrintPresetDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(preset: PrintPresetEntity): Long

    @Query("SELECT * FROM print_presets ORDER BY name ASC")
    fun observeAll(): Flow<List<PrintPresetEntity>>

    @Delete
    suspend fun delete(preset: PrintPresetEntity)

    @Query("UPDATE print_presets SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)
}

package com.example.data.dao

import androidx.room.*
import com.example.data.model.LogEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface LogEntryDao {
    @Query("SELECT * FROM log_entries ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<LogEntry>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(logEntry: LogEntry)

    @Query("DELETE FROM log_entries WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM log_entries")
    suspend fun deleteAll()
}

package com.example.data.dao

import androidx.room.*
import com.example.data.model.WeightRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface WeightRecordDao {
    @Query("SELECT * FROM weight_records ORDER BY timestamp ASC")
    fun getAllWeightsAsc(): Flow<List<WeightRecord>>

    @Query("SELECT * FROM weight_records ORDER BY timestamp DESC")
    fun getAllWeightsDesc(): Flow<List<WeightRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(weightRecord: WeightRecord)

    @Query("DELETE FROM weight_records WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("DELETE FROM weight_records")
    suspend fun deleteAll()
}

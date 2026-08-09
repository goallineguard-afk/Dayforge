package com.habitvault.data.local.db.dao

import androidx.room.*
import com.habitvault.data.local.db.entity.SleepEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SleepDao {
    @Query("SELECT * FROM sleep_logs WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): SleepEntity?
    
    @Query("SELECT * FROM sleep_logs WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getInRange(startDate: String, endDate: String): Flow<List<SleepEntity>>
    
    @Query("SELECT * FROM sleep_logs ORDER BY date DESC")
    fun getAll(): Flow<List<SleepEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(sleep: SleepEntity)
    
    @Query("DELETE FROM sleep_logs WHERE id = :id")
    suspend fun delete(id: String)
    
    @Query("DELETE FROM sleep_logs WHERE date = :date")
    suspend fun deleteByDate(date: String)
}

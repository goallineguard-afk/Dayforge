package com.habitvault.data.local.db.dao

import androidx.room.*
import com.habitvault.data.local.db.entity.EnergyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface EnergyDao {
    @Query("SELECT * FROM daily_energy WHERE date = :date LIMIT 1")
    suspend fun getByDate(date: String): EnergyEntity?
    
    @Query("SELECT * FROM daily_energy WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getInRange(startDate: String, endDate: String): Flow<List<EnergyEntity>>
    
    @Query("SELECT * FROM daily_energy ORDER BY date DESC")
    fun getAll(): Flow<List<EnergyEntity>>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(energy: EnergyEntity)
    
    @Query("DELETE FROM daily_energy WHERE id = :id")
    suspend fun delete(id: String)
    
    @Query("DELETE FROM daily_energy WHERE date = :date")
    suspend fun deleteByDate(date: String)
}

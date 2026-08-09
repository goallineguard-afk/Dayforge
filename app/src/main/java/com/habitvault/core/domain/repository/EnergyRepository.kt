package com.habitvault.core.domain.repository

import com.habitvault.core.domain.model.EnergyLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface EnergyRepository {
    fun getAll(): Flow<List<EnergyLog>>
    fun getInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<EnergyLog>>
    suspend fun getByDate(date: LocalDate): EnergyLog?
    suspend fun save(log: EnergyLog)
    suspend fun deleteByDate(date: LocalDate)
}

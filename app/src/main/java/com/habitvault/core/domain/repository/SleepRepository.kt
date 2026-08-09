package com.habitvault.core.domain.repository

import com.habitvault.core.domain.model.SleepLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface SleepRepository {
    fun getAll(): Flow<List<SleepLog>>
    fun getInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<SleepLog>>
    suspend fun getByDate(date: LocalDate): SleepLog?
    suspend fun save(log: SleepLog)
    suspend fun deleteByDate(date: LocalDate)
}

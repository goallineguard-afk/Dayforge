package com.habitvault.data.repository

import com.habitvault.core.domain.model.SleepLog
import com.habitvault.core.domain.model.SleepQuality
import com.habitvault.core.domain.repository.SleepRepository
import com.habitvault.data.local.db.dao.SleepDao
import com.habitvault.data.local.db.entity.SleepEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import javax.inject.Inject

class SleepRepositoryImpl @Inject constructor(
    private val dao: SleepDao
) : SleepRepository {

    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    override fun getAll(): Flow<List<SleepLog>> {
        return dao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override fun getInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<SleepLog>> {
        return dao.getInRange(startDate.format(formatter), endDate.format(formatter))
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getByDate(date: LocalDate): SleepLog? {
        return dao.getByDate(date.format(formatter))?.toDomain()
    }

    override suspend fun save(log: SleepLog) {
        dao.insert(log.toEntity())
    }

    override suspend fun deleteByDate(date: LocalDate) {
        dao.deleteByDate(date.format(formatter))
    }

    private fun SleepEntity.toDomain(): SleepLog {
        return SleepLog(
            id = id,
            date = LocalDate.parse(date, formatter),
            bedtime = bedtime,
            wakeTime = wakeTime,
            durationMinutes = durationMinutes,
            quality = quality?.let { SleepQuality.fromInt(it) }
        )
    }

    private fun SleepLog.toEntity(): SleepEntity {
        return SleepEntity(
            id = id,
            date = date.format(formatter),
            bedtime = bedtime,
            wakeTime = wakeTime,
            durationMinutes = durationMinutes,
            quality = quality?.let { it.ordinal + 1 }
        )
    }
}

package com.habitvault.data.repository

import com.habitvault.core.domain.model.EnergyLevel
import com.habitvault.core.domain.model.EnergyLog
import com.habitvault.core.domain.repository.EnergyRepository
import com.habitvault.data.local.db.dao.EnergyDao
import com.habitvault.data.local.db.entity.EnergyEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter

import javax.inject.Inject

class EnergyRepositoryImpl @Inject constructor(
    private val dao: EnergyDao
) : EnergyRepository {

    private val formatter = DateTimeFormatter.ISO_LOCAL_DATE

    override fun getAll(): Flow<List<EnergyLog>> {
        return dao.getAll().map { list -> list.map { it.toDomain() } }
    }

    override fun getInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<EnergyLog>> {
        return dao.getInRange(startDate.format(formatter), endDate.format(formatter))
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getByDate(date: LocalDate): EnergyLog? {
        return dao.getByDate(date.format(formatter))?.toDomain()
    }

    override suspend fun save(log: EnergyLog) {
        dao.insert(log.toEntity())
    }

    override suspend fun deleteByDate(date: LocalDate) {
        dao.deleteByDate(date.format(formatter))
    }

    private fun EnergyEntity.toDomain(): EnergyLog {
        return EnergyLog(
            id = id,
            date = LocalDate.parse(date, formatter),
            level = EnergyLevel.fromInt(level)
        )
    }

    private fun EnergyLog.toEntity(): EnergyEntity {
        return EnergyEntity(
            id = id,
            date = date.format(formatter),
            level = level.numericValue
        )
    }
}

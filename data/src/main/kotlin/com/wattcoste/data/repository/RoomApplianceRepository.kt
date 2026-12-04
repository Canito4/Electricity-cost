package com.wattcoste.data.repository

import com.wattcoste.data.local.db.ApplianceDao
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.repository.ApplianceRepository
import java.time.Clock
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** Implementación de [ApplianceRepository] sobre Room. */
class RoomApplianceRepository @Inject constructor(private val dao: ApplianceDao, private val clock: Clock) :
    ApplianceRepository {

    override fun observeAll(): Flow<List<Appliance>> = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observe(id: Long): Flow<Appliance?> = dao.observe(id).map { it?.toDomain() }

    override suspend fun save(appliance: Appliance): Long {
        val now = clock.millis()
        // Al editar se conserva la fecha de creación para no alterar el orden de la lista.
        val createdAt = if (appliance.id != 0L) dao.observe(appliance.id).first()?.createdAt ?: now else now
        val rowId = dao.upsert(appliance.toEntity(createdAt, now))
        return if (appliance.id != 0L) appliance.id else rowId
    }

    override suspend fun delete(id: Long) = dao.delete(id)

    override suspend fun replaceAll(appliances: List<Appliance>) {
        val now = clock.millis()
        // Los ids se regeneran; el orden se mantiene con createdAt creciente.
        dao.replaceAll(appliances.mapIndexed { index, it -> it.copy(id = 0).toEntity(now + index, now) })
    }
}

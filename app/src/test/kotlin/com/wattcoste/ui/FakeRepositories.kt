package com.wattcoste.ui

import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/** Repositorio de aparatos en memoria para tests de ViewModel. */
class FakeApplianceRepository(initial: List<Appliance> = emptyList()) : ApplianceRepository {
    val items = MutableStateFlow(initial)

    override fun observeAll(): Flow<List<Appliance>> = items

    override fun observe(id: Long): Flow<Appliance?> = items.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun save(appliance: Appliance): Long {
        val id = if (appliance.id == 0L) (items.value.maxOfOrNull { it.id } ?: 0) + 1 else appliance.id
        items.value = items.value.filterNot { it.id == id } + appliance.copy(id = id)
        return id
    }

    override suspend fun delete(id: Long) {
        items.value = items.value.filterNot { it.id == id }
    }

    override suspend fun replaceAll(appliances: List<Appliance>) {
        items.value = appliances.mapIndexed { i, a -> a.copy(id = i + 1L) }
    }
}

/** Repositorio de ajustes en memoria. */
class FakeSettingsRepository(initial: EnergySettings = EnergySettings()) : SettingsRepository {
    val state = MutableStateFlow(initial)
    override val settings: Flow<EnergySettings> = state

    override suspend fun update(settings: EnergySettings) {
        state.value = settings
    }
}

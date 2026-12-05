package com.wattcoste.domain.repository

import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.HourlyPrice
import java.time.Instant
import java.time.LocalDate
import kotlinx.coroutines.flow.Flow

/**
 * Acceso a los electrodomésticos guardados. La implementación (Room) vive en el módulo `:data`.
 */
interface ApplianceRepository {
    /** Emite la lista completa cada vez que cambia. */
    fun observeAll(): Flow<List<Appliance>>

    /** Emite un aparato concreto (o `null` si se borra). */
    fun observe(id: Long): Flow<Appliance?>

    /** Inserta o actualiza; devuelve el id. */
    suspend fun save(appliance: Appliance): Long

    /** Borra el aparato con ese id. */
    suspend fun delete(id: Long)

    /** Sustituye todos los aparatos (usado al importar). */
    suspend fun replaceAll(appliances: List<Appliance>)
}

/**
 * Ajustes globales (tarifa, impuestos y factor de CO₂). La implementación usa DataStore.
 */
interface SettingsRepository {
    /** Emite los ajustes actuales y cada cambio; todos los costes se recalculan a partir de aquí. */
    val settings: Flow<EnergySettings>

    /** Guarda nuevos ajustes. */
    suspend fun update(settings: EnergySettings)
}

/**
 * Precios horarios del PVPC de un día.
 *
 * @property date día de los precios.
 * @property prices 24 precios (o 23/25 en cambio de hora) en €/kWh.
 * @property fetchedAt cuándo se descargaron.
 * @property fromCache `true` si vienen de la caché local porque no había conexión.
 */
data class PvpcDay(val date: LocalDate, val prices: List<HourlyPrice>, val fetchedAt: Instant, val fromCache: Boolean)

/** Fuente de precios PVPC (API de REE con caché local en Room). */
interface PvpcRepository {
    /**
     * Devuelve los precios de [date]. Intenta descargarlos y, si falla, usa el último dato guardado.
     * Devuelve `null` si no hay red ni caché.
     */
    suspend fun getPrices(date: LocalDate): PvpcDay?
}

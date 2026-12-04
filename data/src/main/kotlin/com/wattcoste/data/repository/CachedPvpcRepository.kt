package com.wattcoste.data.repository

import com.wattcoste.data.local.db.PvpcDao
import com.wattcoste.data.local.db.PvpcPriceEntity
import com.wattcoste.data.remote.PvpcParser
import com.wattcoste.data.remote.ReeApi
import com.wattcoste.domain.model.HourlyPrice
import com.wattcoste.domain.repository.PvpcDay
import com.wattcoste.domain.repository.PvpcRepository
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.CancellationException

/**
 * Precios PVPC con caché local.
 *
 * 1. Intenta descargar el día pedido de REE y lo guarda en Room.
 * 2. Si falla (sin conexión, error del servidor...), devuelve lo guardado para ese día.
 * 3. Si tampoco hay nada de ese día, devuelve el último día guardado (marcado como caché).
 * 4. Si la caché está vacía, devuelve `null`.
 *
 * Se conservan como máximo [KEEP_DAYS] días para que la base de datos no crezca.
 */
class CachedPvpcRepository @Inject constructor(
    private val api: ReeApi,
    private val dao: PvpcDao,
    private val clock: Clock,
) : PvpcRepository {

    override suspend fun getPrices(date: LocalDate): PvpcDay? {
        try {
            val prices = PvpcParser.parse(api.marketPrices("${date}T00:00", "${date}T23:59"))
            if (prices.isNotEmpty()) {
                val now = clock.millis()
                dao.insertAll(prices.map { PvpcPriceEntity(date.toString(), it.hour, it.pricePerKwh, now) })
                dao.deleteOlderThan(date.minusDays(KEEP_DAYS).toString())
                return PvpcDay(date, prices, Instant.ofEpochMilli(now), fromCache = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            // Sin red o respuesta inesperada: seguimos con la caché.
        }
        return cached(date.toString()) ?: dao.latestDate()?.let { cached(it) }
    }

    private suspend fun cached(date: String): PvpcDay? {
        val rows = dao.pricesFor(date)
        if (rows.isEmpty()) return null
        return PvpcDay(
            date = LocalDate.parse(date),
            prices = rows.map { HourlyPrice(it.hour, it.priceEurPerKwh) },
            fetchedAt = Instant.ofEpochMilli(rows.maxOf { it.fetchedAt }),
            fromCache = true,
        )
    }

    private companion object {
        const val KEEP_DAYS = 7L
    }
}

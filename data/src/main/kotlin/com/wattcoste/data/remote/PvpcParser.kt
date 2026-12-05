package com.wattcoste.data.remote

import com.wattcoste.domain.model.HourlyPrice
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.OffsetDateTime

/**
 * Extrae los precios PVPC horarios en €/kWh de una respuesta de REE.
 *
 * - Busca la serie con id `1001` o cuyo título/tipo contenga "PVPC".
 * - Convierte €/MWh a €/kWh (÷ 1000).
 * - Si la API devuelve varios valores por hora (p. ej. cuartohorarios), hace la media de cada hora.
 */
object PvpcParser {
    private const val PVPC_SERIES_ID = "1001"

    /** Devuelve los precios ordenados por hora, o una lista vacía si no hay serie PVPC. */
    fun parse(response: ReeResponse): List<HourlyPrice> {
        val series = response.included.firstOrNull { it.id == PVPC_SERIES_ID }
            ?: response.included.firstOrNull {
                it.type.contains("PVPC", ignoreCase = true) || it.attributes.title.contains("PVPC", ignoreCase = true)
            }
            ?: return emptyList()

        return series.attributes.values
            .groupBy { OffsetDateTime.parse(it.datetime).hour }
            .map { (hour, values) ->
                val averageMwh = values.map { BigDecimal.valueOf(it.value) }
                    .fold(BigDecimal.ZERO, BigDecimal::add)
                    .divide(BigDecimal(values.size), 10, RoundingMode.HALF_EVEN)
                HourlyPrice(hour, averageMwh.divide(BigDecimal(1000), 10, RoundingMode.HALF_EVEN))
            }
            .sortedBy { it.hour }
    }
}

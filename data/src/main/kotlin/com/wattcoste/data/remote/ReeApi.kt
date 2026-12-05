package com.wattcoste.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * API pública de Red Eléctrica (REE): https://www.ree.es/es/datos/apidatos
 *
 * Solo se usa el endpoint de precios del mercado en tiempo real, que incluye la serie PVPC en €/MWh.
 * Ejemplo: `GET /es/datos/mercados/precios-mercados-tiempo-real?start_date=2026-12-04T00:00&end_date=2026-12-04T23:59&time_trunc=hour`
 */
interface ReeApi {
    @GET("es/datos/mercados/precios-mercados-tiempo-real")
    suspend fun marketPrices(
        @Query("start_date") startDate: String,
        @Query("end_date") endDate: String,
        @Query("time_trunc") timeTrunc: String = "hour",
    ): ReeResponse

    companion object {
        const val BASE_URL = "https://apidatos.ree.es/"
    }
}

/** Respuesta de REE. Solo se modelan los campos que usa la app; el resto se ignora. */
@Serializable
data class ReeResponse(val included: List<ReeSeries> = emptyList())

/**
 * Una serie de datos (PVPC, precio spot...).
 *
 * @property id identificador de la serie en REE ("1001" es el PVPC).
 */
@Serializable
data class ReeSeries(val type: String = "", val id: String = "", val attributes: ReeAttributes = ReeAttributes())

@Serializable
data class ReeAttributes(val title: String = "", val values: List<ReeValue> = emptyList())

/**
 * Un valor de la serie.
 *
 * @property value precio en €/MWh.
 * @property datetime instante ISO-8601 con zona, p. ej. `2026-12-04T00:00:00.000+01:00`.
 */
@Serializable
data class ReeValue(val value: Double, @SerialName("datetime") val datetime: String)

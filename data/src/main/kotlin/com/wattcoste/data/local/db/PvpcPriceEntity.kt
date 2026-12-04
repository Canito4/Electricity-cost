package com.wattcoste.data.local.db

import androidx.room.Entity
import java.math.BigDecimal

/**
 * Fila de la tabla `pvpc_prices`: caché del precio PVPC de una hora concreta.
 *
 * Permite mostrar el último dato descargado cuando no hay conexión.
 *
 * @property date día en formato ISO (`2026-12-04`).
 * @property hour hora del día (0-23).
 * @property priceEurPerKwh precio en €/kWh.
 * @property fetchedAt instante de la descarga (epoch ms).
 */
@Entity(tableName = "pvpc_prices", primaryKeys = ["date", "hour"])
data class PvpcPriceEntity(val date: String, val hour: Int, val priceEurPerKwh: BigDecimal, val fetchedAt: Long)

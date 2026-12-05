package com.wattcoste.data.local.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.math.BigDecimal

/**
 * Fila de la tabla `appliances`: un electrodoméstico guardado por el usuario.
 *
 * Los decimales se guardan como texto (ver [Converters]) para no perder precisión.
 * El mapeo con el modelo de dominio está en `ApplianceMapper.kt`.
 *
 * @property inputMode `POWER` (por potencia) o `ENERGY_LABEL` (por etiqueta energética).
 * @property powerW potencia en vatios (modo `POWER`).
 * @property annualKwh consumo anual de la etiqueta (modo `ENERGY_LABEL`).
 * @property usageMinutesPerDay minutos de uso al día (horas × 60 + minutos).
 * @property touMode `PERCENT` (porcentajes por tramo) o `START_HOUR` (hora de inicio).
 */
@Entity(tableName = "appliances")
data class ApplianceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String,
    val presetId: String?,
    val inputMode: String,
    val powerW: BigDecimal?,
    val annualKwh: BigDecimal?,
    val usageMinutesPerDay: Int,
    val daysPerWeek: Int,
    val dutyCyclePct: BigDecimal,
    val standbyW: BigDecimal,
    val standbyHoursPerDay: BigDecimal,
    val touMode: String,
    val peakPct: BigDecimal?,
    val flatPct: BigDecimal?,
    val offPeakPct: BigDecimal?,
    val startHour: Int?,
    val purchasePrice: BigDecimal?,
    val createdAt: Long,
    val updatedAt: Long,
)

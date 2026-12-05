package com.wattcoste.data.repository

import com.wattcoste.data.local.db.ApplianceEntity
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal

/*
 * Conversión entre la fila de Room (ApplianceEntity) y el modelo de dominio (Appliance).
 * Los enums se guardan por nombre; un valor desconocido (p. ej. de un fichero importado
 * de otra versión) cae en un valor por defecto en lugar de romper la app.
 */

internal const val INPUT_POWER = "POWER"
internal const val INPUT_ENERGY_LABEL = "ENERGY_LABEL"
internal const val TOU_PERCENT = "PERCENT"
internal const val TOU_START_HOUR = "START_HOUR"

/** Convierte una fila en un [Appliance]. */
fun ApplianceEntity.toDomain(): Appliance = Appliance(
    id = id,
    name = name,
    category = ApplianceCategory.entries.firstOrNull { it.name == category } ?: ApplianceCategory.OTHER,
    presetId = presetId,
    consumption = if (inputMode == INPUT_ENERGY_LABEL && annualKwh != null) {
        Consumption.ByEnergyLabel(annualKwh)
    } else {
        Consumption.ByPower(powerW ?: BigDecimal.ZERO, usageMinutesPerDay, daysPerWeek, dutyCyclePct)
    },
    standby = StandbyUsage(standbyW, standbyHoursPerDay),
    touDistribution = if (touMode == TOU_START_HOUR && startHour != null) {
        TouDistribution.StartHour(startHour)
    } else if (peakPct != null && flatPct != null && offPeakPct != null) {
        TouDistribution.Percentages(peakPct, flatPct, offPeakPct)
    } else {
        TouDistribution.DEFAULT
    },
    purchasePrice = purchasePrice,
)

/**
 * Convierte un [Appliance] en fila.
 *
 * @param createdAt fecha de creación que se conserva al editar.
 * @param now fecha de la última modificación.
 */
fun Appliance.toEntity(createdAt: Long, now: Long): ApplianceEntity {
    val byPower = consumption as? Consumption.ByPower
    val label = consumption as? Consumption.ByEnergyLabel
    val percentages = touDistribution as? TouDistribution.Percentages
    val start = touDistribution as? TouDistribution.StartHour
    return ApplianceEntity(
        id = id,
        name = name,
        category = category.name,
        presetId = presetId,
        inputMode = if (label != null) INPUT_ENERGY_LABEL else INPUT_POWER,
        powerW = byPower?.powerW,
        annualKwh = label?.annualKwh,
        usageMinutesPerDay = byPower?.usageMinutesPerDay ?: 0,
        daysPerWeek = consumption.daysPerWeek,
        dutyCyclePct = byPower?.dutyCyclePct ?: BigDecimal(100),
        standbyW = standby.powerW,
        standbyHoursPerDay = standby.hoursPerDay,
        touMode = if (start != null) TOU_START_HOUR else TOU_PERCENT,
        peakPct = percentages?.peakPct,
        flatPct = percentages?.flatPct,
        offPeakPct = percentages?.offPeakPct,
        startHour = start?.hour,
        purchasePrice = purchasePrice,
        createdAt = createdAt,
        updatedAt = now,
    )
}

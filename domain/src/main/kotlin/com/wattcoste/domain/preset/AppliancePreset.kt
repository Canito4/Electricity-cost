package com.wattcoste.domain.preset

import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.ApplianceForm
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.StandbyUsage
import java.math.BigDecimal

/**
 * Valores típicos de un electrodoméstico. Son ESTIMACIONES orientativas y el usuario puede
 * cambiarlas todas en el formulario.
 *
 * El nombre visible no está aquí: la UI lo busca en `strings.xml` con la clave `preset_<id>`.
 *
 * @property id identificador estable (también se guarda en la base de datos).
 * @property powerW potencia típica en W.
 * @property dutyCyclePct % del tiempo de uso en que consume a plena potencia.
 * @property usageMinutesPerDay minutos de uso en un día de uso.
 * @property daysPerWeek días de uso a la semana.
 * @property standbyW consumo en espera en W.
 * @property standbyHoursPerDay horas al día en espera.
 */
data class AppliancePreset(
    val id: String,
    val category: ApplianceCategory,
    val powerW: BigDecimal,
    val dutyCyclePct: BigDecimal,
    val usageMinutesPerDay: Int,
    val daysPerWeek: Int,
    val standbyW: BigDecimal = BigDecimal.ZERO,
    val standbyHoursPerDay: BigDecimal = BigDecimal.ZERO,
) {
    /** Crea un [Appliance] listo para calcular, con el nombre ya traducido por la UI. */
    fun toAppliance(name: String): Appliance = Appliance(
        name = name,
        category = category,
        presetId = id,
        consumption = Consumption.ByPower(powerW, usageMinutesPerDay, daysPerWeek, dutyCyclePct),
        standby = StandbyUsage(standbyW, standbyHoursPerDay),
    )

    /** Rellena un formulario con los valores del preset (horas y minutos separados). */
    fun toForm(name: String): ApplianceForm = ApplianceForm(
        name = name,
        category = category,
        presetId = id,
        inputMode = ApplianceForm.InputMode.POWER,
        power = powerW.toPlainString(),
        powerUnit = ApplianceForm.PowerUnit.WATTS,
        hours = (usageMinutesPerDay / 60).toString(),
        minutes = (usageMinutesPerDay % 60).toString(),
        daysPerWeek = daysPerWeek.toString(),
        dutyCyclePct = dutyCyclePct.toPlainString(),
        standbyW = standbyW.toPlainString(),
        standbyHours = standbyHoursPerDay.toPlainString(),
    )
}

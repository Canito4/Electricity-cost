package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.DailyEnergy
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.util.Decimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Calcula la energía (kWh) de un día de uso.
 *
 * Fórmulas:
 * - kWh_día_activo = (potencia_W / 1000) × horas_uso_día × (ciclo_trabajo / 100)
 * - kWh_día_standby = (standby_W / 1000) × horas_standby_día
 * - Con etiqueta energética: kWh_día_activo = kWh_año / 365
 */
class CalculateDailyEnergyUseCase @Inject constructor() {
    operator fun invoke(consumption: Consumption, standby: StandbyUsage): DailyEnergy =
        DailyEnergy(activeKwh = activeKwh(consumption), standbyKwh = standbyKwh(standby))

    private fun activeKwh(consumption: Consumption): BigDecimal = when (consumption) {
        is Consumption.ByPower -> {
            val powerKw = Decimals.divide(consumption.powerW, Decimals.THOUSAND)
            val hours = Decimals.divide(BigDecimal(consumption.usageMinutesPerDay), Decimals.SIXTY)
            val duty = Decimals.percentToFraction(consumption.dutyCyclePct)
            powerKw * hours * duty
        }
        is Consumption.ByEnergyLabel -> Decimals.divide(consumption.annualKwh, DAYS_PER_YEAR)
    }

    private fun standbyKwh(standby: StandbyUsage): BigDecimal =
        Decimals.divide(standby.powerW, Decimals.THOUSAND) * standby.hoursPerDay

    private companion object {
        val DAYS_PER_YEAR = BigDecimal(365)
    }
}

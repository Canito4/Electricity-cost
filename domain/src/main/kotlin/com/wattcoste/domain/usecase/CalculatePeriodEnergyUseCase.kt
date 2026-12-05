package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.DailyEnergy
import com.wattcoste.domain.model.EnergyAmount
import com.wattcoste.domain.model.Period
import com.wattcoste.domain.util.Decimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Convierte la energía de un día en la de cada [Period].
 *
 * Fórmulas:
 * - Día: el consumo de un día de uso (activo + standby).
 * - Semana: activo × días_uso_semana + standby × 7 (el standby cuenta todos los días).
 * - Mes = semana × 52 / 12.
 * - Año = semana × 52.
 */
class CalculatePeriodEnergyUseCase @Inject constructor() {
    /**
     * @param daily energía de un día de uso.
     * @param daysPerWeek días de uso a la semana (1-7).
     */
    operator fun invoke(daily: DailyEnergy, daysPerWeek: Int): Map<Period, EnergyAmount> {
        val week = EnergyAmount(
            activeKwh = daily.activeKwh * BigDecimal(daysPerWeek),
            standbyKwh = daily.standbyKwh * DAYS_PER_WEEK,
        )
        return mapOf(
            Period.DAY to EnergyAmount(daily.activeKwh, daily.standbyKwh),
            Period.WEEK to week,
            Period.MONTH to week.map { Decimals.divide(it * WEEKS_PER_YEAR, MONTHS_PER_YEAR) },
            Period.YEAR to week.map { it * WEEKS_PER_YEAR },
        )
    }

    private fun EnergyAmount.map(transform: (BigDecimal) -> BigDecimal) =
        EnergyAmount(transform(activeKwh), transform(standbyKwh))

    private companion object {
        val DAYS_PER_WEEK = BigDecimal(7)
        val WEEKS_PER_YEAR = BigDecimal(52)
        val MONTHS_PER_YEAR = BigDecimal(12)
    }
}

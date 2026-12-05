package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.TouDistribution
import com.wattcoste.domain.model.TouPeriod
import com.wattcoste.domain.model.TouShares
import com.wattcoste.domain.tariff.TouCalendar
import com.wattcoste.domain.util.Decimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Calcula qué fracción de la energía cae en cada tramo horario 2.0TD.
 *
 * - Uso activo con [TouDistribution.Percentages]: los porcentajes del usuario / 100.
 * - Uso activo con [TouDistribution.StartHour]: se simula, minuto a minuto, un día laborable que
 *   empieza a esa hora y dura los minutos de uso (si pasa de medianoche, continúa a las 0 h).
 *   Si se usa más de 5 días por semana, los días que exceden de 5 se consideran fin de semana
 *   y van íntegros a valle. Los festivos no se tienen en cuenta en este reparto.
 *   En modo etiqueta energética (sin minutos de uso) se supone 1 hora de uso desde esa hora.
 * - Standby: se reparte uniformemente en las 168 h de la semana (40 punta, 40 llano y 88 valle).
 */
class SplitEnergyByTouPeriodUseCase @Inject constructor() {

    /** Fracciones para el uso activo de un aparato. */
    fun active(distribution: TouDistribution, consumption: Consumption): TouShares = when (distribution) {
        is TouDistribution.Percentages -> TouShares(
            peak = Decimals.percentToFraction(distribution.peakPct),
            flat = Decimals.percentToFraction(distribution.flatPct),
            offPeak = Decimals.percentToFraction(distribution.offPeakPct),
        )
        is TouDistribution.StartHour -> {
            val minutes = when (consumption) {
                is Consumption.ByPower -> consumption.usageMinutesPerDay
                is Consumption.ByEnergyLabel -> MINUTES_PER_HOUR
            }
            fromStartHour(distribution.hour, minutes, consumption.daysPerWeek)
        }
    }

    /** Fracciones para el consumo en espera: proporcionales a las horas semanales de cada tramo. */
    fun standby(): TouShares {
        val total = BigDecimal(HOURS_PER_WEEK)
        fun share(period: TouPeriod) = Decimals.divide(BigDecimal(TouCalendar.WEEKLY_HOURS.getValue(period)), total)
        return TouShares(
            peak = share(TouPeriod.PEAK),
            flat = share(TouPeriod.FLAT),
            offPeak = share(TouPeriod.OFF_PEAK),
        )
    }

    /**
     * Reparto de un uso diario que empieza a [startHour] y dura [usageMinutes] minutos.
     */
    private fun fromStartHour(startHour: Int, usageMinutes: Int, daysPerWeek: Int): TouShares {
        // Sin minutos de uso no hay energía activa; devolvemos el tramo de la hora de inicio para
        // que las fracciones sigan sumando 1.
        val minutes = if (usageMinutes > 0) usageMinutes else 1

        // 1) Minutos de cada tramo en un día laborable.
        val workdayMinutes = TouPeriod.entries.associateWith { 0 }.toMutableMap()
        for (minute in 0 until minutes) {
            val hour = (startHour + minute / MINUTES_PER_HOUR) % HOURS_PER_DAY
            val period = TouCalendar.periodForWorkdayHour(hour)
            workdayMinutes[period] = workdayMinutes.getValue(period) + 1
        }

        // 2) Peso de los días laborables frente a los de fin de semana.
        val days = daysPerWeek.coerceIn(1, DAYS_PER_WEEK)
        val workdayWeight = Decimals.divide(BigDecimal(minOf(days, WORKDAYS_PER_WEEK)), BigDecimal(days))
        val weekendWeight = BigDecimal.ONE - workdayWeight

        fun workdayShare(period: TouPeriod) =
            Decimals.divide(BigDecimal(workdayMinutes.getValue(period)), BigDecimal(minutes)) * workdayWeight

        return TouShares(
            peak = workdayShare(TouPeriod.PEAK),
            flat = workdayShare(TouPeriod.FLAT),
            offPeak = workdayShare(TouPeriod.OFF_PEAK) + weekendWeight,
        )
    }

    private companion object {
        const val MINUTES_PER_HOUR = 60
        const val HOURS_PER_DAY = 24
        const val HOURS_PER_WEEK = 168
        const val DAYS_PER_WEEK = 7
        const val WORKDAYS_PER_WEEK = 5
    }
}

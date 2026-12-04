package com.wattcoste.domain.tariff

import com.wattcoste.domain.model.TouPeriod
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

/**
 * Calendario de tramos de la tarifa 2.0TD en la Península.
 *
 * - Valle: de 0 a 8 h los días laborables, y las 24 h los sábados, domingos y festivos nacionales.
 * - Punta: de 10 a 14 h y de 18 a 22 h los días laborables.
 * - Llano: el resto de horas de los días laborables (8-10 h, 14-18 h y 22-24 h).
 *
 * Festivos: según la normativa de la CNMC, solo cuentan los festivos nacionales de fecha fija y
 * no sustituibles por las comunidades autónomas. Por eso no se incluye el Viernes Santo
 * (fecha variable). La lista está en [NATIONAL_HOLIDAYS] y es fácil de ampliar.
 */
object TouCalendar {
    /** Festivos nacionales de fecha fija que la tarifa 2.0TD trata como valle todo el día. */
    val NATIONAL_HOLIDAYS: Set<MonthDay> = setOf(
        MonthDay.of(1, 1), // Año Nuevo
        MonthDay.of(1, 6), // Epifanía del Señor
        MonthDay.of(5, 1), // Fiesta del Trabajo
        MonthDay.of(8, 15), // Asunción de la Virgen
        MonthDay.of(10, 12), // Fiesta Nacional de España
        MonthDay.of(11, 1), // Todos los Santos
        MonthDay.of(12, 6), // Día de la Constitución
        MonthDay.of(12, 8), // Inmaculada Concepción
        MonthDay.of(12, 25), // Navidad
    )

    /** Horas (inicio incluido) que son punta en un día laborable. */
    private val PEAK_HOURS: Set<Int> = (10 until 14).toSet() + (18 until 22).toSet()

    /** Horas que son valle en un día laborable. */
    private val OFF_PEAK_HOURS: Set<Int> = (0 until 8).toSet()

    /** Número de horas de cada tramo en una semana estándar sin festivos (suman 168). */
    val WEEKLY_HOURS: Map<TouPeriod, Int> = mapOf(
        TouPeriod.PEAK to 40,
        TouPeriod.FLAT to 40,
        TouPeriod.OFF_PEAK to 88,
    )

    /** `true` si [date] es sábado, domingo o festivo nacional. */
    fun isOffPeakDay(date: LocalDate): Boolean = date.dayOfWeek == DayOfWeek.SATURDAY ||
        date.dayOfWeek == DayOfWeek.SUNDAY ||
        MonthDay.from(date) in NATIONAL_HOLIDAYS

    /**
     * Tramo de una hora (0-23) en un día laborable.
     *
     * @throws IllegalArgumentException si [hour] no está entre 0 y 23.
     */
    fun periodForWorkdayHour(hour: Int): TouPeriod {
        require(hour in 0..23) { "La hora debe estar entre 0 y 23: $hour" }
        return when (hour) {
            in PEAK_HOURS -> TouPeriod.PEAK
            in OFF_PEAK_HOURS -> TouPeriod.OFF_PEAK
            else -> TouPeriod.FLAT
        }
    }
}

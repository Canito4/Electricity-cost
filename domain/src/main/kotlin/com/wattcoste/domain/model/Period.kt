package com.wattcoste.domain.model

/**
 * Periodos de tiempo en los que se expresan los resultados.
 *
 * El mes y el año se derivan de la semana: mes = semana × 52 / 12 y año = semana × 52.
 */
enum class Period {
    DAY,
    WEEK,
    MONTH,
    YEAR,
}

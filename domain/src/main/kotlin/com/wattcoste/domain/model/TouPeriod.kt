package com.wattcoste.domain.model

/**
 * Tramos horarios de la tarifa de acceso 2.0TD (horario peninsular).
 *
 * - [PEAK] (punta): 10-14 h y 18-22 h en días laborables.
 * - [FLAT] (llano): 8-10 h, 14-18 h y 22-24 h en días laborables.
 * - [OFF_PEAK] (valle): 0-8 h en días laborables y todo el día en fines de semana y festivos nacionales.
 */
enum class TouPeriod {
    PEAK,
    FLAT,
    OFF_PEAK,
}

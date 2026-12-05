package com.wattcoste.domain.model

import java.math.BigDecimal

/**
 * Energía consumida en un día de uso.
 *
 * @property activeKwh energía en uso (por potencia o etiqueta).
 * @property standbyKwh energía en espera.
 */
data class DailyEnergy(val activeKwh: BigDecimal, val standbyKwh: BigDecimal) {
    val totalKwh: BigDecimal get() = activeKwh + standbyKwh
}

/** Energía de un periodo, separando uso activo y espera. */
data class EnergyAmount(val activeKwh: BigDecimal, val standbyKwh: BigDecimal) {
    val totalKwh: BigDecimal get() = activeKwh + standbyKwh
}

/**
 * Fracción (0-1) de la energía que cae en cada tramo horario. Las tres suman 1.
 */
data class TouShares(val peak: BigDecimal, val flat: BigDecimal, val offPeak: BigDecimal) {
    /** Fracción correspondiente a [period]. */
    fun of(period: TouPeriod): BigDecimal = when (period) {
        TouPeriod.PEAK -> peak
        TouPeriod.FLAT -> flat
        TouPeriod.OFF_PEAK -> offPeak
    }

    /** Reparte [kwh] según estas fracciones. */
    fun split(kwh: BigDecimal): Map<TouPeriod, BigDecimal> = TouPeriod.entries.associateWith { kwh * of(it) }
}

/**
 * Resultado de aplicar impuestos a un coste de energía.
 *
 * @property base coste de la energía sin impuestos.
 * @property electricityTax importe del impuesto eléctrico.
 * @property vat importe del IVA.
 * @property total base + impuesto eléctrico + IVA.
 */
data class TaxedAmount(
    val base: BigDecimal,
    val electricityTax: BigDecimal,
    val vat: BigDecimal,
    val total: BigDecimal,
) {
    /** Suma de todos los impuestos. */
    val taxes: BigDecimal get() = electricityTax + vat
}

/**
 * Desglose de consumo y coste de un periodo.
 *
 * @property period periodo al que se refiere.
 * @property activeKwh energía en uso.
 * @property standbyKwh energía en espera.
 * @property activeCost coste de la energía en uso, sin impuestos.
 * @property standbyCost coste de la energía en espera, sin impuestos.
 * @property electricityTax importe del impuesto eléctrico.
 * @property vat importe del IVA.
 * @property totalCost coste total con impuestos.
 */
data class CostBreakdown(
    val period: Period,
    val activeKwh: BigDecimal,
    val standbyKwh: BigDecimal,
    val activeCost: BigDecimal,
    val standbyCost: BigDecimal,
    val electricityTax: BigDecimal,
    val vat: BigDecimal,
    val totalCost: BigDecimal,
) {
    val totalKwh: BigDecimal get() = activeKwh + standbyKwh

    /** Impuestos totales (eléctrico + IVA). */
    val taxes: BigDecimal get() = electricityTax + vat
}

/**
 * Informe completo de coste de un electrodoméstico.
 *
 * @property appliance aparato calculado.
 * @property breakdowns desglose para cada [Period].
 * @property activeShares reparto del uso activo entre tramos.
 */
data class ApplianceCostReport(
    val appliance: Appliance,
    val breakdowns: Map<Period, CostBreakdown>,
    val activeShares: TouShares,
) {
    /** Atajo al desglose de un periodo concreto. */
    operator fun get(period: Period): CostBreakdown = breakdowns.getValue(period)
}

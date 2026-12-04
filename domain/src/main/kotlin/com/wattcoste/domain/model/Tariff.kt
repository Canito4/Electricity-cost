package com.wattcoste.domain.model

import java.math.BigDecimal

/**
 * Precio de la energía (sin impuestos), en €/kWh.
 *
 * Los valores por defecto de la app son de EJEMPLO y el usuario debe ajustarlos a su factura.
 */
sealed interface Tariff {
    /** Precio en €/kWh aplicable al tramo [period]. */
    fun priceFor(period: TouPeriod): BigDecimal

    /** Precio único para todas las horas. */
    data class Simple(val pricePerKwh: BigDecimal) : Tariff {
        override fun priceFor(period: TouPeriod): BigDecimal = pricePerKwh
    }

    /** Tarifa con discriminación horaria 2.0TD: un precio por tramo. */
    data class TimeOfUse(val peakPrice: BigDecimal, val flatPrice: BigDecimal, val offPeakPrice: BigDecimal) : Tariff {
        override fun priceFor(period: TouPeriod): BigDecimal = when (period) {
            TouPeriod.PEAK -> peakPrice
            TouPeriod.FLAT -> flatPrice
            TouPeriod.OFF_PEAK -> offPeakPrice
        }
    }
}

/**
 * Impuestos aplicados sobre el coste de la energía, en porcentaje.
 *
 * Orden: primero el impuesto eléctrico sobre la energía y luego el IVA sobre la suma de ambos.
 *
 * @property electricityTaxPct impuesto especial sobre la electricidad (por defecto 5,11269632 %).
 * @property vatPct IVA (por defecto 21 %).
 */
data class TaxConfig(
    val electricityTaxPct: BigDecimal = DEFAULT_ELECTRICITY_TAX_PCT,
    val vatPct: BigDecimal = DEFAULT_VAT_PCT
) {
    companion object {
        val DEFAULT_ELECTRICITY_TAX_PCT: BigDecimal = BigDecimal("5.11269632")
        val DEFAULT_VAT_PCT: BigDecimal = BigDecimal("21")
    }
}

/**
 * Ajustes globales que afectan a todos los cálculos.
 *
 * @property tariff tarifa activa (simple o 2.0TD).
 * @property taxes impuestos.
 * @property co2KgPerKwh factor de emisiones en kg de CO₂ por kWh (por defecto 0,15).
 */
data class EnergySettings(
    val tariff: Tariff = DEFAULT_TARIFF,
    val taxes: TaxConfig = TaxConfig(),
    val co2KgPerKwh: BigDecimal = DEFAULT_CO2_KG_PER_KWH
) {
    companion object {
        /** Precio simple de ejemplo (no es una tarifa real). */
        val DEFAULT_TARIFF: Tariff = Tariff.Simple(BigDecimal("0.15"))

        /** Precios 2.0TD de ejemplo (no son tarifas reales). */
        val EXAMPLE_TOU_TARIFF: Tariff.TimeOfUse = Tariff.TimeOfUse(
            peakPrice = BigDecimal("0.20"),
            flatPrice = BigDecimal("0.14"),
            offPeakPrice = BigDecimal("0.09")
        )

        val DEFAULT_CO2_KG_PER_KWH: BigDecimal = BigDecimal("0.15")
    }
}

package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TouPeriod
import com.wattcoste.domain.util.sumDecimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Coste de la energía sin impuestos.
 *
 * Fórmula: coste_energía = Σ (kWh_tramo × precio_tramo).
 * Con una tarifa simple todos los tramos tienen el mismo precio.
 */
class CalculateEnergyCostUseCase @Inject constructor() {
    /**
     * @param kwhByPeriod energía consumida en cada tramo.
     * @param tariff tarifa que da el precio de cada tramo.
     * @return coste en euros, sin redondear.
     */
    operator fun invoke(kwhByPeriod: Map<TouPeriod, BigDecimal>, tariff: Tariff): BigDecimal =
        kwhByPeriod.map { (period, kwh) -> kwh * tariff.priceFor(period) }.sumDecimals()
}

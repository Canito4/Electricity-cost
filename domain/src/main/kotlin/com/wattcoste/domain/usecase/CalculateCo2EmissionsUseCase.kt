package com.wattcoste.domain.usecase

import java.math.BigDecimal
import javax.inject.Inject

/**
 * Emisiones estimadas de CO₂: kg = kWh × factor (kg CO₂/kWh, configurable; 0,15 por defecto).
 */
class CalculateCo2EmissionsUseCase @Inject constructor() {
    operator fun invoke(kwh: BigDecimal, kgPerKwh: BigDecimal): BigDecimal = kwh * kgPerKwh
}

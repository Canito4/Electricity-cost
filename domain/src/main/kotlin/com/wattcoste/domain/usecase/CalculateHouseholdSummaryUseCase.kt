package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.HouseholdItem
import com.wattcoste.domain.model.HouseholdSummary
import com.wattcoste.domain.model.Period
import com.wattcoste.domain.util.Decimals
import com.wattcoste.domain.util.sumDecimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Resume todos los electrodomésticos del hogar: totales, reparto del consumo (para el gráfico
 * circular), ranking de los que más gastan y emisiones de CO₂.
 */
class CalculateHouseholdSummaryUseCase @Inject constructor(
    private val calculateCost: CalculateApplianceCostUseCase,
    private val calculateCo2: CalculateCo2EmissionsUseCase,
) {
    operator fun invoke(appliances: List<Appliance>, settings: EnergySettings): HouseholdSummary {
        val reports = appliances.map { it to calculateCost(it, settings) }
        val totalKwh = reports.map { (_, report) -> report[Period.YEAR].totalKwh }.sumDecimals()

        val items = reports.map { (appliance, report) ->
            val share = if (totalKwh.signum() == 0) {
                BigDecimal.ZERO
            } else {
                Decimals.divide(report[Period.YEAR].totalKwh * Decimals.HUNDRED, totalKwh)
            }
            HouseholdItem(appliance, report, share)
        }

        return HouseholdSummary(
            items = items,
            ranking = items.sortedByDescending { it.annualCost },
            totalMonthlyCost = items.map { it.monthlyCost }.sumDecimals(),
            totalAnnualCost = items.map { it.annualCost }.sumDecimals(),
            totalAnnualKwh = totalKwh,
            annualCo2Kg = calculateCo2(totalKwh, settings.co2KgPerKwh),
        )
    }
}

package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceCostReport
import com.wattcoste.domain.model.CostBreakdown
import com.wattcoste.domain.model.EnergySettings
import javax.inject.Inject

/**
 * Caso de uso principal: calcula kWh y coste de un electrodoméstico para día, semana, mes y año,
 * desglosado en energía en uso, standby e impuestos.
 *
 * Combina los casos de uso de cálculo más pequeños:
 * 1. [CalculateDailyEnergyUseCase]: kWh de un día.
 * 2. [CalculatePeriodEnergyUseCase]: kWh de cada periodo.
 * 3. [SplitEnergyByTouPeriodUseCase]: reparto entre tramos.
 * 4. [CalculateEnergyCostUseCase]: coste sin impuestos.
 * 5. [ApplyTaxesUseCase]: impuesto eléctrico e IVA.
 */
class CalculateApplianceCostUseCase @Inject constructor(
    private val dailyEnergy: CalculateDailyEnergyUseCase,
    private val periodEnergy: CalculatePeriodEnergyUseCase,
    private val splitByTou: SplitEnergyByTouPeriodUseCase,
    private val energyCost: CalculateEnergyCostUseCase,
    private val applyTaxes: ApplyTaxesUseCase = ApplyTaxesUseCase(),
) {
    /** Constructor de conveniencia (tests y uso sin Hilt) con las implementaciones por defecto. */
    constructor() : this(
        CalculateDailyEnergyUseCase(),
        CalculatePeriodEnergyUseCase(),
        SplitEnergyByTouPeriodUseCase(),
        CalculateEnergyCostUseCase(),
        ApplyTaxesUseCase(),
    )

    operator fun invoke(appliance: Appliance, settings: EnergySettings): ApplianceCostReport {
        val daily = dailyEnergy(appliance.consumption, appliance.standby)
        val energyByPeriod = periodEnergy(daily, appliance.consumption.daysPerWeek)
        val activeShares = splitByTou.active(appliance.touDistribution, appliance.consumption)
        val standbyShares = splitByTou.standby()

        val breakdowns = energyByPeriod.mapValues { (period, energy) ->
            val activeCost = energyCost(activeShares.split(energy.activeKwh), settings.tariff)
            val standbyCost = energyCost(standbyShares.split(energy.standbyKwh), settings.tariff)
            val taxed = applyTaxes(activeCost + standbyCost, settings.taxes)
            CostBreakdown(
                period = period,
                activeKwh = energy.activeKwh,
                standbyKwh = energy.standbyKwh,
                activeCost = activeCost,
                standbyCost = standbyCost,
                electricityTax = taxed.electricityTax,
                vat = taxed.vat,
                totalCost = taxed.total,
            )
        }
        return ApplianceCostReport(appliance, breakdowns, activeShares)
    }
}

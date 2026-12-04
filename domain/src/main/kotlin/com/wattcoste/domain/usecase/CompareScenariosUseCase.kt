package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Scenario
import com.wattcoste.domain.model.ScenarioComparison
import com.wattcoste.domain.model.ScenarioResult
import javax.inject.Inject

/**
 * Calcula el coste de varios escenarios de uso y marca el más barato (por coste anual con impuestos).
 * Si hay empate, gana el primero de la lista.
 */
class CompareScenariosUseCase @Inject constructor(private val calculateCost: CalculateApplianceCostUseCase) {
    operator fun invoke(scenarios: List<Scenario>, settings: EnergySettings): ScenarioComparison {
        val results = scenarios.map { ScenarioResult(it, calculateCost(it.appliance, settings)) }
        val cheapest = results.indices.minByOrNull { results[it].annualCost } ?: -1
        return ScenarioComparison(results, cheapest)
    }
}

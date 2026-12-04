package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.ModelComparison
import com.wattcoste.domain.model.Period
import com.wattcoste.domain.util.Decimals
import javax.inject.Inject

/**
 * Compara un modelo antiguo con uno nuevo.
 *
 * - Ahorro anual = coste anual del antiguo - coste anual del nuevo (con impuestos).
 * - Periodo de retorno (años) = precio de compra del nuevo / ahorro anual.
 *   Si no hay ahorro (≤ 0) o no se indica precio, el retorno es `null`.
 */
class CompareModelsUseCase @Inject constructor(private val calculateCost: CalculateApplianceCostUseCase) {
    /**
     * @param oldModel aparato actual.
     * @param newModel aparato candidato; su [Appliance.purchasePrice] se usa como precio de compra.
     */
    operator fun invoke(oldModel: Appliance, newModel: Appliance, settings: EnergySettings): ModelComparison {
        val oldReport = calculateCost(oldModel, settings)
        val newReport = calculateCost(newModel, settings)
        val saving = oldReport[Period.YEAR].totalCost - newReport[Period.YEAR].totalCost
        val price = newModel.purchasePrice
        val payback = if (price != null && saving.signum() > 0) Decimals.divide(price, saving) else null
        return ModelComparison(oldReport, newReport, saving, price, payback)
    }
}

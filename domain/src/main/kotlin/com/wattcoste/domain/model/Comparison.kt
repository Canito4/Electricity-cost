package com.wattcoste.domain.model

import java.math.BigDecimal

/**
 * Una variante de uso de un aparato para el comparador (p. ej. "lavadora a 40 °C en punta").
 *
 * @property label nombre que el usuario da al escenario.
 * @property appliance aparato con los parámetros de ese escenario.
 */
data class Scenario(val label: String, val appliance: Appliance)

/** Resultado de un escenario: su informe de coste completo. */
data class ScenarioResult(val scenario: Scenario, val report: ApplianceCostReport) {
    /** Coste anual con impuestos, el valor por el que se ordena y compara. */
    val annualCost: BigDecimal get() = report[Period.YEAR].totalCost
}

/**
 * Comparación de varios escenarios.
 *
 * @property results resultados en el mismo orden en que se pidieron.
 * @property cheapestIndex índice en [results] del escenario más barato al año (-1 si no hay escenarios).
 */
data class ScenarioComparison(val results: List<ScenarioResult>, val cheapestIndex: Int) {
    /** Ahorro anual del escenario más barato frente a cada uno de los demás (0 para el más barato). */
    fun annualSavingVersusCheapest(index: Int): BigDecimal =
        results[index].annualCost - results[cheapestIndex].annualCost
}

/**
 * Comparación de un modelo antiguo frente a uno nuevo.
 *
 * @property oldReport coste del modelo antiguo.
 * @property newReport coste del modelo nuevo.
 * @property annualSaving ahorro anual (antiguo - nuevo, con impuestos). Negativo si el nuevo gasta más.
 * @property purchasePrice precio de compra del modelo nuevo, si se conoce.
 * @property paybackYears años para amortizar la compra: precio / ahorro anual.
 *   `null` si no hay precio o si no hay ahorro (nunca se amortiza).
 */
data class ModelComparison(
    val oldReport: ApplianceCostReport,
    val newReport: ApplianceCostReport,
    val annualSaving: BigDecimal,
    val purchasePrice: BigDecimal?,
    val paybackYears: BigDecimal?,
)

/**
 * Línea de un aparato en el resumen del hogar.
 *
 * @property sharePct porcentaje (0-100) del consumo anual del hogar que representa este aparato.
 */
data class HouseholdItem(val appliance: Appliance, val report: ApplianceCostReport, val sharePct: BigDecimal) {
    val monthlyCost: BigDecimal get() = report[Period.MONTH].totalCost
    val annualCost: BigDecimal get() = report[Period.YEAR].totalCost
    val annualKwh: BigDecimal get() = report[Period.YEAR].totalKwh
}

/**
 * Resumen de todo el hogar.
 *
 * @property items aparatos en el orden original.
 * @property ranking aparatos ordenados de mayor a menor coste anual.
 * @property totalMonthlyCost suma del coste mensual con impuestos.
 * @property totalAnnualCost suma del coste anual con impuestos.
 * @property totalAnnualKwh suma del consumo anual.
 * @property annualCo2Kg emisiones anuales estimadas en kg de CO₂.
 */
data class HouseholdSummary(
    val items: List<HouseholdItem>,
    val ranking: List<HouseholdItem>,
    val totalMonthlyCost: BigDecimal,
    val totalAnnualCost: BigDecimal,
    val totalAnnualKwh: BigDecimal,
    val annualCo2Kg: BigDecimal,
)

/** Precio de la energía en una hora concreta (PVPC). [hour] va de 0 a 23. */
data class HourlyPrice(val hour: Int, val pricePerKwh: BigDecimal)

/**
 * Franja de horas consecutivas más barata.
 *
 * @property startHour hora de inicio (incluida).
 * @property endHourExclusive hora de fin (excluida), p. ej. 3-6 significa de 3:00 a 6:00.
 * @property averagePrice precio medio de la franja en €/kWh.
 */
data class CheapestWindow(val startHour: Int, val endHourExclusive: Int, val averagePrice: BigDecimal)

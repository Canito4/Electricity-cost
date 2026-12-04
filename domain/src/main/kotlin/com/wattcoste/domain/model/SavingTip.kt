package com.wattcoste.domain.model

import java.math.BigDecimal

/**
 * Consejo de ahorro generado a partir de los aparatos del usuario.
 *
 * El dominio solo decide QUÉ consejo dar y con qué datos; la UI lo convierte en texto traducido.
 */
sealed interface SavingTip {
    /** Aparato al que se refiere el consejo. */
    val appliance: Appliance

    /** El standby supone una parte apreciable del coste: conviene desenchufarlo o usar una regleta. */
    data class ReduceStandby(override val appliance: Appliance, val annualStandbyCost: BigDecimal) : SavingTip

    /** Con tarifa 2.0TD, mover el uso a valle ahorraría [estimatedAnnualSaving] € al año. */
    data class ShiftToOffPeak(override val appliance: Appliance, val estimatedAnnualSaving: BigDecimal) : SavingTip

    /** Este aparato concentra [sharePct] % del consumo del hogar. */
    data class TopConsumer(override val appliance: Appliance, val sharePct: BigDecimal) : SavingTip

    /** Climatización: cada grado de diferencia en el termostato cuenta. */
    data class AdjustThermostat(override val appliance: Appliance) : SavingTip

    /** Frigorífico o congelador con un consumo alto: un modelo eficiente podría ahorrar. */
    data class ConsiderEfficientModel(override val appliance: Appliance, val annualKwh: BigDecimal) : SavingTip
}

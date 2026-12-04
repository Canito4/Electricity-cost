package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.HouseholdSummary
import com.wattcoste.domain.model.Period
import com.wattcoste.domain.model.SavingTip
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TouPeriod
import com.wattcoste.domain.util.Decimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Genera consejos de ahorro con reglas sencillas sobre el resumen del hogar.
 *
 * Reglas (umbrales en el `companion object`):
 * - [SavingTip.ReduceStandby]: el standby supone ≥ 10 % del coste anual del aparato.
 * - [SavingTip.ShiftToOffPeak]: tarifa 2.0TD, aparato desplazable y < 80 % de su uso en valle.
 *   El ahorro estimado es lo que costaría su energía activa anual si toda fuese a precio valle.
 * - [SavingTip.TopConsumer]: el aparato que más consume supone ≥ 30 % del consumo del hogar.
 * - [SavingTip.AdjustThermostat]: hay aire acondicionado o radiadores.
 * - [SavingTip.ConsiderEfficientModel]: frigorífico/congelador con más de 300 kWh/año.
 *
 * Los consejos se devuelven ordenados por tipo en el orden anterior.
 */
class GenerateSavingTipsUseCase @Inject constructor(private val applyTaxes: ApplyTaxesUseCase) {
    operator fun invoke(summary: HouseholdSummary, settings: EnergySettings): List<SavingTip> {
        val tips = mutableListOf<SavingTip>()

        for (item in summary.items) {
            val year = item.report[Period.YEAR]
            val standbyWithTaxes = applyTaxes(year.standbyCost, settings.taxes).total
            if (year.totalCost.signum() > 0 &&
                standbyWithTaxes * Decimals.HUNDRED >= year.totalCost * STANDBY_SHARE_THRESHOLD_PCT
            ) {
                tips += SavingTip.ReduceStandby(item.appliance, standbyWithTaxes)
            }
        }

        val tariff = settings.tariff
        if (tariff is Tariff.TimeOfUse) {
            for (item in summary.items) {
                val shares = item.report.activeShares
                if (!item.appliance.category.isShiftable || shares.offPeak >= OFF_PEAK_ENOUGH) continue
                val activeKwh = item.report[Period.YEAR].activeKwh
                val currentPrice = TouPeriod.entries
                    .map { shares.of(it) * tariff.priceFor(it) }
                    .fold(BigDecimal.ZERO, BigDecimal::add)
                val saving = activeKwh * (currentPrice - tariff.offPeakPrice)
                if (saving.signum() > 0) {
                    tips += SavingTip.ShiftToOffPeak(item.appliance, applyTaxes(saving, settings.taxes).total)
                }
            }
        }

        summary.items.maxByOrNull { it.sharePct }?.let { top ->
            if (summary.items.size > 1 && top.sharePct >= TOP_CONSUMER_THRESHOLD_PCT) {
                tips += SavingTip.TopConsumer(top.appliance, top.sharePct)
            }
        }

        summary.items
            .filter { it.appliance.category in CLIMATE_CATEGORIES }
            .forEach { tips += SavingTip.AdjustThermostat(it.appliance) }

        summary.items
            .filter { it.appliance.category in COLD_CATEGORIES && it.annualKwh > FRIDGE_HIGH_KWH }
            .forEach { tips += SavingTip.ConsiderEfficientModel(it.appliance, it.annualKwh) }

        return tips
    }

    private companion object {
        val STANDBY_SHARE_THRESHOLD_PCT = BigDecimal(10)
        val OFF_PEAK_ENOUGH = BigDecimal("0.8")
        val TOP_CONSUMER_THRESHOLD_PCT = BigDecimal(30)
        val FRIDGE_HIGH_KWH = BigDecimal(300)
        val CLIMATE_CATEGORIES = setOf(ApplianceCategory.AIR_CONDITIONER, ApplianceCategory.HEATER)
        val COLD_CATEGORIES = setOf(ApplianceCategory.FRIDGE, ApplianceCategory.FREEZER)
    }
}

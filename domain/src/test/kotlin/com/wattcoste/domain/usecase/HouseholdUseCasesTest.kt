package com.wattcoste.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.TestData
import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.HourlyPrice
import com.wattcoste.domain.model.SavingTip
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class CalculateHouseholdSummaryUseCaseTest {
    private val useCase =
        CalculateHouseholdSummaryUseCase(CalculateApplianceCostUseCase(), CalculateCo2EmissionsUseCase())

    @Test
    fun `totales reparto ranking y CO2`() {
        // A: 1 kWh/día (364 kWh/año, 54,60 €). B: 3 kWh/día (1092 kWh/año, 163,80 €).
        val a = TestData.appliance(powerW = "1000", name = "A")
        val b = TestData.appliance(powerW = "3000", name = "B")

        val summary = useCase(listOf(a, b), TestData.noTaxSettings)

        assertDecimal(summary.totalAnnualKwh, "1456")
        assertDecimal(summary.totalAnnualCost, "218.40")
        assertDecimal(summary.totalMonthlyCost, "18.20")
        assertDecimal(summary.items[0].sharePct, "25")
        assertDecimal(summary.items[1].sharePct, "75")
        assertThat(summary.ranking.map { it.appliance.name }).containsExactly("B", "A").inOrder()
        // 1456 kWh × 0,15 kg/kWh = 218,4 kg.
        assertDecimal(summary.annualCo2Kg, "218.4")
    }

    @Test
    fun `hogar vacio`() {
        val summary = useCase(emptyList(), TestData.defaultSettings)
        assertDecimal(summary.totalAnnualCost, "0")
        assertThat(summary.items).isEmpty()
    }
}

class CalculateCo2EmissionsUseCaseTest {
    @Test
    fun `kg de CO2 es kWh por factor`() {
        assertDecimal(CalculateCo2EmissionsUseCase()(BigDecimal(1000), BigDecimal("0.15")), "150")
        assertDecimal(CalculateCo2EmissionsUseCase()(BigDecimal(1000), BigDecimal("0.25")), "250")
    }
}

class FindCheapestWindowUseCaseTest {
    private val useCase = FindCheapestWindowUseCase()
    private val prices = listOf("0.20", "0.10", "0.05", "0.06", "0.30", "0.04", "0.50")
        .mapIndexed { hour, price -> HourlyPrice(hour, BigDecimal(price)) }

    @Test
    fun `franja de 2 horas mas barata`() {
        val window = useCase(prices, 2)!!
        // 2-4 h: (0,05 + 0,06) / 2 = 0,055.
        assertThat(window.startHour).isEqualTo(2)
        assertThat(window.endHourExclusive).isEqualTo(4)
        assertDecimal(window.averagePrice, "0.055")
    }

    @Test
    fun `franja de 1 hora es la hora mas barata`() {
        assertThat(useCase(prices, 1)!!.startHour).isEqualTo(5)
    }

    @Test
    fun `duracion invalida devuelve null`() {
        assertThat(useCase(prices, 0)).isNull()
        assertThat(useCase(prices, 8)).isNull()
    }

    @Test
    fun `el orden de entrada no importa`() {
        assertThat(useCase(prices.reversed(), 2)!!.startHour).isEqualTo(2)
    }
}

class GenerateSavingTipsUseCaseTest {
    private val summaryUseCase =
        CalculateHouseholdSummaryUseCase(CalculateApplianceCostUseCase(), CalculateCo2EmissionsUseCase())
    private val useCase = GenerateSavingTipsUseCase(ApplyTaxesUseCase())

    @Test
    fun `detecta standby alto y aparato que mas consume`() {
        // Aparato con 10 W de uso 1 h y 5 W de standby 23 h: el standby domina.
        val standbyHeavy = TestData.appliance(
            powerW = "10",
            standby = StandbyUsage(BigDecimal(5), BigDecimal(23)),
            name = "TV",
        )
        val big = TestData.appliance(powerW = "3000", name = "Horno")
        val settings = TestData.defaultSettings
        val tips = useCase(summaryUseCase(listOf(standbyHeavy, big), settings), settings)

        assertThat(tips.filterIsInstance<SavingTip.ReduceStandby>().map { it.appliance.name }).containsExactly("TV")
        assertThat(tips.filterIsInstance<SavingTip.TopConsumer>().single().appliance.name).isEqualTo("Horno")
    }

    @Test
    fun `sugiere mover a valle con tarifa 2_0TD`() {
        val settings = TestData.noTaxSettings.withTariff(
            Tariff.TimeOfUse(BigDecimal("0.20"), BigDecimal("0.14"), BigDecimal("0.09")),
        )
        val washer = TestData.appliance(
            powerW = "1000",
            category = ApplianceCategory.WASHING_MACHINE,
            distribution = TouDistribution.Percentages(BigDecimal(100), BigDecimal.ZERO, BigDecimal.ZERO),
        )
        val tips = useCase(summaryUseCase(listOf(washer), settings), settings)
        val shift = tips.filterIsInstance<SavingTip.ShiftToOffPeak>().single()
        // 364 kWh × (0,20 - 0,09) = 40,04 €.
        assertDecimal(shift.estimatedAnnualSaving, "40.04")
    }

    @Test
    fun `no sugiere mover a valle con tarifa simple`() {
        val washer = TestData.appliance(category = ApplianceCategory.WASHING_MACHINE)
        val tips = useCase(summaryUseCase(listOf(washer), TestData.defaultSettings), TestData.defaultSettings)
        assertThat(tips.filterIsInstance<SavingTip.ShiftToOffPeak>()).isEmpty()
    }

    @Test
    fun `climatizacion y nevera antigua`() {
        val ac = TestData.appliance(category = ApplianceCategory.AIR_CONDITIONER, powerW = "10")
        val fridge = TestData.appliance(
            category = ApplianceCategory.FRIDGE,
            powerW = "200",
            minutes = 1440,
            duty = "50",
        )
        val tips = useCase(summaryUseCase(listOf(ac, fridge), TestData.defaultSettings), TestData.defaultSettings)
        assertThat(tips.filterIsInstance<SavingTip.AdjustThermostat>()).hasSize(1)
        assertThat(tips.filterIsInstance<SavingTip.ConsiderEfficientModel>()).hasSize(1)
    }
}

package com.wattcoste.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.TestData
import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Scenario
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class CompareScenariosUseCaseTest {
    private val useCase = CompareScenariosUseCase(CalculateApplianceCostUseCase())

    private val touNoTax = EnergySettings.of(
        tariff = Tariff.TimeOfUse(BigDecimal("0.20"), BigDecimal("0.14"), BigDecimal("0.09")),
        taxes = TaxConfig(BigDecimal.ZERO, BigDecimal.ZERO),
    )

    @Test
    fun `lavadora a 40 grados en punta frente a 30 grados en valle`() {
        val hot = Scenario(
            "40 °C punta",
            TestData.appliance(
                powerW = "2000",
                duty = "50",
                minutes = 60,
                days = 4,
                distribution = TouDistribution.Percentages(BigDecimal(100), BigDecimal.ZERO, BigDecimal.ZERO),
            ),
        )
        val cold = Scenario(
            "30 °C valle",
            TestData.appliance(
                powerW = "2000",
                duty = "30",
                minutes = 60,
                days = 4,
                distribution = TouDistribution.Percentages(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal(100)),
            ),
        )
        val result = useCase(listOf(hot, cold), touNoTax)

        // 40 °C: 1 kWh × 4 × 52 × 0,20 = 41,60 €; 30 °C: 0,6 kWh × 208 × 0,09 = 11,232 €.
        assertDecimal(result.results[0].annualCost, "41.60")
        assertDecimal(result.results[1].annualCost, "11.232")
        assertThat(result.cheapestIndex).isEqualTo(1)
        assertDecimal(result.annualSavingVersusCheapest(0), "30.368")
        assertDecimal(result.annualSavingVersusCheapest(1), "0")
    }

    @Test
    fun `sin escenarios no hay mas barato`() {
        assertThat(useCase(emptyList(), touNoTax).cheapestIndex).isEqualTo(-1)
    }
}

class CompareModelsUseCaseTest {
    private val useCase = CompareModelsUseCase(CalculateApplianceCostUseCase())

    @Test
    fun `ahorro anual y periodo de retorno de una nevera nueva`() {
        // Vieja: 200 W × 24 h × 50 % = 2,4 kWh/día -> 873,6 kWh/año -> 131,04 €.
        // Nueva: 100 W × 24 h × 50 % = 1,2 kWh/día -> 436,8 kWh/año -> 65,52 €.
        val old = TestData.appliance(powerW = "200", minutes = 1440, duty = "50")
        val new = TestData.appliance(powerW = "100", minutes = 1440, duty = "50", price = "655.20")

        val result = useCase(old, new, TestData.noTaxSettings)

        assertDecimal(result.annualSaving, "65.52")
        // Retorno = 655,20 / 65,52 = 10 años.
        assertDecimal(result.paybackYears!!, "10")
    }

    @Test
    fun `si el nuevo no ahorra no hay retorno`() {
        val old = TestData.appliance(powerW = "100")
        val new = TestData.appliance(powerW = "200", price = "500")
        val result = useCase(old, new, TestData.noTaxSettings)
        assertThat(result.annualSaving.signum()).isLessThan(0)
        assertThat(result.paybackYears).isNull()
    }

    @Test
    fun `sin precio de compra no hay retorno pero si ahorro`() {
        val result =
            useCase(TestData.appliance(powerW = "200"), TestData.appliance(powerW = "100"), TestData.noTaxSettings)
        assertThat(result.annualSaving.signum()).isGreaterThan(0)
        assertThat(result.paybackYears).isNull()
    }
}

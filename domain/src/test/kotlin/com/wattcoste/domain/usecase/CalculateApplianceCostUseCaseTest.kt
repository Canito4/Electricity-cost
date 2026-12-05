package com.wattcoste.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.TestData
import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Period
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal
import java.math.RoundingMode
import org.junit.jupiter.api.Test

class CalculateApplianceCostUseCaseTest {
    private val useCase = CalculateApplianceCostUseCase()

    @Test
    fun `ejemplo del enunciado 2000 W 1 h 100 % a 0,15 con impuestos por defecto`() {
        val report = useCase(TestData.appliance(powerW = "2000", minutes = 60), TestData.defaultSettings)
        val day = report[Period.DAY]

        assertDecimal(day.totalKwh, "2")
        assertDecimal(day.activeCost, "0.30")
        // 0,30 × 1,0511269632 × 1,21 = 0,3815590876 € (el enunciado decía 0,3812; con sus fórmulas es 0,3816).
        assertDecimal(day.totalCost, "0.3815590876", scale = 10)
        // En pantalla se redondea a 2 decimales: 0,38 €.
        assertThat(day.totalCost.setScale(2, RoundingMode.HALF_UP)).isEqualTo(BigDecimal("0.38"))
    }

    @Test
    fun `todos los periodos derivan de la semana`() {
        val report = useCase(TestData.appliance(powerW = "1000", minutes = 60, days = 5), TestData.noTaxSettings)
        // 1 kWh × 5 días = 5 kWh/semana; 0,75 €/semana.
        assertDecimal(report[Period.WEEK].totalKwh, "5")
        assertDecimal(report[Period.WEEK].totalCost, "0.75")
        // Mes = 5 × 52 / 12 = 21,6667 kWh; 3,25 €.
        assertDecimal(report[Period.MONTH].totalKwh, "21.6667")
        assertDecimal(report[Period.MONTH].totalCost, "3.25")
        // Año = 260 kWh; 39 €.
        assertDecimal(report[Period.YEAR].totalKwh, "260")
        assertDecimal(report[Period.YEAR].totalCost, "39")
    }

    @Test
    fun `desglose en energia standby e impuestos`() {
        // TV: 100 W × 4 h = 0,4 kWh; standby 0,5 W × 20 h = 0,01 kWh.
        val appliance = TestData.appliance(
            powerW = "100",
            minutes = 240,
            standby = StandbyUsage(BigDecimal("0.5"), BigDecimal(20)),
        )
        val day = useCase(appliance, TestData.defaultSettings)[Period.DAY]
        assertDecimal(day.activeCost, "0.06") // 0,4 × 0,15
        assertDecimal(day.standbyCost, "0.0015") // 0,01 × 0,15
        val base = BigDecimal("0.0615")
        assertDecimal(
            day.totalCost,
            (base * BigDecimal("1.0511269632") * BigDecimal("1.21")).toPlainString(),
            scale = 10,
        )
        assertDecimal(day.activeCost + day.standbyCost + day.taxes, day.totalCost.toPlainString(), scale = 10)
    }

    @Test
    fun `con tarifa 2_0TD se aplica el precio de cada tramo`() {
        val settings = EnergySettings.of(
            tariff = Tariff.TimeOfUse(BigDecimal("0.20"), BigDecimal("0.14"), BigDecimal("0.09")),
            taxes = TaxConfig(BigDecimal.ZERO, BigDecimal.ZERO),
        )
        // Lavadora 2 kWh/día 100 % en valle -> 0,18 €; 100 % en punta -> 0,40 €.
        val offPeak = TestData.appliance(
            distribution = TouDistribution.Percentages(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal(100)),
        )
        val peak = TestData.appliance(
            distribution = TouDistribution.Percentages(BigDecimal(100), BigDecimal.ZERO, BigDecimal.ZERO),
        )
        assertDecimal(useCase(offPeak, settings)[Period.DAY].totalCost, "0.18")
        assertDecimal(useCase(peak, settings)[Period.DAY].totalCost, "0.40")
    }

    @Test
    fun `cambiar la tarifa cambia el coste`() {
        val appliance = TestData.appliance()
        val cheap = useCase(appliance, TestData.noTaxSettings.withTariff(Tariff.Simple(BigDecimal("0.10"))))
        val expensive = useCase(appliance, TestData.noTaxSettings.withTariff(Tariff.Simple(BigDecimal("0.20"))))
        assertDecimal(cheap[Period.DAY].totalCost, "0.20")
        assertDecimal(expensive[Period.DAY].totalCost, "0.40")
    }
}

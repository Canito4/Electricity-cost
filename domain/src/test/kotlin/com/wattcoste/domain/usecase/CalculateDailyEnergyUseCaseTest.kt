package com.wattcoste.domain.usecase

import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.StandbyUsage
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class CalculateDailyEnergyUseCaseTest {
    private val useCase = CalculateDailyEnergyUseCase()

    @Test
    fun `2000 W durante 1 h al 100 % consume 2 kWh`() {
        val result = useCase(Consumption.ByPower(BigDecimal(2000), 60, 7, BigDecimal(100)), StandbyUsage.NONE)
        assertDecimal(result.activeKwh, "2")
        assertDecimal(result.standbyKwh, "0")
    }

    @Test
    fun `nevera de 150 W 24 h con ciclo del 35 % consume 1,26 kWh al dia`() {
        val result = useCase(Consumption.ByPower(BigDecimal(150), 24 * 60, 7, BigDecimal(35)), StandbyUsage.NONE)
        assertDecimal(result.activeKwh, "1.26")
    }

    @Test
    fun `los minutos se convierten en fraccion de hora`() {
        // 1000 W × 1 h 30 min = 1,5 kWh; 1200 W × 20 min = 0,4 kWh.
        assertDecimal(useCase(Consumption.ByPower(BigDecimal(1000), 90, 7), StandbyUsage.NONE).activeKwh, "1.5")
        assertDecimal(useCase(Consumption.ByPower(BigDecimal(1200), 20, 7), StandbyUsage.NONE).activeKwh, "0.4")
    }

    @Test
    fun `el standby se calcula con su potencia y sus horas`() {
        // 2 W × 20 h = 0,04 kWh.
        val result = useCase(
            Consumption.ByPower(BigDecimal(100), 0, 7),
            StandbyUsage(BigDecimal(2), BigDecimal(20)),
        )
        assertDecimal(result.activeKwh, "0")
        assertDecimal(result.standbyKwh, "0.04")
        assertDecimal(result.totalKwh, "0.04")
    }

    @Test
    fun `con etiqueta energetica el consumo diario es kWh anuales entre 365`() {
        val result = useCase(Consumption.ByEnergyLabel(BigDecimal(365)), StandbyUsage.NONE)
        assertDecimal(result.activeKwh, "1")
        val fridge = useCase(Consumption.ByEnergyLabel(BigDecimal(250)), StandbyUsage.NONE)
        assertDecimal(fridge.activeKwh, "0.684932", scale = 6)
    }
}

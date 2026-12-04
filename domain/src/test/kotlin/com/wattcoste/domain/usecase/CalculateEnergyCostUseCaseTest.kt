package com.wattcoste.domain.usecase

import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TouPeriod
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class CalculateEnergyCostUseCaseTest {
    private val useCase = CalculateEnergyCostUseCase()
    private val tou = Tariff.TimeOfUse(BigDecimal("0.20"), BigDecimal("0.14"), BigDecimal("0.09"))

    @Test
    fun `tarifa simple multiplica kWh por precio`() {
        val cost =
            useCase(
                mapOf(TouPeriod.PEAK to BigDecimal(1), TouPeriod.OFF_PEAK to BigDecimal(1)),
                Tariff.Simple(BigDecimal("0.15")),
            )
        assertDecimal(cost, "0.30")
    }

    @Test
    fun `tarifa 2_0TD suma kWh por precio de cada tramo`() {
        // 1 × 0,20 + 2 × 0,14 + 3 × 0,09 = 0,75.
        val cost = useCase(
            mapOf(
                TouPeriod.PEAK to BigDecimal(1),
                TouPeriod.FLAT to BigDecimal(2),
                TouPeriod.OFF_PEAK to BigDecimal(3),
            ),
            tou,
        )
        assertDecimal(cost, "0.75")
    }

    @Test
    fun `sin consumo el coste es cero`() {
        assertDecimal(useCase(emptyMap(), tou), "0")
    }
}

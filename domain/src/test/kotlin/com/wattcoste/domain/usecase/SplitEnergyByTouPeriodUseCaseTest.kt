package com.wattcoste.domain.usecase

import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class SplitEnergyByTouPeriodUseCaseTest {
    private val useCase = SplitEnergyByTouPeriodUseCase()
    private fun usage(minutes: Int, days: Int) = Consumption.ByPower(BigDecimal(1000), minutes, days)

    @Test
    fun `porcentajes del usuario se convierten en fracciones`() {
        val shares = useCase.active(
            TouDistribution.Percentages(BigDecimal(20), BigDecimal(30), BigDecimal(50)),
            usage(60, 7),
        )
        assertDecimal(shares.peak, "0.2")
        assertDecimal(shares.flat, "0.3")
        assertDecimal(shares.offPeak, "0.5")
    }

    @Test
    fun `hora de inicio en dias laborables reparte por tramos`() {
        // De 9:00 a 11:00 en laborable: 1 h llano + 1 h punta.
        val shares = useCase.active(TouDistribution.StartHour(9), usage(120, 5))
        assertDecimal(shares.peak, "0.5")
        assertDecimal(shares.flat, "0.5")
        assertDecimal(shares.offPeak, "0")
    }

    @Test
    fun `uso que cruza la medianoche continua a las 0 h`() {
        // De 23:00 a 1:00: 1 h llano (23 h) + 1 h valle (0 h).
        val shares = useCase.active(TouDistribution.StartHour(23), usage(120, 5))
        assertDecimal(shares.flat, "0.5")
        assertDecimal(shares.offPeak, "0.5")
    }

    @Test
    fun `los dias por encima de 5 van a valle por ser fin de semana`() {
        // Punta los 5 laborables (5/7) y valle los 2 días de fin de semana (2/7).
        val shares = useCase.active(TouDistribution.StartHour(19), usage(60, 7))
        assertDecimal(shares.peak, "0.714286", scale = 6)
        assertDecimal(shares.flat, "0")
        assertDecimal(shares.offPeak, "0.285714", scale = 6)
    }

    @Test
    fun `con etiqueta energetica se supone una hora desde el inicio`() {
        val shares = useCase.active(TouDistribution.StartHour(3), Consumption.ByEnergyLabel(BigDecimal(100)))
        // 5/7 laborable en valle (3 h) + 2/7 fin de semana en valle.
        assertDecimal(shares.offPeak, "1")
    }

    @Test
    fun `standby se reparte segun las horas semanales de cada tramo`() {
        val shares = useCase.standby()
        assertDecimal(shares.peak, "0.238095", scale = 6) // 40/168
        assertDecimal(shares.flat, "0.238095", scale = 6) // 40/168
        assertDecimal(shares.offPeak, "0.523810", scale = 6) // 88/168
        assertDecimal(shares.peak + shares.flat + shares.offPeak, "1")
    }
}

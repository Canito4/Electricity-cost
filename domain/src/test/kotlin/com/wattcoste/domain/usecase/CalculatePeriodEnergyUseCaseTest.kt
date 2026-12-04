package com.wattcoste.domain.usecase

import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.DailyEnergy
import com.wattcoste.domain.model.Period
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class CalculatePeriodEnergyUseCaseTest {
    private val useCase = CalculatePeriodEnergyUseCase()

    @Test
    fun `semana mes y año a partir de un dia de uso`() {
        // 1 kWh activo/día, 4 días/semana; 0,1 kWh de standby todos los días.
        val result = useCase(DailyEnergy(BigDecimal.ONE, BigDecimal("0.1")), daysPerWeek = 4)

        assertDecimal(result.getValue(Period.DAY).activeKwh, "1")
        assertDecimal(result.getValue(Period.DAY).standbyKwh, "0.1")

        // Semana: activo × 4 = 4; standby × 7 = 0,7.
        assertDecimal(result.getValue(Period.WEEK).activeKwh, "4")
        assertDecimal(result.getValue(Period.WEEK).standbyKwh, "0.7")

        // Mes = semana × 52 / 12: 17,3333 y 3,0333.
        assertDecimal(result.getValue(Period.MONTH).activeKwh, "17.3333")
        assertDecimal(result.getValue(Period.MONTH).standbyKwh, "3.0333")

        // Año = semana × 52: 208 y 36,4.
        assertDecimal(result.getValue(Period.YEAR).activeKwh, "208")
        assertDecimal(result.getValue(Period.YEAR).standbyKwh, "36.4")
        assertDecimal(result.getValue(Period.YEAR).totalKwh, "244.4")
    }

    @Test
    fun `uso diario los 7 dias`() {
        val result = useCase(DailyEnergy(BigDecimal(2), BigDecimal.ZERO), daysPerWeek = 7)
        assertDecimal(result.getValue(Period.WEEK).totalKwh, "14")
        assertDecimal(result.getValue(Period.YEAR).totalKwh, "728")
    }
}

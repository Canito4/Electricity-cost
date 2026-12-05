package com.wattcoste.domain.usecase

import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.TaxConfig
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class ApplyTaxesUseCaseTest {
    private val useCase = ApplyTaxesUseCase()

    @Test
    fun `IE sobre la energia e IVA sobre la suma con valores por defecto`() {
        val result = useCase(BigDecimal("0.30"), TaxConfig())
        // IE = 0,30 × 5,11269632 % = 0,015338089
        assertDecimal(result.electricityTax, "0.015338089", scale = 9)
        // IVA = (0,30 + 0,015338089) × 21 % = 0,066220999
        assertDecimal(result.vat, "0.066220999", scale = 9)
        // Total = 0,30 × 1,0511269632 × 1,21 = 0,3815590876
        assertDecimal(result.total, "0.3815590876", scale = 10)
        assertDecimal(result.taxes, "0.0815590876", scale = 10)
    }

    @Test
    fun `impuestos a cero dejan la base igual`() {
        val result = useCase(BigDecimal("10"), TaxConfig(BigDecimal.ZERO, BigDecimal.ZERO))
        assertDecimal(result.total, "10")
    }

    @Test
    fun `impuestos personalizados`() {
        // 100 × 1,05 × 1,10 = 115,5
        val result = useCase(BigDecimal(100), TaxConfig(BigDecimal(5), BigDecimal(10)))
        assertDecimal(result.electricityTax, "5")
        assertDecimal(result.vat, "10.5")
        assertDecimal(result.total, "115.5")
    }
}

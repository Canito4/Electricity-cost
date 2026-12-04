package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.model.TaxedAmount
import com.wattcoste.domain.util.Decimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Aplica los impuestos al coste de la energía.
 *
 * Fórmula: coste_total = coste_energía × (1 + IE) × (1 + IVA).
 * El impuesto eléctrico (IE) se calcula sobre la energía y el IVA sobre energía + IE.
 */
class ApplyTaxesUseCase @Inject constructor() {
    operator fun invoke(energyCost: BigDecimal, taxes: TaxConfig): TaxedAmount {
        val electricityTax = energyCost * Decimals.percentToFraction(taxes.electricityTaxPct)
        val subtotal = energyCost + electricityTax
        val vat = subtotal * Decimals.percentToFraction(taxes.vatPct)
        return TaxedAmount(
            base = energyCost,
            electricityTax = electricityTax,
            vat = vat,
            total = subtotal + vat,
        )
    }
}

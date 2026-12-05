package com.wattcoste.domain.model

import java.math.BigDecimal

/**
 * Precios de la energía leídos del texto de una factura. Cualquier valor puede faltar si no se ha
 * encontrado; el usuario los revisa y completa antes de guardarlos.
 *
 * @property simplePrice precio único en €/kWh (sin impuestos).
 * @property peakPrice precio de punta (P1).
 * @property flatPrice precio de llano (P2).
 * @property offPeakPrice precio de valle (P3).
 */
data class BillReading(
    val simplePrice: BigDecimal? = null,
    val peakPrice: BigDecimal? = null,
    val flatPrice: BigDecimal? = null,
    val offPeakPrice: BigDecimal? = null,
) {
    /** `true` si no se ha encontrado ningún precio. */
    val isEmpty: Boolean
        get() = simplePrice == null && peakPrice == null && flatPrice == null && offPeakPrice == null

    /** `true` si hay al menos un precio por tramo. */
    val hasPeriodPrices: Boolean
        get() = peakPrice != null || flatPrice != null || offPeakPrice != null

    /**
     * Modo de tarifa que propone la app: por tramos si la factura trae precios de tramo distintos y,
     * si no, precio único.
     */
    val suggestedMode: TariffMode
        get() {
            val periods = listOfNotNull(peakPrice, flatPrice, offPeakPrice)
            val allEqual = periods.size == 3 && periods.all { it.compareTo(periods.first()) == 0 }
            return if (hasPeriodPrices && !allEqual) TariffMode.TIME_OF_USE else TariffMode.SIMPLE
        }
}

package com.wattcoste.domain.tariff

import com.wattcoste.domain.model.Tariff
import java.time.YearMonth

/**
 * Tarifa típica del mercado español que el usuario puede elegir para rellenar sus precios.
 *
 * Son precios ORIENTATIVOS de la energía (sin impuestos) en la fecha [referenceMonth]: no
 * corresponden a ninguna oferta concreta, cambian a menudo y el usuario debe comprobarlos con su
 * factura. El nombre y la descripción visibles están en `strings.xml` con las claves
 * `tariff_preset_<id>` y `tariff_preset_<id>_desc`.
 *
 * @property id identificador estable.
 * @property tariff precios de la tarifa (único o por tramos 2.0TD).
 * @property referenceMonth mes en que se tomaron los precios de referencia.
 */
data class TariffPreset(val id: String, val tariff: Tariff, val referenceMonth: YearMonth) {
    /**
     * `true` si han pasado más de [maxAgeMonths] meses desde [referenceMonth] hasta [today], en
     * cuyo caso la UI avisa de que los precios pueden estar desactualizados.
     */
    fun isOutdated(today: YearMonth, maxAgeMonths: Long = MAX_AGE_MONTHS): Boolean =
        referenceMonth.plusMonths(maxAgeMonths).isBefore(today)

    companion object {
        /** Antigüedad a partir de la cual se avisa de que los precios pueden haber cambiado. */
        const val MAX_AGE_MONTHS: Long = 6
    }
}

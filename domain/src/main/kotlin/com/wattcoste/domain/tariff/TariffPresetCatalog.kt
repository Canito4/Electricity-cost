package com.wattcoste.domain.tariff

import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.util.bd
import java.time.YearMonth

/**
 * Tarifas típicas para ayudar al usuario a rellenar los precios de Ajustes.
 *
 * Los precios son orientativos (energía sin impuestos, €/kWh), se basan en los rangos publicados
 * por comparadores en noviembre de 2026 y no corresponden a ninguna comercializadora concreta.
 * Para actualizarlos basta con cambiar los valores y [REFERENCE_MONTH].
 */
object TariffPresetCatalog {
    /** Mes de referencia de todos los precios del catálogo. */
    val REFERENCE_MONTH: YearMonth = YearMonth.of(2026, 11)

    val all: List<TariffPreset> = listOf(
        // Precio único: ofertas de mercado libre con el mismo precio a todas horas.
        TariffPreset("fixed_low", Tariff.Simple("0.10".bd), REFERENCE_MONTH),
        TariffPreset("fixed_mid", Tariff.Simple("0.13".bd), REFERENCE_MONTH),
        TariffPreset("fixed_high", Tariff.Simple("0.16".bd), REFERENCE_MONTH),
        // PVPC: el precio cambia cada hora; aquí se usa la media aproximada del mes de referencia.
        TariffPreset("pvpc_average", Tariff.Simple("0.18".bd), REFERENCE_MONTH),
        // 2.0TD con discriminación horaria típica de mercado libre.
        TariffPreset(
            "tou_typical",
            Tariff.TimeOfUse(peakPrice = "0.20".bd, flatPrice = "0.15".bd, offPeakPrice = "0.09".bd),
            REFERENCE_MONTH,
        ),
        // 2.0TD pensada para cargar el coche por la noche: valle muy barato y punta cara.
        TariffPreset(
            "tou_night",
            Tariff.TimeOfUse(peakPrice = "0.24".bd, flatPrice = "0.14".bd, offPeakPrice = "0.06".bd),
            REFERENCE_MONTH,
        ),
    )

    fun byId(id: String): TariffPreset? = all.firstOrNull { it.id == id }
}

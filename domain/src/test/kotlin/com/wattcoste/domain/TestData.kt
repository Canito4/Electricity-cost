package com.wattcoste.domain

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal
import java.math.RoundingMode

/** Datos y utilidades compartidas por los tests del dominio. */
object TestData {
    /** Ajustes del enunciado: 0,15 €/kWh con IE e IVA por defecto. */
    val defaultSettings = EnergySettings.of(
        tariff = Tariff.Simple(BigDecimal("0.15")),
        taxes = TaxConfig(),
    )

    /** Ajustes sin impuestos, para comprobar solo la parte de energía. */
    val noTaxSettings = EnergySettings.of(
        tariff = Tariff.Simple(BigDecimal("0.15")),
        taxes = TaxConfig(BigDecimal.ZERO, BigDecimal.ZERO),
    )

    /** Aparato sencillo por potencia. */
    fun appliance(
        powerW: String = "2000",
        minutes: Int = 60,
        days: Int = 7,
        duty: String = "100",
        standby: StandbyUsage = StandbyUsage.NONE,
        distribution: TouDistribution = TouDistribution.DEFAULT,
        category: ApplianceCategory = ApplianceCategory.OTHER,
        price: String? = null,
        name: String = "Test",
    ) = Appliance(
        name = name,
        category = category,
        consumption = Consumption.ByPower(BigDecimal(powerW), minutes, days, BigDecimal(duty)),
        standby = standby,
        touDistribution = distribution,
        purchasePrice = price?.let(::BigDecimal),
    )
}

/** Compara dos decimales tras redondear [actual] a [scale] decimales (HALF_UP). */
fun assertDecimal(actual: BigDecimal, expected: String, scale: Int = 4) {
    assertThat(
        actual.setScale(scale, RoundingMode.HALF_UP),
    ).isEqualTo(BigDecimal(expected).setScale(scale, RoundingMode.HALF_UP))
}

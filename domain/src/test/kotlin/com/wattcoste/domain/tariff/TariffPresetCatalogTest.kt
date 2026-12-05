package com.wattcoste.domain.tariff

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.TouPeriod
import java.math.BigDecimal
import java.time.YearMonth
import org.junit.jupiter.api.Test

class TariffPresetCatalogTest {
    @Test
    fun `hay tarifas de precio unico y por tramos con ids unicos`() {
        val all = TariffPresetCatalog.all
        assertThat(all.map { it.id }).containsNoDuplicates()
        assertThat(all.any { it.tariff is Tariff.Simple }).isTrue()
        assertThat(all.any { it.tariff is Tariff.TimeOfUse }).isTrue()
    }

    @Test
    fun `todos los precios son positivos y razonables y tienen fecha`() {
        TariffPresetCatalog.all.forEach { preset ->
            TouPeriod.entries.forEach { period ->
                val price = preset.tariff.priceFor(period)
                assertThat(price).isGreaterThan(BigDecimal.ZERO)
                assertThat(price).isLessThan(BigDecimal.ONE)
            }
            assertThat(preset.referenceMonth).isEqualTo(TariffPresetCatalog.REFERENCE_MONTH)
        }
    }

    @Test
    fun `en las tarifas por tramos la punta es la mas cara y el valle el mas barato`() {
        TariffPresetCatalog.all.map { it.tariff }.filterIsInstance<Tariff.TimeOfUse>().forEach {
            assertThat(it.peakPrice).isGreaterThan(it.flatPrice)
            assertThat(it.flatPrice).isGreaterThan(it.offPeakPrice)
        }
    }

    @Test
    fun `aplicar una tarifa por tramos cambia el modo y conserva los impuestos`() {
        val preset = TariffPresetCatalog.byId("tou_typical")!!
        val settings = EnergySettings().withTariff(preset.tariff)
        assertThat(settings.tariffMode).isEqualTo(TariffMode.TIME_OF_USE)
        assertThat(settings.touTariff).isEqualTo(preset.tariff)
        assertThat(settings.taxes).isEqualTo(EnergySettings().taxes)
    }

    @Test
    fun `avisa de que esta desactualizada pasados 6 meses`() {
        val preset = TariffPresetCatalog.byId("fixed_mid")!!.copy(referenceMonth = YearMonth.of(2026, 11))
        assertThat(preset.isOutdated(YearMonth.of(2026, 12))).isFalse()
        assertThat(preset.isOutdated(YearMonth.of(2027, 5))).isFalse()
        assertThat(preset.isOutdated(YearMonth.of(2027, 6))).isTrue()
    }

    @Test
    fun `id desconocido devuelve null`() {
        assertThat(TariffPresetCatalog.byId("no_existe")).isNull()
    }
}

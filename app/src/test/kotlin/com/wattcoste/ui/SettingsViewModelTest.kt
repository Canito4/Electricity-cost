package com.wattcoste.ui

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.tariff.TariffPresetCatalog
import com.wattcoste.ui.settings.SettingsViewModel
import java.math.BigDecimal
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Elegir una tarifa típica en Ajustes. */
@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @Before
    fun setUp() {
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun applyingPresetSavesItsPricesAndKeepsTaxes() {
        val taxes = TaxConfig(BigDecimal("3"), BigDecimal("10"))
        val repository = FakeSettingsRepository(EnergySettings(taxes = taxes))
        val vm = SettingsViewModel(repository)
        val preset = TariffPresetCatalog.byId("tou_typical")!!

        vm.applyPreset(preset)

        assertThat(repository.state.value.tariffMode).isEqualTo(TariffMode.TIME_OF_USE)
        assertThat(repository.state.value.touTariff).isEqualTo(preset.tariff)
        assertThat(repository.state.value.taxes).isEqualTo(taxes)
        val form = vm.uiState.value.form
        assertThat(form.mode).isEqualTo(TariffMode.TIME_OF_USE)
        assertThat(form.peakPrice).isEqualTo("0,2")
        assertThat(form.offPeakPrice).isEqualTo("0,09")
    }

    @Test
    fun refreshShowsPricesSavedFromAnotherScreen() {
        val repository = FakeSettingsRepository()
        val vm = SettingsViewModel(repository)

        repository.state.value = EnergySettings().withTariff(TariffPresetCatalog.byId("fixed_low")!!.tariff)
        vm.refresh()

        assertThat(vm.uiState.value.form.simplePrice).isEqualTo("0,1")
    }
}

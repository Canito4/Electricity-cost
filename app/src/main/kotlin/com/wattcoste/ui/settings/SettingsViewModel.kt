package com.wattcoste.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.repository.SettingsRepository
import com.wattcoste.domain.tariff.TariffPreset
import com.wattcoste.domain.util.Decimals
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Campos editables de Ajustes (texto tal cual lo escribe el usuario). */
data class SettingsForm(
    val mode: TariffMode = TariffMode.SIMPLE,
    val simplePrice: String = "",
    val peakPrice: String = "",
    val flatPrice: String = "",
    val offPeakPrice: String = "",
    val electricityTax: String = "",
    val vat: String = "",
    val co2: String = "",
)

/** Campos de Ajustes, para marcar cuáles tienen un valor no válido. */
enum class SettingsField { SIMPLE_PRICE, PEAK_PRICE, FLAT_PRICE, OFF_PEAK_PRICE, ELECTRICITY_TAX, VAT, CO2 }

data class SettingsUiState(
    val form: SettingsForm = SettingsForm(),
    val invalid: Set<SettingsField> = emptySet(),
    val loaded: Boolean = false,
)

/**
 * ViewModel de Ajustes. Cada cambio válido se guarda al momento, de modo que todos los costes de la
 * app se recalculan sin pulsar ningún botón. Los valores no válidos se marcan y no se guardan.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(private val repository: SettingsRepository) : ViewModel() {

    private val separator = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        refresh()
    }

    /**
     * Vuelve a leer los ajustes guardados. Se llama al entrar en la pantalla, para mostrar los
     * precios guardados desde otra pantalla (p. ej. «Leer factura»).
     */
    fun refresh() {
        viewModelScope.launch { load(repository.settings.first()) }
    }

    /** Aplica una tarifa típica: cambia el modo y los precios y conserva impuestos y CO₂. */
    fun applyPreset(preset: TariffPreset) {
        viewModelScope.launch {
            val updated = repository.settings.first().withTariff(preset.tariff)
            repository.update(updated)
            load(updated)
        }
    }

    /** El usuario ha cambiado un campo: se valida y, si todo es correcto, se guarda. */
    fun onFormChange(form: SettingsForm) {
        val invalid = buildSet {
            fun check(field: SettingsField, text: String) {
                val value = Decimals.parseOrNull(text)
                if (value == null || value.signum() < 0) add(field)
            }
            check(SettingsField.SIMPLE_PRICE, form.simplePrice)
            check(SettingsField.PEAK_PRICE, form.peakPrice)
            check(SettingsField.FLAT_PRICE, form.flatPrice)
            check(SettingsField.OFF_PEAK_PRICE, form.offPeakPrice)
            check(SettingsField.ELECTRICITY_TAX, form.electricityTax)
            check(SettingsField.VAT, form.vat)
            check(SettingsField.CO2, form.co2)
        }
        _uiState.update { it.copy(form = form, invalid = invalid) }
        if (invalid.isEmpty()) {
            viewModelScope.launch { repository.update(form.toSettings()) }
        }
    }

    /** Vuelve a los valores de ejemplo. */
    fun reset() {
        viewModelScope.launch {
            val defaults = EnergySettings()
            repository.update(defaults)
            load(defaults)
        }
    }

    private fun load(settings: EnergySettings) {
        fun BigDecimal.text() = stripTrailingZeros().toPlainString().replace('.', separator)
        _uiState.value = SettingsUiState(
            form = SettingsForm(
                mode = settings.tariffMode,
                simplePrice = settings.simpleTariff.pricePerKwh.text(),
                peakPrice = settings.touTariff.peakPrice.text(),
                flatPrice = settings.touTariff.flatPrice.text(),
                offPeakPrice = settings.touTariff.offPeakPrice.text(),
                electricityTax = settings.taxes.electricityTaxPct.text(),
                vat = settings.taxes.vatPct.text(),
                co2 = settings.co2KgPerKwh.text(),
            ),
            loaded = true,
        )
    }

    private fun SettingsForm.toSettings(): EnergySettings {
        fun String.bd() = Decimals.parseOrNull(this)!!
        return EnergySettings(
            tariffMode = mode,
            simpleTariff = Tariff.Simple(simplePrice.bd()),
            touTariff = Tariff.TimeOfUse(peakPrice.bd(), flatPrice.bd(), offPeakPrice.bd()),
            taxes = TaxConfig(electricityTax.bd(), vat.bd()),
            co2KgPerKwh = co2.bd(),
        )
    }
}

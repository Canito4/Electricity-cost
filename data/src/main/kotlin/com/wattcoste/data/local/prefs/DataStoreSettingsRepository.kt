package com.wattcoste.data.local.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.repository.SettingsRepository
import java.math.BigDecimal
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementación de [SettingsRepository] con DataStore Preferences.
 *
 * Todos los valores se guardan como texto para conservar la precisión de [BigDecimal]. Si una clave
 * no existe o no se puede leer, se usa el valor por defecto de [EnergySettings].
 */
class DataStoreSettingsRepository @Inject constructor(private val dataStore: DataStore<Preferences>) :
    SettingsRepository {

    override val settings: Flow<EnergySettings> = dataStore.data.map { it.toSettings() }

    override suspend fun update(settings: EnergySettings) {
        dataStore.edit { prefs ->
            prefs[Keys.TARIFF_MODE] = settings.tariffMode.name
            prefs[Keys.SIMPLE_PRICE] = settings.simpleTariff.pricePerKwh.toPlainString()
            prefs[Keys.PEAK_PRICE] = settings.touTariff.peakPrice.toPlainString()
            prefs[Keys.FLAT_PRICE] = settings.touTariff.flatPrice.toPlainString()
            prefs[Keys.OFF_PEAK_PRICE] = settings.touTariff.offPeakPrice.toPlainString()
            prefs[Keys.ELECTRICITY_TAX] = settings.taxes.electricityTaxPct.toPlainString()
            prefs[Keys.VAT] = settings.taxes.vatPct.toPlainString()
            prefs[Keys.CO2] = settings.co2KgPerKwh.toPlainString()
        }
    }

    private fun Preferences.toSettings(): EnergySettings {
        val defaults = EnergySettings()
        fun decimal(key: Preferences.Key<String>, default: BigDecimal) = this[key]?.toBigDecimalOrNull() ?: default
        return EnergySettings(
            tariffMode = TariffMode.entries.firstOrNull { it.name == this[Keys.TARIFF_MODE] } ?: defaults.tariffMode,
            simpleTariff = Tariff.Simple(decimal(Keys.SIMPLE_PRICE, defaults.simpleTariff.pricePerKwh)),
            touTariff = Tariff.TimeOfUse(
                peakPrice = decimal(Keys.PEAK_PRICE, defaults.touTariff.peakPrice),
                flatPrice = decimal(Keys.FLAT_PRICE, defaults.touTariff.flatPrice),
                offPeakPrice = decimal(Keys.OFF_PEAK_PRICE, defaults.touTariff.offPeakPrice),
            ),
            taxes = TaxConfig(
                electricityTaxPct = decimal(Keys.ELECTRICITY_TAX, defaults.taxes.electricityTaxPct),
                vatPct = decimal(Keys.VAT, defaults.taxes.vatPct),
            ),
            co2KgPerKwh = decimal(Keys.CO2, defaults.co2KgPerKwh),
        )
    }

    /** Claves de las preferencias. No cambiarlas: se perderían los ajustes guardados. */
    private object Keys {
        val TARIFF_MODE = stringPreferencesKey("tariff_mode")
        val SIMPLE_PRICE = stringPreferencesKey("simple_price")
        val PEAK_PRICE = stringPreferencesKey("peak_price")
        val FLAT_PRICE = stringPreferencesKey("flat_price")
        val OFF_PEAK_PRICE = stringPreferencesKey("off_peak_price")
        val ELECTRICITY_TAX = stringPreferencesKey("electricity_tax_pct")
        val VAT = stringPreferencesKey("vat_pct")
        val CO2 = stringPreferencesKey("co2_kg_per_kwh")
    }
}

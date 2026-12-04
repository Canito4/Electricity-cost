package com.wattcoste.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.google.common.truth.Truth.assertThat
import com.wattcoste.data.local.prefs.DataStoreSettingsRepository
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.TaxConfig
import java.math.BigDecimal
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Comprueba los valores por defecto y que los ajustes se guardan con precisión. */
class DataStoreSettingsRepositoryTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private val scope = TestScope(UnconfinedTestDispatcher())
    private val repository by lazy {
        DataStoreSettingsRepository(
            PreferenceDataStoreFactory.create(scope = scope.backgroundScope) {
                tmp.newFile("settings.preferences_pb").also { it.delete() }
            },
        )
    }

    @Test
    fun defaultsWhenEmpty() = scope.runTest {
        assertThat(repository.settings.first()).isEqualTo(EnergySettings())
    }

    @Test
    fun updateIsPersisted() = scope.runTest {
        val custom = EnergySettings(
            tariffMode = TariffMode.TIME_OF_USE,
            simpleTariff = Tariff.Simple(BigDecimal("0.1234")),
            touTariff = Tariff.TimeOfUse(BigDecimal("0.25"), BigDecimal("0.15"), BigDecimal("0.05")),
            taxes = TaxConfig(BigDecimal("0.5"), BigDecimal("10")),
            co2KgPerKwh = BigDecimal("0.2"),
        )
        repository.update(custom)
        assertThat(repository.settings.first()).isEqualTo(custom)
        assertThat(repository.settings.first().tariff).isEqualTo(custom.touTariff)
    }
}

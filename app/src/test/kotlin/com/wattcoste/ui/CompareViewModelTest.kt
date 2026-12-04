package com.wattcoste.ui

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.usecase.CalculateApplianceCostUseCase
import com.wattcoste.domain.usecase.CompareModelsUseCase
import com.wattcoste.domain.usecase.CompareScenariosUseCase
import com.wattcoste.domain.usecase.ValidateApplianceInputUseCase
import com.wattcoste.ui.compare.CompareMode
import com.wattcoste.ui.compare.CompareViewModel
import java.math.BigDecimal
import java.math.RoundingMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Comprueba que el comparador calcula ahorro y retorno y que reacciona a la tarifa. */
@OptIn(ExperimentalCoroutinesApi::class)
class CompareViewModelTest {
    private val settings = FakeSettingsRepository(
        EnergySettings.of(Tariff.Simple(BigDecimal("0.15")), TaxConfig(BigDecimal.ZERO, BigDecimal.ZERO)),
    )
    private lateinit var viewModel: CompareViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val cost = CalculateApplianceCostUseCase()
        viewModel = CompareViewModel(
            FakeApplianceRepository(),
            settings,
            ValidateApplianceInputUseCase(),
            CompareScenariosUseCase(cost),
            CompareModelsUseCase(cost),
        )
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun modelsShowAnnualSavingAndPayback() = runTest(UnconfinedTestDispatcher()) {
        viewModel.uiState.launchIn(backgroundScope)
        viewModel.setMode(CompareMode.MODELS)
        // Por defecto: etiquetas de 400 y 200 kWh/año. Con las fórmulas (día = año/365, año = semana × 52)
        // la diferencia es 200 × 364/365 = 199,45 kWh × 0,15 € = 29,92 € de ahorro.
        val state = viewModel.uiState.value
        viewModel.updateNewModel(state.input.newModel.copy(purchasePrice = "300"))

        val result = viewModel.uiState.first { it.modelResult?.paybackYears != null }.modelResult!!
        assertThat(result.annualSaving.setScale(2, RoundingMode.HALF_UP)).isEqualTo(BigDecimal("29.92"))
        // 300 € / 29,92 €/año = 10,0 años.
        assertThat(result.paybackYears!!.setScale(1, RoundingMode.HALF_UP)).isEqualTo(BigDecimal("10.0"))
    }

    @Test
    fun scenariosHighlightCheapestAndFollowTariff() = runTest(UnconfinedTestDispatcher()) {
        viewModel.uiState.launchIn(backgroundScope)
        val forms = viewModel.uiState.value.input.scenarios
        viewModel.updateScenario(1, forms[1].copy(power = "1000"))

        val result = viewModel.uiState.first { it.scenarioResult?.cheapestIndex == 1 }.scenarioResult!!
        // B: 1 kWh × 4 × 52 = 208 kWh × 0,15 = 31,20 €.
        assertThat(result.results[1].annualCost.setScale(2, RoundingMode.HALF_UP)).isEqualTo(BigDecimal("31.20"))

        // Al subir el precio en Ajustes, el comparador se recalcula solo.
        settings.update(settings.state.value.withTariff(Tariff.Simple(BigDecimal("0.30"))))
        val updated = viewModel.uiState.first {
            it.scenarioResult?.results?.get(1)?.annualCost?.compareTo(BigDecimal("62.4")) ==
                0
        }
        assertThat(updated.scenarioResult!!.cheapestIndex).isEqualTo(1)
    }

    @Test
    fun invalidScenarioHidesResult() = runTest(UnconfinedTestDispatcher()) {
        viewModel.uiState.launchIn(backgroundScope)
        val forms = viewModel.uiState.value.input.scenarios
        viewModel.updateScenario(0, forms[0].copy(power = "-1"))
        val state = viewModel.uiState.first { it.scenarioErrors.firstOrNull()?.isNotEmpty() == true }
        assertThat(state.scenarioResult).isNull()
    }
}

package com.wattcoste.ui

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.usecase.ParseBillTextUseCase
import com.wattcoste.ocr.BillTextRecognizer
import com.wattcoste.ui.bill.BillField
import com.wattcoste.ui.bill.BillScanViewModel
import com.wattcoste.ui.bill.BillStep
import java.io.IOException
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
import org.junit.runner.RunWith

/** Flujo «Leer factura»: OCR simulado → revisar → guardar en Ajustes. */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class BillScanViewModelTest {
    private val uri = Uri.parse("content://test/factura.jpg")
    private val taxes = TaxConfig(BigDecimal("5"), BigDecimal("10"))
    private val settings = FakeSettingsRepository(EnergySettings(taxes = taxes))

    @Before
    fun setUp() {
        Locale.setDefault(Locale.forLanguageTag("es-ES"))
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(recognizer: BillTextRecognizer) =
        BillScanViewModel(recognizer, ParseBillTextUseCase(), settings)

    @Test
    fun touBillIsPrefilledAndSavedKeepingTaxes() {
        val text = """
            Consumo Punta 52 kWh x 0,197340 €/kWh
            Consumo Llano 61 kWh x 0,147120 €/kWh
            Consumo Valle 132 kWh x 0,087450 €/kWh
        """.trimIndent()
        val vm = viewModel { text }

        vm.onImage(uri)
        val state = vm.uiState.value
        assertThat(state.step).isEqualTo(BillStep.REVIEW)
        assertThat(state.form.mode).isEqualTo(TariffMode.TIME_OF_USE)
        assertThat(state.form.peakPrice).isEqualTo("0,19734")
        assertThat(state.form.offPeakPrice).isEqualTo("0,08745")

        // El usuario corrige el valle antes de guardar.
        vm.onFormChange(state.form.copy(offPeakPrice = "0,09"))
        vm.save()

        assertThat(vm.uiState.value.step).isEqualTo(BillStep.SAVED)
        val saved = settings.state.value
        assertThat(saved.tariffMode).isEqualTo(TariffMode.TIME_OF_USE)
        assertThat(saved.touTariff).isEqualTo(
            Tariff.TimeOfUse(BigDecimal("0.19734"), BigDecimal("0.14712"), BigDecimal("0.09")),
        )
        assertThat(saved.taxes).isEqualTo(taxes)
    }

    @Test
    fun nothingFoundRequiresTheUserToTypeThePrice() {
        val vm = viewModel { "Texto sin precios" }

        vm.onImage(uri)
        assertThat(vm.uiState.value.nothingFound).isTrue()

        vm.save()
        assertThat(vm.uiState.value.invalid).containsExactly(BillField.SIMPLE_PRICE)
        assertThat(vm.uiState.value.step).isEqualTo(BillStep.REVIEW)
        assertThat(settings.state.value).isEqualTo(EnergySettings(taxes = taxes))

        vm.onFormChange(vm.uiState.value.form.copy(simplePrice = "0,142"))
        assertThat(vm.uiState.value.invalid).isEmpty()
        vm.save()
        assertThat(settings.state.value.tariff).isEqualTo(Tariff.Simple(BigDecimal("0.142")))
    }

    @Test
    fun recognitionErrorGoesBackToPickingAPhoto() {
        val vm = viewModel { throw IOException("imagen no válida") }

        vm.onImage(uri)

        assertThat(vm.uiState.value.step).isEqualTo(BillStep.PICK)
        assertThat(vm.uiState.value.readError).isTrue()
    }
}

package com.wattcoste.ui.bill

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wattcoste.domain.model.BillReading
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.repository.SettingsRepository
import com.wattcoste.domain.usecase.ParseBillTextUseCase
import com.wattcoste.domain.util.Decimals
import com.wattcoste.ocr.BillTextRecognizer
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.text.DecimalFormatSymbols
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Precios que el usuario revisa antes de guardarlos (texto tal cual lo escribe). */
data class BillForm(
    val mode: TariffMode = TariffMode.SIMPLE,
    val simplePrice: String = "",
    val peakPrice: String = "",
    val flatPrice: String = "",
    val offPeakPrice: String = "",
)

enum class BillField { SIMPLE_PRICE, PEAK_PRICE, FLAT_PRICE, OFF_PEAK_PRICE }

/** Paso del flujo: elegir foto, leyendo, revisar los valores y guardados. */
enum class BillStep { PICK, READING, REVIEW, SAVED }

data class BillScanUiState(
    val step: BillStep = BillStep.PICK,
    val form: BillForm = BillForm(),
    val invalid: Set<BillField> = emptySet(),
    /** No se ha encontrado ningún precio: el usuario puede escribirlos a mano o probar otra foto. */
    val nothingFound: Boolean = false,
    /** No se ha podido leer la imagen. */
    val readError: Boolean = false,
    /** Texto que ha reconocido el OCR, para que el usuario pueda comprobarlo. */
    val recognizedText: String = "",
)

/**
 * Lee el precio de la energía de una foto de la factura (OCR en el dispositivo + [ParseBillTextUseCase])
 * y deja que el usuario lo revise y corrija antes de guardarlo como tarifa en Ajustes.
 */
@HiltViewModel
class BillScanViewModel @Inject constructor(
    private val recognizer: BillTextRecognizer,
    private val parseBillText: ParseBillTextUseCase,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val separator = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator
    private val _uiState = MutableStateFlow(BillScanUiState())
    val uiState: StateFlow<BillScanUiState> = _uiState.asStateFlow()

    /** El usuario ha elegido o hecho una foto. */
    fun onImage(uri: Uri) {
        _uiState.update { it.copy(step = BillStep.READING, readError = false, nothingFound = false) }
        viewModelScope.launch {
            val text = try {
                recognizer.recognize(uri)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(step = BillStep.PICK, readError = true) }
                return@launch
            }
            val reading = parseBillText(text)
            _uiState.value = BillScanUiState(
                step = BillStep.REVIEW,
                form = reading.toForm(),
                nothingFound = reading.isEmpty,
                recognizedText = text,
            )
        }
    }

    /** Vuelve a elegir otra foto. */
    fun retry() {
        _uiState.value = BillScanUiState()
    }

    fun onFormChange(form: BillForm) {
        _uiState.update {
            it.copy(
                form = form,
                invalid = it.invalid.filterTo(mutableSetOf()) { f ->
                    f in
                        invalidFields(form)
                },
            )
        }
    }

    /** Guarda los precios revisados como tarifa activa (los impuestos y el CO₂ no cambian). */
    fun save() {
        val form = _uiState.value.form
        val invalid = invalidFields(form)
        if (invalid.isNotEmpty()) {
            _uiState.update { it.copy(invalid = invalid) }
            return
        }
        fun String.bd() = Decimals.parseOrNull(this)!!
        val tariff = when (form.mode) {
            TariffMode.SIMPLE -> Tariff.Simple(form.simplePrice.bd())
            TariffMode.TIME_OF_USE -> Tariff.TimeOfUse(form.peakPrice.bd(), form.flatPrice.bd(), form.offPeakPrice.bd())
        }
        viewModelScope.launch {
            val current = settingsRepository.settings.first()
            settingsRepository.update(current.withTariff(tariff))
            _uiState.update { it.copy(step = BillStep.SAVED, invalid = emptySet()) }
        }
    }

    /** Campos obligatorios del modo elegido que están vacíos, no son números o son negativos. */
    private fun invalidFields(form: BillForm): Set<BillField> = buildSet {
        fun check(field: BillField, text: String) {
            val value = Decimals.parseOrNull(text)
            if (value == null || value.signum() <= 0) add(field)
        }
        when (form.mode) {
            TariffMode.SIMPLE -> check(BillField.SIMPLE_PRICE, form.simplePrice)
            TariffMode.TIME_OF_USE -> {
                check(BillField.PEAK_PRICE, form.peakPrice)
                check(BillField.FLAT_PRICE, form.flatPrice)
                check(BillField.OFF_PEAK_PRICE, form.offPeakPrice)
            }
        }
    }

    private fun BillReading.toForm(): BillForm {
        fun BigDecimal?.text() = this?.stripTrailingZeros()?.toPlainString()?.replace('.', separator).orEmpty()
        return BillForm(
            mode = suggestedMode,
            simplePrice = simplePrice.text(),
            peakPrice = peakPrice.text(),
            flatPrice = flatPrice.text(),
            offPeakPrice = offPeakPrice.text(),
        )
    }
}

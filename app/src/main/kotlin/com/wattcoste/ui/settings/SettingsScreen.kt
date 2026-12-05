package com.wattcoste.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.ValidationError
import com.wattcoste.domain.tariff.TariffPreset
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.NumberField
import com.wattcoste.ui.components.TestTags
import com.wattcoste.ui.components.testTagCompat
import com.wattcoste.ui.editor.SegmentedChoice

/**
 * Ajustes de tarifa, impuestos y CO₂.
 *
 * @param extraContent contenido adicional al final (p. ej. exportar/importar).
 */
@Composable
fun SettingsRoute(
    onReadBill: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel(),
    extraContent: @Composable () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Al volver de «Leer factura» se muestran los precios que se acaban de guardar.
    LaunchedEffect(Unit) { viewModel.refresh() }
    SettingsScreen(
        state = state,
        onFormChange = viewModel::onFormChange,
        onReset = viewModel::reset,
        onPresetSelected = viewModel::applyPreset,
        onReadBill = onReadBill,
        extraContent = extraContent,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onFormChange: (SettingsForm) -> Unit,
    onReset: () -> Unit,
    onPresetSelected: (TariffPreset) -> Unit = {},
    onReadBill: () -> Unit = {},
    extraContent: @Composable () -> Unit = {},
) {
    val form = state.form
    var showPresets by rememberSaveable { mutableStateOf(false) }
    if (showPresets) {
        TariffPresetDialog(
            onSelect = {
                showPresets = false
                onPresetSelected(it)
            },
            onDismiss = { showPresets = false },
        )
    }
    fun errorOf(field: SettingsField) = if (field in state.invalid) ValidationError.NOT_A_NUMBER else null

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.settings_title)) }) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            InfoNote(stringResource(R.string.disclaimer_example_prices))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showPresets = true },
                    modifier = Modifier.weight(1f).testTagCompat(TestTags.TARIFF_PRESETS_BUTTON),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.List, contentDescription = null)
                    Text(stringResource(R.string.settings_tariff_presets), Modifier.padding(start = 8.dp))
                }
                OutlinedButton(
                    onClick = onReadBill,
                    modifier = Modifier.weight(1f).testTagCompat(TestTags.READ_BILL_BUTTON),
                ) {
                    Icon(Icons.Outlined.DocumentScanner, contentDescription = null)
                    Text(stringResource(R.string.settings_read_bill), Modifier.padding(start = 8.dp))
                }
            }
            val modes = listOf(
                TariffMode.SIMPLE to R.string.settings_tariff_simple,
                TariffMode.TIME_OF_USE to R.string.settings_tariff_tou,
            )
            SegmentedChoice(modes, form.mode) { onFormChange(form.copy(mode = it)) }

            if (form.mode == TariffMode.SIMPLE) {
                NumberField(
                    form.simplePrice,
                    { onFormChange(form.copy(simplePrice = it)) },
                    R.string.settings_price,
                    Modifier.fillMaxWidth(),
                    errorOf(SettingsField.SIMPLE_PRICE),
                    testTag = TestTags.SETTINGS_SIMPLE_PRICE,
                    info = R.string.info_energy_price,
                )
            } else {
                NumberField(form.peakPrice, {
                    onFormChange(form.copy(peakPrice = it))
                }, R.string.settings_peak_price, Modifier.fillMaxWidth(), errorOf(SettingsField.PEAK_PRICE))
                NumberField(form.flatPrice, {
                    onFormChange(form.copy(flatPrice = it))
                }, R.string.settings_flat_price, Modifier.fillMaxWidth(), errorOf(SettingsField.FLAT_PRICE))
                NumberField(form.offPeakPrice, {
                    onFormChange(form.copy(offPeakPrice = it))
                }, R.string.settings_off_peak_price, Modifier.fillMaxWidth(), errorOf(SettingsField.OFF_PEAK_PRICE))
                Text(stringResource(R.string.settings_tou_schedule), style = MaterialTheme.typography.bodySmall)
            }

            NumberField(
                value = form.electricityTax,
                onValueChange = { onFormChange(form.copy(electricityTax = it)) },
                label = R.string.settings_electricity_tax,
                modifier = Modifier.fillMaxWidth(),
                error = errorOf(SettingsField.ELECTRICITY_TAX),
                info = R.string.info_electricity_tax,
            )
            NumberField(form.vat, {
                onFormChange(form.copy(vat = it))
            }, R.string.settings_vat, Modifier.fillMaxWidth(), errorOf(SettingsField.VAT))
            NumberField(
                value = form.co2,
                onValueChange = { onFormChange(form.copy(co2 = it)) },
                label = R.string.settings_co2,
                modifier = Modifier.fillMaxWidth(),
                error = errorOf(SettingsField.CO2),
                info = R.string.info_co2,
            )

            OutlinedButton(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.settings_reset))
            }
            extraContent()
        }
    }
}

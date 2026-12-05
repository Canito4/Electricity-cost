package com.wattcoste.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wattcoste.R
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.tariff.TariffPreset
import com.wattcoste.domain.tariff.TariffPresetCatalog
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.TestTags
import com.wattcoste.ui.components.testTagCompat
import com.wattcoste.ui.format.rememberFormatters
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Lista de tarifas típicas. Al elegir una se rellenan los precios de Ajustes; el usuario puede
 * cambiarlos después. Los precios son orientativos y llevan la fecha de referencia.
 */
@Composable
fun TariffPresetDialog(
    onSelect: (TariffPreset) -> Unit,
    onDismiss: () -> Unit,
    presets: List<TariffPreset> = TariffPresetCatalog.all,
    today: YearMonth = YearMonth.now(),
) {
    val locale = LocalConfiguration.current.locales[0]
    val month = TariffPresetCatalog.REFERENCE_MONTH
    val monthText = remember(locale, month) {
        DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(month)
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.tariff_presets_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                InfoNote(stringResource(R.string.tariff_presets_disclaimer, monthText))
                if (presets.any { it.isOutdated(today) }) {
                    Text(
                        stringResource(R.string.tariff_presets_outdated),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                presets.forEach { preset -> PresetItem(preset) { onSelect(preset) } }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun PresetItem(preset: TariffPreset, onClick: () -> Unit) {
    val formatters = rememberFormatters()
    val prices = when (val tariff = preset.tariff) {
        is Tariff.Simple -> stringResource(
            R.string.tariff_presets_simple_prices,
            formatters.pricePerKwh(tariff.pricePerKwh),
        )
        is Tariff.TimeOfUse -> stringResource(
            R.string.tariff_presets_tou_prices,
            formatters.pricePerKwh(tariff.peakPrice),
            formatters.pricePerKwh(tariff.flatPrice),
            formatters.pricePerKwh(tariff.offPeakPrice),
        )
    }
    Card(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .testTagCompat(TestTags.tariffPreset(preset.id)),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(tariffPresetNameRes(preset.id)), style = MaterialTheme.typography.titleSmall)
            Text(stringResource(tariffPresetDescriptionRes(preset.id)), style = MaterialTheme.typography.bodySmall)
            Text(prices, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** Nombre traducido de una tarifa típica. */
@StringRes
fun tariffPresetNameRes(id: String): Int = when (id) {
    "fixed_low" -> R.string.tariff_preset_fixed_low
    "fixed_mid" -> R.string.tariff_preset_fixed_mid
    "fixed_high" -> R.string.tariff_preset_fixed_high
    "pvpc_average" -> R.string.tariff_preset_pvpc_average
    "tou_typical" -> R.string.tariff_preset_tou_typical
    "tou_night" -> R.string.tariff_preset_tou_night
    else -> R.string.tariff_preset_unknown
}

/** Descripción traducida de una tarifa típica. */
@StringRes
fun tariffPresetDescriptionRes(id: String): Int = when (id) {
    "fixed_low" -> R.string.tariff_preset_fixed_low_desc
    "fixed_mid" -> R.string.tariff_preset_fixed_mid_desc
    "fixed_high" -> R.string.tariff_preset_fixed_high_desc
    "pvpc_average" -> R.string.tariff_preset_pvpc_average_desc
    "tou_typical" -> R.string.tariff_preset_tou_typical_desc
    "tou_night" -> R.string.tariff_preset_tou_night_desc
    else -> R.string.tariff_preset_unknown
}

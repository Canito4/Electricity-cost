package com.wattcoste.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.ApplianceForm
import com.wattcoste.domain.model.ApplianceForm.Field
import com.wattcoste.domain.model.ValidationError
import com.wattcoste.domain.preset.AppliancePreset
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.NumberField
import com.wattcoste.ui.components.SectionTitle
import com.wattcoste.ui.components.TestTags
import com.wattcoste.ui.components.icon
import com.wattcoste.ui.components.labelRes
import com.wattcoste.ui.components.presetNameRes

/**
 * Pantalla para añadir o editar un electrodoméstico.
 *
 * @param onSaved se llama con el id guardado para ir al resultado.
 */
@Composable
fun EditorRoute(onBack: () -> Unit, onSaved: (Long) -> Unit, viewModel: EditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.savedId) { state.savedId?.let(onSaved) }
    EditorScreen(
        state = state,
        presets = viewModel.presets,
        onBack = onBack,
        onFormChange = viewModel::onFormChange,
        onPresetQueryChange = viewModel::onPresetQueryChange,
        onPresetSelected = viewModel::onPresetSelected,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    state: EditorUiState,
    presets: List<AppliancePreset>,
    onBack: () -> Unit,
    onFormChange: (ApplianceForm) -> Unit,
    onPresetQueryChange: (String) -> Unit,
    onPresetSelected: (AppliancePreset, String) -> Unit,
    onSave: () -> Unit,
) {
    val form = state.form
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (state.isNew) R.string.editor_title_new else R.string.editor_title_edit))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onSave, modifier = Modifier.testTag(TestTags.SAVE_BUTTON)) {
                        Icon(Icons.Filled.Check, contentDescription = stringResource(R.string.action_save))
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.isNew) {
                PresetPicker(state.presetQuery, presets, onPresetQueryChange, onPresetSelected)
            }

            OutlinedTextField(
                value = form.name,
                onValueChange = { onFormChange(form.copy(name = it)) },
                label = { Text(stringResource(R.string.editor_name)) },
                isError = Field.NAME in state.errors,
                supportingText = state.errors[Field.NAME]?.let { { Text(stringResource(R.string.error_required)) } },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag(TestTags.NAME_FIELD),
            )
            CategoryDropdown(form.category) { onFormChange(form.copy(category = it)) }

            ConsumptionSection(form, state.errors, onFormChange)
            StandbySection(form, state.errors, onFormChange)
            TouSection(form, state.errors, onFormChange)

            NumberField(
                value = form.purchasePrice,
                onValueChange = { onFormChange(form.copy(purchasePrice = it)) },
                label = R.string.editor_purchase_price,
                error = state.errors[Field.PURCHASE_PRICE],
                modifier = Modifier.fillMaxWidth(),
                info = R.string.info_purchase_price,
            )

            Button(onClick = onSave, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.action_save))
            }
        }
    }
}

/** Buscador y lista de presets: un toque rellena el formulario. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PresetPicker(
    query: String,
    presets: List<AppliancePreset>,
    onQueryChange: (String) -> Unit,
    onSelected: (AppliancePreset, String) -> Unit,
) {
    val resources = LocalResources.current
    SectionTitle(stringResource(R.string.editor_presets))
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
        label = { Text(stringResource(R.string.editor_search_presets)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag(TestTags.PRESET_SEARCH),
    )
    val filtered = presets
        .map { it to resources.getString(presetNameRes(it.id)) }
        .filter { (_, name) -> query.isBlank() || name.contains(query.trim(), ignoreCase = true) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        filtered.forEach { (preset, name) ->
            SuggestionChip(
                onClick = { onSelected(preset, name) },
                label = { Text(name) },
                icon = { Icon(preset.category.icon, contentDescription = null) },
                modifier = Modifier.testTag(TestTags.preset(preset.id)),
            )
        }
    }
    InfoNote(stringResource(R.string.disclaimer_presets))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdown(selected: ApplianceCategory, onSelected: (ApplianceCategory) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = stringResource(selected.labelRes),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(R.string.editor_category)) },
            leadingIcon = { Icon(selected.icon, contentDescription = null) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            ApplianceCategory.entries.forEach { category ->
                DropdownMenuItem(
                    text = { Text(stringResource(category.labelRes)) },
                    leadingIcon = { Icon(category.icon, contentDescription = null) },
                    onClick = {
                        onSelected(category)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun ConsumptionSection(
    form: ApplianceForm,
    errors: Map<Field, ValidationError>,
    onFormChange: (ApplianceForm) -> Unit,
) {
    val modes = listOf(
        ApplianceForm.InputMode.POWER to R.string.editor_mode_power,
        ApplianceForm.InputMode.ENERGY_LABEL to R.string.editor_mode_label,
    )
    SegmentedChoice(modes, form.inputMode) { onFormChange(form.copy(inputMode = it)) }

    if (form.inputMode == ApplianceForm.InputMode.ENERGY_LABEL) {
        NumberField(
            value = form.annualKwh,
            onValueChange = { onFormChange(form.copy(annualKwh = it)) },
            label = R.string.editor_annual_kwh,
            error = errors[Field.ANNUAL_KWH],
            modifier = Modifier.fillMaxWidth(),
            info = R.string.info_annual_kwh,
        )
        return
    }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(
            value = form.power,
            onValueChange = { onFormChange(form.copy(power = it)) },
            label = R.string.editor_power,
            error = errors[Field.POWER],
            modifier = Modifier.weight(1f),
            testTag = TestTags.POWER_FIELD,
            info = R.string.info_power,
        )
        val units = listOf(
            ApplianceForm.PowerUnit.WATTS to R.string.editor_unit_w,
            ApplianceForm.PowerUnit.KILOWATTS to R.string.editor_unit_kw,
        )
        SegmentedChoice(units, form.powerUnit, Modifier.weight(1f).padding(top = 8.dp)) {
            onFormChange(form.copy(powerUnit = it))
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(
            value = form.hours,
            onValueChange = { onFormChange(form.copy(hours = it)) },
            label = R.string.editor_hours,
            error = errors[Field.HOURS],
            modifier = Modifier.weight(1f),
            testTag = TestTags.HOURS_FIELD,
            info = R.string.info_hours,
        )
        NumberField(
            value = form.minutes,
            onValueChange = { onFormChange(form.copy(minutes = it)) },
            label = R.string.editor_minutes,
            error = errors[Field.MINUTES],
            decimal = false,
            modifier = Modifier.weight(1f),
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(
            value = form.daysPerWeek,
            onValueChange = { onFormChange(form.copy(daysPerWeek = it)) },
            label = R.string.editor_days,
            error = errors[Field.DAYS_PER_WEEK],
            decimal = false,
            modifier = Modifier.weight(1f),
            info = R.string.info_days,
        )
        NumberField(
            value = form.dutyCyclePct,
            onValueChange = { onFormChange(form.copy(dutyCyclePct = it)) },
            label = R.string.editor_duty,
            error = errors[Field.DUTY_CYCLE],
            modifier = Modifier.weight(1f),
            info = R.string.editor_duty_help,
        )
    }
}

@Composable
internal fun StandbySection(
    form: ApplianceForm,
    errors: Map<Field, ValidationError>,
    onFormChange: (ApplianceForm) -> Unit,
) {
    SectionTitle(stringResource(R.string.editor_standby_section), info = R.string.info_standby)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberField(
            value = form.standbyW,
            onValueChange = { onFormChange(form.copy(standbyW = it)) },
            label = R.string.editor_standby_w,
            error = errors[Field.STANDBY_W],
            modifier = Modifier.weight(1f),
        )
        NumberField(
            value = form.standbyHours,
            onValueChange = { onFormChange(form.copy(standbyHours = it)) },
            label = R.string.editor_standby_hours,
            error = errors[Field.STANDBY_HOURS],
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun TouSection(
    form: ApplianceForm,
    errors: Map<Field, ValidationError>,
    onFormChange: (ApplianceForm) -> Unit,
) {
    SectionTitle(stringResource(R.string.editor_tou_section), info = R.string.info_tou)
    val modes = listOf(
        ApplianceForm.TouMode.PERCENTAGES to R.string.editor_tou_percent,
        ApplianceForm.TouMode.START_HOUR to R.string.editor_tou_start,
    )
    SegmentedChoice(modes, form.touMode) { onFormChange(form.copy(touMode = it)) }
    if (form.touMode == ApplianceForm.TouMode.START_HOUR) {
        NumberField(
            value = form.startHour,
            onValueChange = { onFormChange(form.copy(startHour = it)) },
            label = R.string.editor_start_hour,
            error = errors[Field.START_HOUR],
            decimal = false,
            modifier = Modifier.fillMaxWidth(),
            info = R.string.info_start_hour,
        )
    } else {
        val error = errors[Field.TOU_PERCENTAGES]
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(form.peakPct, {
                onFormChange(form.copy(peakPct = it))
            }, R.string.editor_peak_pct, Modifier.weight(1f), error)
            NumberField(form.flatPct, {
                onFormChange(form.copy(flatPct = it))
            }, R.string.editor_flat_pct, Modifier.weight(1f), error)
            NumberField(form.offPeakPct, {
                onFormChange(form.copy(offPeakPct = it))
            }, R.string.editor_off_peak_pct, Modifier.weight(1f), error)
        }
    }
}

/** Botones segmentados para elegir una opción entre varias. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T> SegmentedChoice(
    options: List<Pair<T, Int>>,
    selected: T,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    SingleChoiceSegmentedButtonRow(modifier.fillMaxWidth()) {
        options.forEachIndexed { index, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                label = { Text(stringResource(label)) },
            )
        }
    }
}

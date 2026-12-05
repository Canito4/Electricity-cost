package com.wattcoste.ui.compare

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceForm
import com.wattcoste.domain.model.ModelComparison
import com.wattcoste.domain.model.Period
import com.wattcoste.domain.model.ScenarioComparison
import com.wattcoste.domain.model.ValidationError
import com.wattcoste.ui.charts.BarChart
import com.wattcoste.ui.charts.ChartEntry
import com.wattcoste.ui.components.ContentCard
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.LabelValueRow
import com.wattcoste.ui.components.NumberField
import com.wattcoste.ui.components.SectionTitle
import com.wattcoste.ui.components.TestTags
import com.wattcoste.ui.editor.ConsumptionSection
import com.wattcoste.ui.editor.SegmentedChoice
import com.wattcoste.ui.editor.TouSection
import com.wattcoste.ui.format.Formatters
import com.wattcoste.ui.format.rememberFormatters

/** Pantalla del comparador (escenarios de uso o modelo viejo frente a nuevo). */
@Composable
fun CompareRoute(viewModel: CompareViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    CompareScreen(state, viewModel)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompareScreen(state: CompareUiState, viewModel: CompareViewModel) {
    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.compare_title)) }) }) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val modes = listOf(
                CompareMode.SCENARIOS to R.string.compare_mode_scenarios,
                CompareMode.MODELS to R.string.compare_mode_models,
            )
            SegmentedChoice(modes, state.input.mode, onSelect = viewModel::setMode)
            when (state.input.mode) {
                CompareMode.SCENARIOS -> ScenariosContent(state, viewModel)
                CompareMode.MODELS -> ModelsContent(state, viewModel)
            }
            InfoNote(stringResource(R.string.disclaimer_example_prices))
        }
    }
}

@Composable
private fun ScenariosContent(state: CompareUiState, viewModel: CompareViewModel) {
    val fmt = rememberFormatters()
    Text(stringResource(R.string.compare_scenarios_help), style = MaterialTheme.typography.bodyMedium)
    LoadFromSavedButton(state.savedAppliances, R.string.compare_load_base, viewModel::loadScenariosFrom)

    state.scenarioResult?.let { ScenarioResultCard(it, fmt) }

    state.input.scenarios.forEachIndexed { index, form ->
        ContentCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = form.name,
                    onValueChange = { viewModel.updateScenario(index, form.copy(name = it)) },
                    label = { Text(stringResource(R.string.compare_scenario_name)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                if (state.input.scenarios.size > CompareViewModel.MIN_SCENARIOS) {
                    IconButton(onClick = { viewModel.removeScenario(index) }) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.compare_remove_scenario),
                        )
                    }
                }
            }
            val errors = state.scenarioErrors.getOrNull(index).orEmpty()
            CompactApplianceForm(form, errors) { viewModel.updateScenario(index, it) }
        }
    }
    if (state.input.scenarios.size < CompareViewModel.MAX_SCENARIOS) {
        OutlinedButton(onClick = viewModel::addScenario, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.Add, contentDescription = null)
            Text(stringResource(R.string.compare_add_scenario), Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun ScenarioResultCard(result: ScenarioComparison, fmt: Formatters) {
    ContentCard {
        SectionTitle(stringResource(R.string.compare_annual_cost))
        BarChart(
            entries = result.results.map { ChartEntry(it.scenario.label, it.annualCost, fmt.money(it.annualCost)) },
            highlightIndices = setOf(result.cheapestIndex),
            highlightLabel = stringResource(R.string.compare_cheapest),
        )
        SectionTitle(stringResource(R.string.compare_table))
        TableRow(
            stringResource(R.string.compare_col_option),
            stringResource(R.string.compare_col_kwh),
            stringResource(R.string.compare_col_cost),
            stringResource(R.string.compare_col_extra),
            header = true,
        )
        result.results.forEachIndexed { index, r ->
            TableRow(
                r.scenario.label,
                fmt.kwh(r.report[Period.YEAR].totalKwh),
                fmt.money(r.annualCost),
                if (index == result.cheapestIndex) "—" else "+" + fmt.money(result.annualSavingVersusCheapest(index)),
                bold = index == result.cheapestIndex,
            )
        }
    }
}

@Composable
private fun TableRow(c1: String, c2: String, c3: String, c4: String, header: Boolean = false, bold: Boolean = false) {
    val weight = if (header || bold) FontWeight.Bold else FontWeight.Normal
    val style = if (header) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(c1, Modifier.weight(1.4f), style = style, fontWeight = weight)
        Text(c2, Modifier.weight(1f), style = style, fontWeight = weight)
        Text(c3, Modifier.weight(1f), style = style, fontWeight = weight)
        Text(c4, Modifier.weight(1f), style = style, fontWeight = weight)
    }
}

@Composable
private fun ModelsContent(state: CompareUiState, viewModel: CompareViewModel) {
    val fmt = rememberFormatters()
    Text(stringResource(R.string.compare_models_help), style = MaterialTheme.typography.bodyMedium)

    state.modelResult?.let { ModelResultCard(it, fmt) }

    ContentCard {
        SectionTitle(stringResource(R.string.compare_old_model))
        LoadFromSavedButton(state.savedAppliances, R.string.compare_load_saved, viewModel::loadOldModelFrom)
        CompactApplianceForm(state.input.oldModel, state.oldModelErrors, viewModel::updateOldModel)
    }
    ContentCard {
        SectionTitle(stringResource(R.string.compare_new_model))
        val form = state.input.newModel
        CompactApplianceForm(form, state.newModelErrors, viewModel::updateNewModel)
        NumberField(
            value = form.purchasePrice,
            onValueChange = { viewModel.updateNewModel(form.copy(purchasePrice = it)) },
            label = R.string.editor_purchase_price,
            error = state.newModelErrors[ApplianceForm.Field.PURCHASE_PRICE],
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ModelResultCard(result: ModelComparison, fmt: Formatters) {
    val oldCost = result.oldReport[Period.YEAR].totalCost
    val newCost = result.newReport[Period.YEAR].totalCost
    val oldLabel = stringResource(R.string.compare_old_model)
    val newLabel = stringResource(R.string.compare_new_model)
    ContentCard {
        SectionTitle(stringResource(R.string.compare_annual_cost))
        BarChart(
            entries = listOf(
                ChartEntry(oldLabel, oldCost, fmt.money(oldCost)),
                ChartEntry(newLabel, newCost, fmt.money(newCost)),
            ),
            highlightIndices = setOf(if (newCost <= oldCost) 1 else 0),
            highlightLabel = stringResource(R.string.compare_cheapest),
        )
        LabelValueRow(
            stringResource(R.string.compare_annual_saving),
            fmt.money(result.annualSaving),
            emphasize = true,
            modifier = Modifier.testTag(TestTags.ANNUAL_SAVING),
        )
        LabelValueRow(
            stringResource(R.string.compare_payback),
            result.paybackYears?.let { stringResource(R.string.compare_years, fmt.years(it)) }
                ?: stringResource(
                    if (result.purchasePrice ==
                        null
                    ) {
                        R.string.compare_payback_no_price
                    } else {
                        R.string.compare_payback_never
                    },
                ),
            modifier = Modifier.testTag(TestTags.PAYBACK),
        )
    }
}

/** Formulario reducido (consumo y horario) para el comparador. */
@Composable
private fun CompactApplianceForm(
    form: ApplianceForm,
    errors: Map<ApplianceForm.Field, ValidationError>,
    onChange: (ApplianceForm) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ConsumptionSection(form, errors, onChange)
        TouSection(form, errors, onChange)
    }
}

/** Botón con menú para copiar los datos de un aparato guardado. */
@Composable
private fun LoadFromSavedButton(saved: List<Appliance>, label: Int, onPick: (Appliance) -> Unit) {
    if (saved.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) {
            Icon(Icons.Outlined.FileOpen, contentDescription = null)
            Text(stringResource(label), Modifier.padding(start = 8.dp))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            saved.forEach { appliance ->
                DropdownMenuItem(
                    text = { Text(appliance.name) },
                    onClick = {
                        onPick(appliance)
                        expanded = false
                    },
                )
            }
        }
    }
}

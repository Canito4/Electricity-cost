package com.wattcoste.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.domain.model.HouseholdItem
import com.wattcoste.domain.model.HouseholdSummary
import com.wattcoste.domain.model.SavingTip
import com.wattcoste.ui.charts.ChartEntry
import com.wattcoste.ui.charts.PieChart
import com.wattcoste.ui.components.ContentCard
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.LabelValueRow
import com.wattcoste.ui.components.SectionTitle
import com.wattcoste.ui.components.TestTags
import com.wattcoste.ui.components.icon
import com.wattcoste.ui.format.Formatters
import com.wattcoste.ui.format.rememberFormatters

/**
 * Pantalla de inicio: lista de electrodomésticos, totales del hogar, ranking y consejos.
 *
 * @param onAdd abre el editor para un aparato nuevo.
 * @param onOpen abre el resultado detallado de un aparato.
 */
@Composable
fun HomeRoute(onAdd: () -> Unit, onOpen: (Long) -> Unit, viewModel: HomeViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    HomeScreen(state, onAdd, onOpen)
}

/** Versión sin ViewModel, fácil de previsualizar y probar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(state: HomeUiState, onAdd: () -> Unit, onOpen: (Long) -> Unit) {
    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.home_title)) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, modifier = Modifier.testTag(TestTags.ADD_BUTTON)) {
                Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.action_add))
            }
        },
    ) { padding ->
        when (state) {
            HomeUiState.Loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is HomeUiState.Ready -> HomeContent(state, onOpen, PaddingValues(bottom = 88.dp), Modifier.padding(padding))
        }
    }
}

@Composable
private fun HomeContent(
    state: HomeUiState.Ready,
    onOpen: (Long) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier,
) {
    val fmt = rememberFormatters()
    val summary = state.summary
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item { TotalsCard(summary, fmt, Modifier.padding(horizontal = 16.dp)) }
        if (summary.items.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.home_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(16.dp),
                )
            }
            return@LazyColumn
        }
        item { SectionTitle(stringResource(R.string.home_appliances), Modifier.padding(horizontal = 16.dp)) }
        items(summary.items, key = { it.appliance.id }) { item ->
            ApplianceRow(item, fmt, onClick = { onOpen(item.appliance.id) })
        }
        item { SectionTitle(stringResource(R.string.home_distribution), Modifier.padding(horizontal = 16.dp)) }
        item { DistributionCard(summary, fmt, Modifier.padding(horizontal = 16.dp)) }
        item { SectionTitle(stringResource(R.string.home_ranking), Modifier.padding(horizontal = 16.dp)) }
        item { RankingCard(summary.ranking, fmt, Modifier.padding(horizontal = 16.dp)) }
        if (state.tips.isNotEmpty()) {
            item { SectionTitle(stringResource(R.string.home_tips), Modifier.padding(horizontal = 16.dp)) }
            items(state.tips) { tip -> TipRow(tip, fmt) }
        }
        item { InfoNote(stringResource(R.string.disclaimer_example_prices), Modifier.padding(16.dp)) }
    }
}

@Composable
private fun TotalsCard(summary: HouseholdSummary, fmt: Formatters, modifier: Modifier) {
    ContentCard(modifier) {
        LabelValueRow(stringResource(R.string.home_total_month), fmt.money(summary.totalMonthlyCost))
        LabelValueRow(
            stringResource(R.string.home_total_year),
            fmt.money(summary.totalAnnualCost),
            emphasize = true,
            modifier = Modifier.testTag(TestTags.HOME_TOTAL_YEAR),
        )
        Text(stringResource(R.string.home_total_kwh_year, fmt.kwh(summary.totalAnnualKwh)))
        Text(stringResource(R.string.home_co2_year, fmt.kg(summary.annualCo2Kg)))
    }
}

@Composable
private fun ApplianceRow(item: HouseholdItem, fmt: Formatters, onClick: () -> Unit) {
    ListItem(
        leadingContent = { Icon(item.appliance.category.icon, contentDescription = null) },
        headlineContent = { Text(item.appliance.name) },
        supportingContent = {
            Text(stringResource(R.string.home_item_costs, fmt.money(item.monthlyCost), fmt.money(item.annualCost)))
        },
        trailingContent = { Text(stringResource(R.string.home_share_pct, fmt.percent(item.sharePct))) },
        modifier = Modifier.clickable(onClick = onClick).semantics(mergeDescendants = true) {},
    )
}

/** Gráfico circular con el reparto del consumo anual (kWh) entre aparatos. */
@Composable
private fun DistributionCard(summary: HouseholdSummary, fmt: Formatters, modifier: Modifier) {
    val resources = LocalResources.current
    ContentCard(modifier.testTag(TestTags.PIE_CHART)) {
        PieChart(
            entries = summary.items.map { ChartEntry(it.appliance.name, it.annualKwh, fmt.kwh(it.annualKwh)) },
            othersLabel = stringResource(R.string.home_others),
            percentFormatter = { resources.getString(R.string.home_share_pct, fmt.percent(it)) },
        )
    }
}

@Composable
private fun RankingCard(ranking: List<HouseholdItem>, fmt: Formatters, modifier: Modifier) {
    ContentCard(modifier) {
        ranking.take(RANKING_SIZE).forEachIndexed { index, item ->
            Row(Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}) {
                LabelValueRow("${index + 1}. ${item.appliance.name}", fmt.money(item.annualCost))
            }
        }
    }
}

@Composable
private fun TipRow(tip: SavingTip, fmt: Formatters) {
    val name = tip.appliance.name
    val text = when (tip) {
        is SavingTip.ReduceStandby -> stringResource(
            R.string.tip_reduce_standby,
            name,
            fmt.money(tip.annualStandbyCost),
        )
        is SavingTip.ShiftToOffPeak -> stringResource(
            R.string.tip_shift_off_peak,
            name,
            fmt.money(tip.estimatedAnnualSaving),
        )
        is SavingTip.TopConsumer -> stringResource(R.string.tip_top_consumer, name, fmt.percent(tip.sharePct))
        is SavingTip.AdjustThermostat -> stringResource(R.string.tip_thermostat, name)
        is SavingTip.ConsiderEfficientModel -> stringResource(
            R.string.tip_efficient_model,
            name,
            fmt.kwh(tip.annualKwh),
        )
    }
    ListItem(
        leadingContent = { Icon(Icons.Outlined.Lightbulb, contentDescription = null) },
        headlineContent = { Text(text, style = MaterialTheme.typography.bodyMedium) },
    )
}

private const val RANKING_SIZE = 5

package com.wattcoste.ui.pvpc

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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.domain.model.Appliance
import com.wattcoste.ui.charts.BarChart
import com.wattcoste.ui.charts.ChartEntry
import com.wattcoste.ui.components.ContentCard
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.LabelValueRow
import com.wattcoste.ui.components.SectionTitle
import com.wattcoste.ui.format.rememberFormatters
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Pantalla Mejor hora (PVPC). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PvpcRoute(viewModel: PvpcViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.pvpc_title)) },
                actions = {
                    IconButton(onClick = viewModel::refresh) {
                        Icon(Icons.Outlined.Refresh, contentDescription = stringResource(R.string.pvpc_refresh))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                state.loading && state.day == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                state.day == null -> Text(stringResource(R.string.pvpc_no_data), Modifier.padding(16.dp))
                else -> PvpcContent(state, viewModel)
            }
        }
    }
}

@Composable
private fun PvpcContent(state: PvpcUiState, viewModel: PvpcViewModel) {
    val fmt = rememberFormatters()
    val day = state.day ?: return
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val dateText = day.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG))
        Text(stringResource(R.string.pvpc_prices_for, dateText), style = MaterialTheme.typography.titleMedium)
        if (day.fromCache) {
            val fetched = DateTimeFormatter.ofLocalizedDateTime(
                FormatStyle.SHORT,
            ).format(day.fetchedAt.atZone(ZoneId.systemDefault()))
            InfoNote(stringResource(R.string.pvpc_offline, fetched))
        }

        ApplianceSelector(state.appliances, state.selectedAppliance, viewModel::selectAppliance)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.pvpc_hours, state.hours), Modifier.weight(1f))
            IconButton(onClick = { viewModel.setHours(state.hours - 1) }, enabled = state.hours > 1) {
                Icon(Icons.Outlined.Remove, contentDescription = stringResource(R.string.pvpc_less_hours))
            }
            IconButton(onClick = {
                viewModel.setHours(state.hours + 1)
            }, enabled = state.hours < PvpcUiState.MAX_HOURS) {
                Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.pvpc_more_hours))
            }
        }

        state.window?.let { window ->
            ContentCard {
                SectionTitle(stringResource(R.string.pvpc_best_window))
                Text(
                    stringResource(R.string.pvpc_window, window.startHour, window.endHourExclusive),
                    style = MaterialTheme.typography.headlineSmall,
                )
                LabelValueRow(
                    stringResource(R.string.pvpc_average_price),
                    stringResource(R.string.pvpc_price_value, fmt.pricePerKwh(window.averagePrice)),
                )
                state.costPerUse?.let {
                    LabelValueRow(stringResource(R.string.pvpc_cost_per_use), fmt.money(it), emphasize = true)
                }
            }
        }

        SectionTitle(stringResource(R.string.pvpc_hourly))
        val window = state.window
        val highlighted = if (window == null) {
            emptySet()
        } else {
            day.prices.indices.filter { day.prices[it].hour in window.startHour until window.endHourExclusive }.toSet()
        }
        BarChart(
            entries = day.prices.map {
                ChartEntry(
                    stringResource(R.string.pvpc_hour_label, it.hour),
                    it.pricePerKwh,
                    fmt.pricePerKwh(it.pricePerKwh),
                )
            },
            highlightIndices = highlighted,
            highlightLabel = stringResource(R.string.pvpc_recommended),
        )
        InfoNote(stringResource(R.string.pvpc_disclaimer))
    }
}

@Composable
private fun ApplianceSelector(appliances: List<Appliance>, selected: Appliance?, onSelect: (Appliance?) -> Unit) {
    if (appliances.isEmpty()) return
    var expanded by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(selected?.name ?: stringResource(R.string.pvpc_choose_appliance))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(text = { Text(stringResource(R.string.pvpc_no_appliance)) }, onClick = {
                onSelect(null)
                expanded = false
            })
            appliances.forEach { appliance ->
                DropdownMenuItem(text = { Text(appliance.name) }, onClick = {
                    onSelect(appliance)
                    expanded = false
                })
            }
        }
    }
}

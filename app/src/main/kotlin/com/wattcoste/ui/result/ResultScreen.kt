package com.wattcoste.ui.result

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.domain.model.ApplianceCostReport
import com.wattcoste.domain.model.Period
import com.wattcoste.share.ShareHelper
import com.wattcoste.ui.components.ContentCard
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.LabelValueRow
import com.wattcoste.ui.components.TestTags
import com.wattcoste.ui.editor.SegmentedChoice
import com.wattcoste.ui.format.rememberFormatters
import kotlinx.coroutines.launch

/** Resultado detallado de un electrodoméstico. */
@Composable
fun ResultRoute(onBack: () -> Unit, onEdit: (Long) -> Unit, viewModel: ResultViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ResultScreen(
        state = state,
        onBack = onBack,
        onEdit = onEdit,
        onDelete = {
            viewModel.delete()
            onBack()
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultScreen(state: ResultUiState, onBack: () -> Unit, onEdit: (Long) -> Unit, onDelete: () -> Unit) {
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        (state as? ResultUiState.Ready)?.report?.appliance?.name
                            ?: stringResource(R.string.result_title),
                    )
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
                    if (state is ResultUiState.Ready) {
                        IconButton(onClick = { onEdit(state.report.appliance.id) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.action_edit))
                        }
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (state) {
                ResultUiState.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                ResultUiState.NotFound -> Text(stringResource(R.string.result_not_found), Modifier.padding(16.dp))
                is ResultUiState.Ready -> ResultContent(state.report)
            }
        }
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            text = { Text(stringResource(R.string.action_delete) + "?") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    onDelete()
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun ResultContent(report: ApplianceCostReport) {
    val fmt = rememberFormatters()
    var period by rememberSaveable { mutableStateOf(Period.YEAR) }
    val year = report[Period.YEAR]
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Capa gráfica donde se "graba" la tarjeta del coste anual para poder compartirla como imagen.
    val graphicsLayer = rememberGraphicsLayer()
    val chooserTitle = stringResource(R.string.share_chooser)
    val shareText = stringResource(
        R.string.share_text,
        report.appliance.name,
        fmt.money(year.totalCost),
        fmt.kwh(year.totalKwh),
        fmt.money(report[Period.MONTH].totalCost),
    )
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ContentCard(
            Modifier.drawWithContent {
                graphicsLayer.record { this@drawWithContent.drawContent() }
                drawLayer(graphicsLayer)
            },
        ) {
            Text(stringResource(R.string.result_annual_cost), style = MaterialTheme.typography.titleMedium)
            Text(
                fmt.money(year.totalCost),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.testTag(TestTags.ANNUAL_COST).semantics { },
            )
            Text(stringResource(R.string.result_kwh_value, fmt.kwh(year.totalKwh)))
        }

        val periods = listOf(
            Period.DAY to R.string.result_day,
            Period.WEEK to R.string.result_week,
            Period.MONTH to R.string.result_month,
            Period.YEAR to R.string.result_year,
        )
        SegmentedChoice(periods, period) { period = it }

        val b = report[period]
        ContentCard {
            LabelValueRow(
                stringResource(R.string.result_kwh),
                stringResource(R.string.result_kwh_value, fmt.kwh(b.totalKwh)),
            )
            LabelValueRow(stringResource(R.string.result_energy), fmt.money(b.activeCost))
            LabelValueRow(stringResource(R.string.result_standby), fmt.money(b.standbyCost))
            LabelValueRow(stringResource(R.string.result_taxes), fmt.money(b.taxes))
            LabelValueRow(stringResource(R.string.result_total), fmt.money(b.totalCost), emphasize = true)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = {
                ShareHelper.shareText(context, shareText, chooserTitle)
            }, modifier = Modifier.weight(1f)) {
                Icon(Icons.Outlined.Share, contentDescription = null)
                Text(stringResource(R.string.share_as_text), Modifier.padding(start = 4.dp))
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val bitmap = graphicsLayer.toImageBitmap().asAndroidBitmap()
                        ShareHelper.shareImage(context, bitmap, chooserTitle)
                    }
                },
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.Image, contentDescription = null)
                Text(stringResource(R.string.share_as_image), Modifier.padding(start = 4.dp))
            }
        }
        InfoNote(stringResource(R.string.disclaimer_example_prices))
    }
}

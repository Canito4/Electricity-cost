package com.wattcoste.ui.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.data.io.BackupFormat
import com.wattcoste.ui.components.SectionTitle

/** Botones de exportar e importar, que se muestran al final de Ajustes. */
@Composable
fun BackupSection(viewModel: BackupViewModel = hiltViewModel()) {
    val message by viewModel.message.collectAsStateWithLifecycle()

    val exportJson =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BackupFormat.JSON.mimeType)) { uri ->
            uri?.let { viewModel.export(it, BackupFormat.JSON) }
        }
    val exportCsv =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BackupFormat.CSV.mimeType)) { uri ->
            uri?.let { viewModel.export(it, BackupFormat.CSV) }
        }
    val import = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(viewModel::import)
    }

    SectionTitle(stringResource(R.string.backup_title))
    OutlinedButton(onClick = { exportJson.launch("wattcoste.json") }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.backup_export_json))
    }
    OutlinedButton(onClick = { exportCsv.launch("wattcoste.csv") }, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.backup_export_csv))
    }
    OutlinedButton(
        onClick = {
            import.launch(arrayOf("application/json", "text/csv", "text/comma-separated-values", "text/plain"))
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(stringResource(R.string.backup_import))
    }
    Text(stringResource(R.string.backup_import_warning), style = MaterialTheme.typography.bodySmall)

    message?.let {
        val text = when (it) {
            BackupMessage.Exported -> stringResource(R.string.backup_exported)
            is BackupMessage.Imported -> stringResource(R.string.backup_imported, it.count)
            is BackupMessage.Failed -> stringResource(R.string.backup_error, it.reason)
        }
        // Región "viva": el lector de pantalla anuncia el resultado.
        Text(
            text,
            Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

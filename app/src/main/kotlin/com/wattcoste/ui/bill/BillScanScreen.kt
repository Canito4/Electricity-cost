package com.wattcoste.ui.bill

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wattcoste.R
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.model.ValidationError
import com.wattcoste.ui.components.InfoNote
import com.wattcoste.ui.components.NumberField
import com.wattcoste.ui.components.TestTags
import com.wattcoste.ui.components.testTagCompat
import com.wattcoste.ui.editor.SegmentedChoice
import java.io.File

/** Pantalla «Leer factura»: foto → OCR → revisar precios → guardar en Ajustes. */
@Composable
fun BillScanRoute(onBack: () -> Unit, onSaved: () -> Unit, viewModel: BillScanViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(state.step) {
        if (state.step == BillStep.SAVED) onSaved()
    }
    BillScanScreen(
        state = state,
        onBack = onBack,
        onImage = viewModel::onImage,
        onFormChange = viewModel::onFormChange,
        onSave = viewModel::save,
        onRetry = viewModel::retry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillScanScreen(
    state: BillScanUiState,
    onBack: () -> Unit,
    onImage: (Uri) -> Unit,
    onFormChange: (BillForm) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.bill_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.step) {
                BillStep.PICK -> PickImage(state.readError, onImage)
                BillStep.READING -> Reading()
                BillStep.REVIEW, BillStep.SAVED -> Review(state, onFormChange, onSave, onRetry)
            }
        }
    }
}

@Composable
private fun PickImage(readError: Boolean, onImage: (Uri) -> Unit) {
    val context = LocalContext.current
    var photoUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    val takePicture = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val uri = photoUri
        if (ok && uri != null) onImage(uri)
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onImage(uri)
    }

    InfoNote(stringResource(R.string.bill_intro))
    if (readError) {
        Text(
            stringResource(R.string.bill_read_error),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    Button(
        onClick = {
            val uri = newPhotoUri(context)
            photoUri = uri
            takePicture.launch(uri)
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(Icons.Outlined.PhotoCamera, contentDescription = null)
        Text(stringResource(R.string.bill_take_photo), Modifier.padding(start = 8.dp))
    }
    OutlinedButton(
        onClick = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        modifier = Modifier.fillMaxWidth().testTagCompat(TestTags.BILL_PICK_IMAGE),
    ) {
        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
        Text(stringResource(R.string.bill_pick_image), Modifier.padding(start = 8.dp))
    }
    Text(stringResource(R.string.bill_tips), style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun Reading() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CircularProgressIndicator()
        Text(stringResource(R.string.bill_reading))
    }
}

@Composable
private fun Review(state: BillScanUiState, onFormChange: (BillForm) -> Unit, onSave: () -> Unit, onRetry: () -> Unit) {
    val form = state.form
    fun errorOf(field: BillField, text: String): ValidationError? = when {
        field !in state.invalid -> null
        text.isBlank() -> ValidationError.REQUIRED
        else -> ValidationError.NOT_POSITIVE
    }
    var showText by rememberSaveable { mutableStateOf(false) }

    if (state.nothingFound) {
        Text(
            stringResource(R.string.bill_nothing_found),
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
    InfoNote(stringResource(R.string.bill_review_note))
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
            errorOf(BillField.SIMPLE_PRICE, form.simplePrice),
            testTag = TestTags.BILL_SIMPLE_PRICE,
        )
    } else {
        NumberField(
            form.peakPrice,
            { onFormChange(form.copy(peakPrice = it)) },
            R.string.settings_peak_price,
            Modifier.fillMaxWidth(),
            errorOf(BillField.PEAK_PRICE, form.peakPrice),
        )
        NumberField(
            form.flatPrice,
            { onFormChange(form.copy(flatPrice = it)) },
            R.string.settings_flat_price,
            Modifier.fillMaxWidth(),
            errorOf(BillField.FLAT_PRICE, form.flatPrice),
        )
        NumberField(
            form.offPeakPrice,
            { onFormChange(form.copy(offPeakPrice = it)) },
            R.string.settings_off_peak_price,
            Modifier.fillMaxWidth(),
            errorOf(BillField.OFF_PEAK_PRICE, form.offPeakPrice),
        )
    }
    Button(onClick = onSave, modifier = Modifier.fillMaxWidth().testTagCompat(TestTags.BILL_SAVE)) {
        Text(stringResource(R.string.bill_save))
    }
    OutlinedButton(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
        Text(stringResource(R.string.bill_retry))
    }
    if (state.recognizedText.isNotBlank()) {
        TextButton(onClick = { showText = !showText }) {
            Text(stringResource(if (showText) R.string.bill_hide_text else R.string.bill_show_text))
        }
        if (showText) {
            Card(Modifier.fillMaxWidth()) {
                Text(
                    state.recognizedText,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }
    }
}

/** Fichero temporal en la caché (compartida con el `FileProvider`) donde la cámara guarda la foto. */
private fun newPhotoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "shared").apply { mkdirs() }
    val file = File(dir, "bill_photo.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

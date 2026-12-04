package com.wattcoste.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wattcoste.data.io.BackupCodec
import com.wattcoste.data.io.BackupFormat
import com.wattcoste.data.io.BackupFormatException
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Resultado de la última operación de exportar/importar, para mostrarlo en pantalla. */
sealed interface BackupMessage {
    data object Exported : BackupMessage

    data class Imported(val count: Int) : BackupMessage

    data class Failed(val reason: String) : BackupMessage
}

/**
 * Exporta e importa los datos de la app usando ficheros que elige el usuario
 * (Storage Access Framework, sin permisos de almacenamiento).
 */
@HiltViewModel
class BackupViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val applianceRepository: ApplianceRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _message = MutableStateFlow<BackupMessage?>(null)
    val message: StateFlow<BackupMessage?> = _message.asStateFlow()

    /** Escribe la copia en [uri] con el formato indicado. */
    fun export(uri: Uri, format: BackupFormat) {
        viewModelScope.launch {
            _message.value = try {
                val appliances = applianceRepository.observeAll().first()
                val text = when (format) {
                    BackupFormat.JSON -> BackupCodec.toJson(appliances, settingsRepository.settings.first())
                    BackupFormat.CSV -> BackupCodec.toCsv(appliances)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) }
                        ?: throw IOException("No se puede escribir el fichero")
                }
                BackupMessage.Exported
            } catch (e: IOException) {
                BackupMessage.Failed(e.message.orEmpty())
            }
        }
    }

    /** Lee [uri] (JSON o CSV, se detecta por el contenido) y sustituye los datos actuales. */
    fun import(uri: Uri) {
        viewModelScope.launch {
            _message.value = try {
                val text = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                        ?: throw IOException("No se puede leer el fichero")
                }
                val data = if (text.trimStart().startsWith(
                        "{",
                    )
                ) {
                    BackupCodec.fromJson(text)
                } else {
                    BackupCodec.fromCsv(text)
                }
                applianceRepository.replaceAll(data.appliances)
                data.settings?.let { settingsRepository.update(it) }
                BackupMessage.Imported(data.appliances.size)
            } catch (e: IOException) {
                BackupMessage.Failed(e.message.orEmpty())
            } catch (e: BackupFormatException) {
                BackupMessage.Failed(e.message.orEmpty())
            }
        }
    }
}

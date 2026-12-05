package com.wattcoste.ui.editor

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.wattcoste.domain.model.ApplianceForm
import com.wattcoste.domain.model.ApplianceValidation
import com.wattcoste.domain.model.ValidationError
import com.wattcoste.domain.model.toForm
import com.wattcoste.domain.preset.AppliancePreset
import com.wattcoste.domain.preset.PresetCatalog
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.usecase.ValidateApplianceInputUseCase
import com.wattcoste.ui.navigation.EditorRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.DecimalFormatSymbols
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado del editor.
 *
 * @property isNew `true` si se está creando un aparato (se muestra el buscador de presets).
 * @property form valores escritos por el usuario.
 * @property errors errores de validación del último intento de guardar.
 * @property presetQuery texto del buscador de presets.
 * @property savedId id del aparato guardado; cuando deja de ser `null`, la UI navega al resultado.
 */
data class EditorUiState(
    val isNew: Boolean = true,
    val form: ApplianceForm = ApplianceForm(),
    val errors: Map<ApplianceForm.Field, ValidationError> = emptyMap(),
    val presetQuery: String = "",
    val savedId: Long? = null,
)

/**
 * ViewModel del editor de electrodomésticos: carga el aparato (si se edita), aplica presets,
 * valida y guarda.
 */
@HiltViewModel
class EditorViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ApplianceRepository,
    private val validate: ValidateApplianceInputUseCase,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<EditorRoute>()
    private val decimalSeparator = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator

    private val _uiState = MutableStateFlow(EditorUiState(isNew = route.id == 0L))
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    /** Presets disponibles (siempre todos; la UI filtra por nombre traducido). */
    val presets: List<AppliancePreset> = PresetCatalog.all

    init {
        if (route.id != 0L) {
            viewModelScope.launch {
                repository.observe(route.id).first()?.let { appliance ->
                    _uiState.update { it.copy(form = appliance.toForm().localized()) }
                }
            }
        }
    }

    /** El usuario ha cambiado algún campo. Se borra el error de los campos que cambian. */
    fun onFormChange(form: ApplianceForm) {
        _uiState.update { it.copy(form = form, errors = emptyMap()) }
    }

    fun onPresetQueryChange(query: String) {
        _uiState.update { it.copy(presetQuery = query) }
    }

    /**
     * Rellena el formulario con un preset.
     *
     * @param name nombre traducido del preset, que se usa como nombre del aparato.
     */
    fun onPresetSelected(preset: AppliancePreset, name: String) {
        _uiState.update { it.copy(form = preset.toForm(name).localized(), errors = emptyMap()) }
    }

    /** Valida y guarda. Si hay errores, se muestran junto a cada campo. */
    fun save() {
        when (val result = validate(_uiState.value.form)) {
            is ApplianceValidation.Invalid -> _uiState.update { it.copy(errors = result.errors) }
            is ApplianceValidation.Valid -> viewModelScope.launch {
                val id = repository.save(result.appliance)
                _uiState.update { it.copy(savedId = id) }
            }
        }
    }

    /** Muestra los decimales con el separador del idioma (coma en español). */
    private fun ApplianceForm.localized(): ApplianceForm {
        fun String.loc() = replace('.', decimalSeparator)
        return copy(
            power = power.loc(),
            annualKwh = annualKwh.loc(),
            dutyCyclePct = dutyCyclePct.loc(),
            standbyW = standbyW.loc(),
            standbyHours = standbyHours.loc(),
            peakPct = peakPct.loc(),
            flatPct = flatPct.loc(),
            offPeakPct = offPeakPct.loc(),
            purchasePrice = purchasePrice.loc(),
        )
    }
}

package com.wattcoste.ui.compare

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceForm
import com.wattcoste.domain.model.ApplianceValidation
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.ModelComparison
import com.wattcoste.domain.model.Scenario
import com.wattcoste.domain.model.ScenarioComparison
import com.wattcoste.domain.model.ValidationError
import com.wattcoste.domain.model.toForm
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.SettingsRepository
import com.wattcoste.domain.usecase.CompareModelsUseCase
import com.wattcoste.domain.usecase.CompareScenariosUseCase
import com.wattcoste.domain.usecase.ValidateApplianceInputUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

/** Modo del comparador. */
enum class CompareMode {
    /** Varios usos del mismo aparato. */
    SCENARIOS,

    /** Modelo antiguo frente a modelo nuevo. */
    MODELS,
}

/** Lo que el usuario ha escrito en el comparador. */
data class CompareInput(
    val mode: CompareMode = CompareMode.SCENARIOS,
    val scenarios: List<ApplianceForm> = emptyList(),
    val oldModel: ApplianceForm = ApplianceForm(),
    val newModel: ApplianceForm = ApplianceForm(),
)

/**
 * Estado del comparador.
 *
 * @property scenarioErrors errores de cada escenario (misma posición que en [CompareInput.scenarios]).
 * @property scenarioResult resultado si todos los escenarios son válidos.
 * @property modelResult resultado si ambos modelos son válidos.
 */
data class CompareUiState(
    val input: CompareInput = CompareInput(),
    val savedAppliances: List<Appliance> = emptyList(),
    val scenarioErrors: List<Map<ApplianceForm.Field, ValidationError>> = emptyList(),
    val scenarioResult: ScenarioComparison? = null,
    val oldModelErrors: Map<ApplianceForm.Field, ValidationError> = emptyMap(),
    val newModelErrors: Map<ApplianceForm.Field, ValidationError> = emptyMap(),
    val modelResult: ModelComparison? = null,
)

/**
 * ViewModel del comparador. Valida y calcula en cada cambio, y también cuando cambian los ajustes
 * de tarifa, así que el resultado siempre está al día.
 */
@HiltViewModel
class CompareViewModel @Inject constructor(
    applianceRepository: ApplianceRepository,
    settingsRepository: SettingsRepository,
    private val validate: ValidateApplianceInputUseCase,
    private val compareScenarios: CompareScenariosUseCase,
    private val compareModels: CompareModelsUseCase,
) : ViewModel() {

    private val input = MutableStateFlow(
        CompareInput(
            scenarios = listOf(
                ApplianceForm(name = "A", power = "2000", hours = "1", daysPerWeek = "4"),
                ApplianceForm(name = "B", power = "2000", hours = "1", daysPerWeek = "4"),
            ),
            oldModel = ApplianceForm(name = "", inputMode = ApplianceForm.InputMode.ENERGY_LABEL, annualKwh = "400"),
            newModel = ApplianceForm(name = "", inputMode = ApplianceForm.InputMode.ENERGY_LABEL, annualKwh = "200"),
        ),
    )

    val uiState: StateFlow<CompareUiState> =
        combine(input, applianceRepository.observeAll(), settingsRepository.settings) { input, saved, settings ->
            compute(input, saved, settings)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CompareUiState(input = input.value))

    fun setMode(mode: CompareMode) = input.update { it.copy(mode = mode) }

    fun updateScenario(index: Int, form: ApplianceForm) =
        input.update { it.copy(scenarios = it.scenarios.toMutableList().also { list -> list[index] = form }) }

    /** Añade un escenario copiando el último (máximo [MAX_SCENARIOS]). */
    fun addScenario() = input.update {
        if (it.scenarios.size >= MAX_SCENARIOS) {
            it
        } else {
            val copy = it.scenarios.last().copy(name = ('A' + it.scenarios.size).toString())
            it.copy(scenarios = it.scenarios + copy)
        }
    }

    /** Quita un escenario (siempre quedan al menos 2). */
    fun removeScenario(index: Int) = input.update {
        if (it.scenarios.size <=
            MIN_SCENARIOS
        ) {
            it
        } else {
            it.copy(scenarios = it.scenarios.filterIndexed { i, _ -> i != index })
        }
    }

    /** Usa un aparato guardado como base de todos los escenarios. */
    fun loadScenariosFrom(appliance: Appliance) = input.update { current ->
        val base = appliance.toForm()
        current.copy(
            scenarios = current.scenarios.mapIndexed { i, _ ->
                base.copy(id = 0, name = ('A' + i).toString())
            },
        )
    }

    /** Usa un aparato guardado como modelo antiguo. */
    fun loadOldModelFrom(appliance: Appliance) = input.update { it.copy(oldModel = appliance.toForm().copy(id = 0)) }

    fun updateOldModel(form: ApplianceForm) = input.update { it.copy(oldModel = form) }

    fun updateNewModel(form: ApplianceForm) = input.update { it.copy(newModel = form) }

    private fun compute(input: CompareInput, saved: List<Appliance>, settings: EnergySettings): CompareUiState {
        // Los nombres vacíos no impiden comparar: se usa un nombre provisional.
        fun validateForm(form: ApplianceForm, fallbackName: String) =
            validate(if (form.name.isBlank()) form.copy(name = fallbackName) else form)

        val scenarioValidations = input.scenarios.mapIndexed { i, form -> validateForm(form, ('A' + i).toString()) }
        val scenarioErrors = scenarioValidations.map { (it as? ApplianceValidation.Invalid)?.errors.orEmpty() }
        val scenarioResult = if (scenarioValidations.all { it is ApplianceValidation.Valid }) {
            val scenarios = scenarioValidations.map { (it as ApplianceValidation.Valid).appliance }
                .map { Scenario(it.name, it) }
            compareScenarios(scenarios, settings)
        } else {
            null
        }

        val oldValidation = validateForm(input.oldModel, OLD_NAME)
        val newValidation = validateForm(input.newModel, NEW_NAME)
        val modelResult = if (oldValidation is ApplianceValidation.Valid &&
            newValidation is ApplianceValidation.Valid
        ) {
            compareModels(oldValidation.appliance, newValidation.appliance, settings)
        } else {
            null
        }

        return CompareUiState(
            input = input,
            savedAppliances = saved,
            scenarioErrors = scenarioErrors,
            scenarioResult = scenarioResult,
            oldModelErrors = (oldValidation as? ApplianceValidation.Invalid)?.errors.orEmpty(),
            newModelErrors = (newValidation as? ApplianceValidation.Invalid)?.errors.orEmpty(),
            modelResult = modelResult,
        )
    }

    companion object {
        const val MIN_SCENARIOS = 2
        const val MAX_SCENARIOS = 4
        private const val OLD_NAME = "old"
        private const val NEW_NAME = "new"
        private const val STOP_TIMEOUT_MS = 5_000L
    }
}

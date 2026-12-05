package com.wattcoste.ui.result

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.wattcoste.domain.model.ApplianceCostReport
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.SettingsRepository
import com.wattcoste.domain.usecase.CalculateApplianceCostUseCase
import com.wattcoste.ui.navigation.ResultRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado de la pantalla de resultado. */
sealed interface ResultUiState {
    data object Loading : ResultUiState

    /** El aparato se ha borrado o no existe. */
    data object NotFound : ResultUiState

    data class Ready(val report: ApplianceCostReport) : ResultUiState
}

/**
 * ViewModel del resultado detallado. Se recalcula si cambian el aparato o los ajustes.
 */
@HiltViewModel
class ResultViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ApplianceRepository,
    settingsRepository: SettingsRepository,
    calculateCost: CalculateApplianceCostUseCase,
) : ViewModel() {

    private val id = savedStateHandle.toRoute<ResultRoute>().id

    val uiState: StateFlow<ResultUiState> =
        combine(repository.observe(id), settingsRepository.settings) { appliance, settings ->
            if (appliance == null) ResultUiState.NotFound else ResultUiState.Ready(calculateCost(appliance, settings))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), ResultUiState.Loading)

    /** Borra el aparato; la UI vuelve atrás. */
    fun delete() {
        viewModelScope.launch { repository.delete(id) }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

package com.wattcoste.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wattcoste.domain.model.HouseholdSummary
import com.wattcoste.domain.model.SavingTip
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.SettingsRepository
import com.wattcoste.domain.usecase.CalculateHouseholdSummaryUseCase
import com.wattcoste.domain.usecase.GenerateSavingTipsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** Estado de la pantalla Mi hogar. */
sealed interface HomeUiState {
    /** Cargando datos de la base de datos. */
    data object Loading : HomeUiState

    /** Datos listos. [summary] tiene la lista vacía si no hay aparatos. */
    data class Ready(val summary: HouseholdSummary, val tips: List<SavingTip>) : HomeUiState
}

/**
 * ViewModel de Mi hogar.
 *
 * Combina los aparatos guardados con los ajustes: si cambia cualquiera de los dos (p. ej. la tarifa
 * en Ajustes), el resumen se recalcula al momento.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    applianceRepository: ApplianceRepository,
    settingsRepository: SettingsRepository,
    calculateSummary: CalculateHouseholdSummaryUseCase,
    generateTips: GenerateSavingTipsUseCase,
) : ViewModel() {

    val uiState: StateFlow<HomeUiState> =
        combine(applianceRepository.observeAll(), settingsRepository.settings) { appliances, settings ->
            val summary = calculateSummary(appliances, settings)
            HomeUiState.Ready(summary, generateTips(summary, settings))
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), HomeUiState.Loading)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}

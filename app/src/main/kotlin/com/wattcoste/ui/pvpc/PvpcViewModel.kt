package com.wattcoste.ui.pvpc

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.CheapestWindow
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.repository.ApplianceRepository
import com.wattcoste.domain.repository.PvpcDay
import com.wattcoste.domain.repository.PvpcRepository
import com.wattcoste.domain.repository.SettingsRepository
import com.wattcoste.domain.usecase.ApplyTaxesUseCase
import com.wattcoste.domain.usecase.CalculateDailyEnergyUseCase
import com.wattcoste.domain.usecase.FindCheapestWindowUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado de la pantalla Mejor hora.
 *
 * @property day precios descargados (o de la caché); `null` si no hay ninguno.
 * @property hours duración del uso en horas para buscar la franja.
 * @property selectedAppliance aparato elegido para estimar el coste de una puesta en marcha.
 * @property window franja más barata.
 * @property costPerUse coste estimado (con impuestos) de un día de uso del aparato en esa franja.
 */
data class PvpcUiState(
    val loading: Boolean = true,
    val day: PvpcDay? = null,
    val hours: Int = DEFAULT_HOURS,
    val appliances: List<Appliance> = emptyList(),
    val selectedAppliance: Appliance? = null,
    val window: CheapestWindow? = null,
    val costPerUse: BigDecimal? = null,
) {
    companion object {
        const val DEFAULT_HOURS = 2
        const val MAX_HOURS = 12
    }
}

/**
 * ViewModel de Mejor hora: descarga el PVPC de hoy (con caché sin conexión) y busca las N horas
 * consecutivas más baratas para un aparato.
 */
@HiltViewModel
class PvpcViewModel @Inject constructor(
    private val pvpcRepository: PvpcRepository,
    applianceRepository: ApplianceRepository,
    settingsRepository: SettingsRepository,
    private val findCheapestWindow: FindCheapestWindowUseCase,
    private val dailyEnergy: CalculateDailyEnergyUseCase,
    private val applyTaxes: ApplyTaxesUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val loading = MutableStateFlow(true)
    private val day = MutableStateFlow<PvpcDay?>(null)
    private val hours = MutableStateFlow(PvpcUiState.DEFAULT_HOURS)
    private val selectedId = MutableStateFlow<Long?>(null)

    val uiState: StateFlow<PvpcUiState> = combine(
        combine(loading, day, hours, selectedId) { l, d, h, s -> Inputs(l, d, h, s) },
        applianceRepository.observeAll(),
        settingsRepository.settings,
    ) { inputs, appliances, settings ->
        val selected = appliances.firstOrNull { it.id == inputs.selectedId }
        val window = inputs.day?.let { findCheapestWindow(it.prices, inputs.hours) }
        val cost = if (selected != null && window != null) {
            val kwh = dailyEnergy(selected.consumption, selected.standby).activeKwh
            applyTaxes(kwh * window.averagePrice, settings.taxes).total
        } else {
            null
        }
        PvpcUiState(inputs.loading, inputs.day, inputs.hours, appliances, selected, window, cost)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PvpcUiState())

    init {
        refresh()
    }

    /** Vuelve a descargar los precios de hoy. */
    fun refresh() {
        viewModelScope.launch {
            loading.value = true
            day.value = pvpcRepository.getPrices(LocalDate.now(clock))
            loading.value = false
        }
    }

    fun setHours(value: Int) {
        hours.value = value.coerceIn(1, PvpcUiState.MAX_HOURS)
    }

    /** Elige un aparato; la duración se ajusta a su tiempo de uso (redondeado hacia arriba). */
    fun selectAppliance(appliance: Appliance?) {
        selectedId.value = appliance?.id
        val minutes = (appliance?.consumption as? Consumption.ByPower)?.usageMinutesPerDay ?: return
        hours.update { ((minutes + MINUTES_PER_HOUR - 1) / MINUTES_PER_HOUR).coerceIn(1, PvpcUiState.MAX_HOURS) }
    }

    private data class Inputs(val loading: Boolean, val day: PvpcDay?, val hours: Int, val selectedId: Long?)

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val MINUTES_PER_HOUR = 60
    }
}

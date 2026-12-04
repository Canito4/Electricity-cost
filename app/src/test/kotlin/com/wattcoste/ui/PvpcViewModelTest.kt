package com.wattcoste.ui

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.HourlyPrice
import com.wattcoste.domain.model.TaxConfig
import com.wattcoste.domain.repository.PvpcDay
import com.wattcoste.domain.repository.PvpcRepository
import com.wattcoste.domain.usecase.ApplyTaxesUseCase
import com.wattcoste.domain.usecase.CalculateDailyEnergyUseCase
import com.wattcoste.domain.usecase.FindCheapestWindowUseCase
import com.wattcoste.ui.pvpc.PvpcViewModel
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test

/** Comprueba la recomendación de franja y el coste estimado con los precios PVPC. */
@OptIn(ExperimentalCoroutinesApi::class)
class PvpcViewModelTest {
    // Precios: la franja 3-5 h es la más barata (0,05 y 0,06 €/kWh).
    private val prices = (0..23).map { hour ->
        HourlyPrice(
            hour,
            BigDecimal(
                if (hour == 3) {
                    "0.05"
                } else if (hour == 4) {
                    "0.06"
                } else {
                    "0.20"
                },
            ),
        )
    }
    private val day = PvpcDay(LocalDate.of(2026, 12, 4), prices, Instant.EPOCH, fromCache = true)
    private val washer = Appliance(
        id = 1,
        name = "Lavadora",
        category = ApplianceCategory.WASHING_MACHINE,
        consumption = Consumption.ByPower(BigDecimal(1000), 90, 4),
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(available: PvpcDay?) = PvpcViewModel(
        object : PvpcRepository {
            override suspend fun getPrices(date: LocalDate) = available
        },
        FakeApplianceRepository(listOf(washer)),
        FakeSettingsRepository(EnergySettings(taxes = TaxConfig(BigDecimal.ZERO, BigDecimal.ZERO))),
        FindCheapestWindowUseCase(),
        CalculateDailyEnergyUseCase(),
        ApplyTaxesUseCase(),
        Clock.fixed(Instant.parse("2026-12-04T10:00:00Z"), ZoneOffset.UTC),
    )

    @Test
    fun recommendsCheapestWindowAndEstimatesCost() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(day)
        vm.uiState.launchIn(backgroundScope)
        vm.selectAppliance(washer)

        val state = vm.uiState.first { it.costPerUse != null }
        // 90 minutos -> 2 horas; franja 3-5 h con precio medio 0,055 €/kWh.
        assertThat(state.hours).isEqualTo(2)
        assertThat(state.window!!.startHour).isEqualTo(3)
        assertThat(state.window!!.averagePrice.compareTo(BigDecimal("0.055"))).isEqualTo(0)
        // 1,5 kWh × 0,055 = 0,0825 € (sin impuestos en este test).
        assertThat(state.costPerUse!!.compareTo(BigDecimal("0.0825"))).isEqualTo(0)
        assertThat(state.day!!.fromCache).isTrue()
    }

    @Test
    fun withoutDataShowsNothing() = runTest(UnconfinedTestDispatcher()) {
        val vm = viewModel(null)
        vm.uiState.launchIn(backgroundScope)
        val state = vm.uiState.first { !it.loading }
        assertThat(state.day).isNull()
        assertThat(state.window).isNull()
    }
}

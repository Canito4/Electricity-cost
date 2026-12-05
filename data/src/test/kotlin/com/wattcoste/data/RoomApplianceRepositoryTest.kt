package com.wattcoste.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.wattcoste.data.local.db.WattCosteDatabase
import com.wattcoste.data.repository.RoomApplianceRepository
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal
import java.time.Clock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Comprueba que los aparatos se guardan y se leen sin perder datos ni precisión. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RoomApplianceRepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        WattCosteDatabase::class.java,
    )
        .allowMainThreadQueries()
        .build()
    private val repository = RoomApplianceRepository(db.applianceDao(), Clock.systemUTC())

    @After
    fun tearDown() = db.close()

    private val washer = Appliance(
        name = "Lavadora",
        category = ApplianceCategory.WASHING_MACHINE,
        presetId = "washing_machine",
        consumption = Consumption.ByPower(BigDecimal("2000"), 90, 4, BigDecimal("40.5")),
        standby = StandbyUsage(BigDecimal("0.75"), BigDecimal("22.5")),
        touDistribution = TouDistribution.StartHour(22),
        purchasePrice = BigDecimal("499.99"),
    )

    @Test
    fun saveAndReadRoundTrip() = runTest {
        val id = repository.save(washer)
        val stored = repository.observe(id).first()
        assertThat(stored).isEqualTo(washer.copy(id = id))
    }

    @Test
    fun energyLabelAndPercentagesRoundTrip() = runTest {
        val fridge = washer.copy(
            consumption = Consumption.ByEnergyLabel(BigDecimal("250")),
            touDistribution = TouDistribution.Percentages(BigDecimal("10"), BigDecimal("20"), BigDecimal("70")),
            purchasePrice = null,
        )
        val id = repository.save(fridge)
        assertThat(repository.observe(id).first()).isEqualTo(fridge.copy(id = id))
    }

    @Test
    fun updateKeepsIdAndOrder() = runTest {
        val first = repository.save(washer)
        val second = repository.save(washer.copy(name = "Secadora"))
        repository.save(washer.copy(id = first, name = "Lavadora nueva"))
        val all = repository.observeAll().first()
        assertThat(all.map { it.id }).containsExactly(first, second).inOrder()
        assertThat(all.first().name).isEqualTo("Lavadora nueva")
    }

    @Test
    fun deleteAndReplaceAll() = runTest {
        val id = repository.save(washer)
        repository.delete(id)
        assertThat(repository.observeAll().first()).isEmpty()

        repository.replaceAll(listOf(washer, washer.copy(name = "B")))
        assertThat(repository.observeAll().first().map { it.name }).containsExactly("Lavadora", "B").inOrder()
    }
}

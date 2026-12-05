package com.wattcoste.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.common.truth.Truth.assertThat
import com.wattcoste.data.local.db.WattCosteDatabase
import com.wattcoste.data.remote.PvpcParser
import com.wattcoste.data.remote.ReeApi
import com.wattcoste.data.remote.ReeAttributes
import com.wattcoste.data.remote.ReeResponse
import com.wattcoste.data.remote.ReeSeries
import com.wattcoste.data.remote.ReeValue
import com.wattcoste.data.repository.CachedPvpcRepository
import java.io.IOException
import java.math.BigDecimal
import java.time.Clock
import java.time.LocalDate
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class PvpcParserTest {
    @Test
    fun parsesPvpcSeriesAndConvertsToEurPerKwh() {
        val response = ReeResponse(
            listOf(
                ReeSeries(
                    "Precio mercado spot (€/MWh)",
                    "600",
                    ReeAttributes("Spot", listOf(ReeValue(50.0, "2026-12-04T00:00:00.000+01:00"))),
                ),
                ReeSeries(
                    "PVPC (€/MWh)",
                    "1001",
                    ReeAttributes(
                        "PVPC",
                        listOf(
                            ReeValue(120.0, "2026-12-04T01:00:00.000+01:00"),
                            ReeValue(100.5, "2026-12-04T00:00:00.000+01:00"),
                        ),
                    ),
                ),
            ),
        )
        val prices = PvpcParser.parse(response)
        assertThat(prices.map { it.hour }).containsExactly(0, 1).inOrder()
        assertThat(prices[0].pricePerKwh.compareTo(BigDecimal("0.1005"))).isEqualTo(0)
        assertThat(prices[1].pricePerKwh.compareTo(BigDecimal("0.12"))).isEqualTo(0)
    }

    @Test
    fun averagesQuarterHourValues() {
        val values = listOf(100.0, 110.0, 120.0, 130.0).mapIndexed { i, v ->
            ReeValue(v, "2026-12-04T05:%02d:00.000+01:00".format(i * 15))
        }
        val prices = PvpcParser.parse(ReeResponse(listOf(ReeSeries("PVPC", "1001", ReeAttributes("PVPC", values)))))
        assertThat(prices.single().pricePerKwh.compareTo(BigDecimal("0.115"))).isEqualTo(0)
    }

    @Test
    fun withoutPvpcSeriesReturnsEmpty() {
        assertThat(PvpcParser.parse(ReeResponse())).isEmpty()
    }
}

/** La caché permite ver el último dato sin conexión. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CachedPvpcRepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        WattCosteDatabase::class.java,
    )
        .allowMainThreadQueries()
        .build()

    @After
    fun tearDown() = db.close()

    private class FakeApi(var online: Boolean) : ReeApi {
        override suspend fun marketPrices(startDate: String, endDate: String, timeTrunc: String): ReeResponse {
            if (!online) throw IOException("sin red")
            val values = (0..23).map {
                ReeValue(100.0 + it, "${startDate.substring(0, 10)}T%02d:00:00.000+01:00".format(it))
            }
            return ReeResponse(listOf(ReeSeries("PVPC", "1001", ReeAttributes("PVPC", values))))
        }
    }

    @Test
    fun downloadsCachesAndServesOffline() = runTest {
        val api = FakeApi(online = true)
        val repository = CachedPvpcRepository(api, db.pvpcDao(), Clock.systemUTC())
        val day = LocalDate.of(2026, 12, 4)

        val online = repository.getPrices(day)!!
        assertThat(online.fromCache).isFalse()
        assertThat(online.prices).hasSize(24)

        api.online = false
        val offline = repository.getPrices(day)!!
        assertThat(offline.fromCache).isTrue()
        assertThat(offline.prices).isEqualTo(online.prices)

        // Otro día sin red: se ofrece el último dato guardado.
        val nextDay = repository.getPrices(day.plusDays(1))!!
        assertThat(nextDay.date).isEqualTo(day)
        assertThat(nextDay.fromCache).isTrue()
    }

    @Test
    fun noNetworkAndNoCacheReturnsNull() = runTest {
        val repository = CachedPvpcRepository(FakeApi(online = false), db.pvpcDao(), Clock.systemUTC())
        assertThat(repository.getPrices(LocalDate.of(2026, 12, 4))).isNull()
    }
}

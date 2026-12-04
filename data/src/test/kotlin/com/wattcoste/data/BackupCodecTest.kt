package com.wattcoste.data

import com.google.common.truth.Truth.assertThat
import com.wattcoste.data.io.BackupCodec
import com.wattcoste.data.io.BackupFormatException
import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.EnergySettings
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.model.Tariff
import com.wattcoste.domain.model.TouDistribution
import java.math.BigDecimal
import org.junit.Assert.assertThrows
import org.junit.Test

/** Exportar e importar debe devolver exactamente los mismos datos. */
class BackupCodecTest {
    private val appliances = listOf(
        Appliance(
            name = "Lavadora \"eco\", baño",
            category = ApplianceCategory.WASHING_MACHINE,
            presetId = "washing_machine",
            consumption = Consumption.ByPower(BigDecimal("2000"), 90, 4, BigDecimal("40.5")),
            standby = StandbyUsage(BigDecimal("0.75"), BigDecimal("22.5")),
            touDistribution = TouDistribution.StartHour(23),
            purchasePrice = BigDecimal("499.99"),
        ),
        Appliance(
            name = "Nevera",
            category = ApplianceCategory.FRIDGE,
            consumption = Consumption.ByEnergyLabel(BigDecimal("250")),
            touDistribution = TouDistribution.Percentages(BigDecimal("10"), BigDecimal("20"), BigDecimal("70")),
        ),
    )
    private val settings = EnergySettings().withTariff(
        Tariff.TimeOfUse(BigDecimal("0.21"), BigDecimal("0.13"), BigDecimal("0.08")),
    )

    @Test
    fun jsonRoundTripKeepsAppliancesAndSettings() {
        val data = BackupCodec.fromJson(BackupCodec.toJson(appliances, settings))
        assertThat(data.appliances).isEqualTo(appliances)
        assertThat(data.settings).isEqualTo(settings)
    }

    @Test
    fun csvRoundTripKeepsAppliancesEvenWithCommasAndQuotes() {
        val csv = BackupCodec.toCsv(appliances)
        assertThat(csv.lines().first()).isEqualTo(BackupCodec.CSV_COLUMNS.joinToString(","))
        val data = BackupCodec.fromCsv(csv)
        assertThat(data.appliances).isEqualTo(appliances)
        assertThat(data.settings).isNull()
    }

    @Test
    fun invalidFilesThrowClearErrors() {
        assertThrows(BackupFormatException::class.java) { BackupCodec.fromJson("no es json") }
        assertThrows(BackupFormatException::class.java) { BackupCodec.fromCsv("") }
        assertThrows(BackupFormatException::class.java) { BackupCodec.fromCsv("foo,bar\n1,2") }
        val badNumber = BackupCodec.CSV_COLUMNS.joinToString(",") + "\nTV,TV,,POWER,abc,,60,7,100,0,0,PERCENT,,,,,"
        assertThrows(BackupFormatException::class.java) { BackupCodec.fromCsv(badNumber) }
    }
}

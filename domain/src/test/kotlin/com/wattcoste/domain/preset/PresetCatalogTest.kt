package com.wattcoste.domain.preset

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.TestData
import com.wattcoste.domain.assertDecimal
import com.wattcoste.domain.model.ApplianceValidation
import com.wattcoste.domain.model.Period
import com.wattcoste.domain.usecase.CalculateApplianceCostUseCase
import com.wattcoste.domain.usecase.ValidateApplianceInputUseCase
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class PresetCatalogTest {
    @Test
    fun `hay al menos 20 presets con ids unicos`() {
        assertThat(PresetCatalog.all.size).isAtLeast(20)
        assertThat(PresetCatalog.all.map { it.id }).containsNoDuplicates()
    }

    @Test
    fun `todos los presets son validos`() {
        val validate = ValidateApplianceInputUseCase()
        PresetCatalog.all.forEach { preset ->
            assertThat(validate(preset.toForm(preset.id))).isInstanceOf(ApplianceValidation.Valid::class.java)
            assertThat(preset.powerW.signum()).isGreaterThan(0)
            assertThat(preset.usageMinutesPerDay).isIn(1..1440)
            assertThat(preset.daysPerWeek).isIn(1..7)
            assertThat(preset.dutyCyclePct).isAtMost(BigDecimal(100))
        }
    }

    @Test
    fun `nevera del preset cuesta unos 87,50 euros al año a 0,15`() {
        val fridge = PresetCatalog.byId("fridge")!!.toAppliance("Nevera")
        val year = CalculateApplianceCostUseCase()(fridge, TestData.defaultSettings)[Period.YEAR]
        // 1,26 kWh/día × 7 × 52 = 458,64 kWh × 0,15 = 68,796 € × 1,0511269632 × 1,21 = 87,50 €.
        assertDecimal(year.totalKwh, "458.64")
        assertDecimal(year.totalCost, "87.50", scale = 2)
    }

    @Test
    fun `formulario del preset separa horas y minutos`() {
        val form = PresetCatalog.byId("washing_machine")!!.toForm("Lavadora")
        assertThat(form.hours).isEqualTo("1")
        assertThat(form.minutes).isEqualTo("30")
    }
}

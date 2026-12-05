package com.wattcoste.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.ApplianceForm
import com.wattcoste.domain.model.ApplianceForm.Field
import com.wattcoste.domain.model.ApplianceValidation
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.TouDistribution
import com.wattcoste.domain.model.ValidationError
import java.math.BigDecimal
import org.junit.jupiter.api.Test

class ValidateApplianceInputUseCaseTest {
    private val useCase = ValidateApplianceInputUseCase()
    private val valid =
        ApplianceForm(
            name = "Horno",
            power = "2,2",
            powerUnit = ApplianceForm.PowerUnit.KILOWATTS,
            hours = "1",
            minutes = "30",
        )

    private fun errorsOf(form: ApplianceForm) = (useCase(form) as ApplianceValidation.Invalid).errors

    @Test
    fun `formulario correcto convierte kW a W y horas y minutos a minutos`() {
        val appliance = (useCase(valid) as ApplianceValidation.Valid).appliance
        val consumption = appliance.consumption as Consumption.ByPower
        assertThat(consumption.powerW.compareTo(BigDecimal(2200))).isEqualTo(0)
        assertThat(consumption.usageMinutesPerDay).isEqualTo(90)
        assertThat(appliance.name).isEqualTo("Horno")
    }

    @Test
    fun `acepta horas decimales con coma`() {
        val appliance = (useCase(valid.copy(hours = "1,5", minutes = "0")) as ApplianceValidation.Valid).appliance
        assertThat((appliance.consumption as Consumption.ByPower).usageMinutesPerDay).isEqualTo(90)
    }

    @Test
    fun `nombre obligatorio`() {
        assertThat(errorsOf(valid.copy(name = " "))).containsEntry(Field.NAME, ValidationError.REQUIRED)
    }

    @Test
    fun `potencia negativa cero o no numerica`() {
        assertThat(errorsOf(valid.copy(power = "-5"))).containsEntry(Field.POWER, ValidationError.NEGATIVE)
        assertThat(errorsOf(valid.copy(power = "0"))).containsEntry(Field.POWER, ValidationError.NOT_POSITIVE)
        assertThat(errorsOf(valid.copy(power = "abc"))).containsEntry(Field.POWER, ValidationError.NOT_A_NUMBER)
    }

    @Test
    fun `horas por dia no pueden superar 24`() {
        assertThat(errorsOf(valid.copy(hours = "25"))).containsEntry(Field.HOURS, ValidationError.HOURS_OUT_OF_RANGE)
        assertThat(
            errorsOf(valid.copy(hours = "24", minutes = "10")),
        ).containsEntry(Field.HOURS, ValidationError.HOURS_OUT_OF_RANGE)
        assertThat(useCase(valid.copy(hours = "24", minutes = "0"))).isInstanceOf(ApplianceValidation.Valid::class.java)
    }

    @Test
    fun `minutos dias y ciclo fuera de rango`() {
        assertThat(
            errorsOf(valid.copy(minutes = "75")),
        ).containsEntry(Field.MINUTES, ValidationError.MINUTES_OUT_OF_RANGE)
        assertThat(
            errorsOf(valid.copy(daysPerWeek = "8")),
        ).containsEntry(Field.DAYS_PER_WEEK, ValidationError.DAYS_OUT_OF_RANGE)
        assertThat(
            errorsOf(valid.copy(daysPerWeek = "0")),
        ).containsEntry(Field.DAYS_PER_WEEK, ValidationError.DAYS_OUT_OF_RANGE)
        assertThat(
            errorsOf(valid.copy(dutyCyclePct = "120")),
        ).containsEntry(Field.DUTY_CYCLE, ValidationError.PERCENT_OUT_OF_RANGE)
    }

    @Test
    fun `standby opcional pero no negativo`() {
        assertThat(
            useCase(valid.copy(standbyW = "", standbyHours = "")),
        ).isInstanceOf(ApplianceValidation.Valid::class.java)
        assertThat(errorsOf(valid.copy(standbyW = "-1"))).containsEntry(Field.STANDBY_W, ValidationError.NEGATIVE)
        assertThat(
            errorsOf(valid.copy(standbyHours = "30")),
        ).containsEntry(Field.STANDBY_HOURS, ValidationError.HOURS_OUT_OF_RANGE)
    }

    @Test
    fun `porcentajes por tramo deben sumar 100`() {
        val form = valid.copy(peakPct = "50", flatPct = "30", offPeakPct = "10")
        assertThat(errorsOf(form)).containsEntry(Field.TOU_PERCENTAGES, ValidationError.PERCENTAGES_DO_NOT_ADD_UP)
        val ok = useCase(valid.copy(peakPct = "50", flatPct = "30", offPeakPct = "20")) as ApplianceValidation.Valid
        assertThat(ok.appliance.touDistribution).isInstanceOf(TouDistribution.Percentages::class.java)
    }

    @Test
    fun `hora de inicio entre 0 y 23`() {
        val base = valid.copy(touMode = ApplianceForm.TouMode.START_HOUR)
        assertThat(
            errorsOf(base.copy(startHour = "24")),
        ).containsEntry(Field.START_HOUR, ValidationError.HOUR_OF_DAY_OUT_OF_RANGE)
        assertThat(errorsOf(base.copy(startHour = ""))).containsEntry(Field.START_HOUR, ValidationError.REQUIRED)
        val ok = useCase(base.copy(startHour = "22")) as ApplianceValidation.Valid
        assertThat(ok.appliance.touDistribution).isEqualTo(TouDistribution.StartHour(22))
    }

    @Test
    fun `modo etiqueta energetica solo necesita kWh al año`() {
        val form = ApplianceForm(name = "Nevera", inputMode = ApplianceForm.InputMode.ENERGY_LABEL, annualKwh = "250")
        val appliance = (useCase(form) as ApplianceValidation.Valid).appliance
        assertThat(appliance.consumption).isEqualTo(Consumption.ByEnergyLabel(BigDecimal("250")))
        assertThat(errorsOf(form.copy(annualKwh = "-3"))).containsEntry(Field.ANNUAL_KWH, ValidationError.NEGATIVE)
    }
}

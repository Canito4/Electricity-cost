package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.Appliance
import com.wattcoste.domain.model.ApplianceForm
import com.wattcoste.domain.model.ApplianceForm.Field
import com.wattcoste.domain.model.ApplianceValidation
import com.wattcoste.domain.model.Consumption
import com.wattcoste.domain.model.StandbyUsage
import com.wattcoste.domain.model.TouDistribution
import com.wattcoste.domain.model.ValidationError
import com.wattcoste.domain.util.Decimals
import java.math.BigDecimal
import javax.inject.Inject

/**
 * Valida el formulario de un electrodoméstico y, si es correcto, lo convierte en [Appliance].
 *
 * Reglas principales:
 * - Nombre obligatorio.
 * - Potencia > 0 (en W o kW) o, en modo etiqueta, kWh/año > 0.
 * - Horas/día entre 0 y 24, minutos entre 0 y 59, y el total no puede pasar de 24 h.
 * - Días/semana entre 1 y 7. Ciclo de trabajo entre 0 y 100 %.
 * - Standby opcional: si se rellena, potencia ≥ 0 y horas entre 0 y 24.
 * - Reparto por tramos: porcentajes de 0 a 100 que sumen 100, o una hora de inicio de 0 a 23.
 * - Precio de compra opcional, ≥ 0.
 *
 * Los números admiten coma o punto decimal.
 */
class ValidateApplianceInputUseCase @Inject constructor() {

    operator fun invoke(form: ApplianceForm): ApplianceValidation {
        val errors = linkedMapOf<Field, ValidationError>()

        /** Lee un decimal obligatorio y aplica [check]; registra el error si falla. */
        fun decimal(
            field: Field,
            text: String,
            required: Boolean = true,
            check: (BigDecimal) -> ValidationError? = { null },
        ): BigDecimal? {
            if (text.isBlank()) {
                if (required) errors[field] = ValidationError.REQUIRED
                return null
            }
            val value = Decimals.parseOrNull(text)
            val error = when {
                value == null -> ValidationError.NOT_A_NUMBER
                else -> check(value)
            }
            if (error != null) {
                errors[field] = error
                return null
            }
            return value
        }

        /** Lee un entero obligatorio dentro de [range]. */
        fun integer(field: Field, text: String, range: IntRange, outOfRange: ValidationError): Int? {
            if (text.isBlank()) {
                errors[field] = ValidationError.REQUIRED
                return null
            }
            val value = text.trim().toIntOrNull()
            when {
                value == null -> errors[field] = ValidationError.NOT_AN_INTEGER
                value !in range -> errors[field] = outOfRange
                else -> return value
            }
            return null
        }

        val positive: (BigDecimal) -> ValidationError? = {
            if (it.signum() <
                0
            ) {
                ValidationError.NEGATIVE
            } else if (it.signum() == 0) {
                ValidationError.NOT_POSITIVE
            } else {
                null
            }
        }
        val nonNegative: (BigDecimal) -> ValidationError? = { if (it.signum() < 0) ValidationError.NEGATIVE else null }
        val percent: (BigDecimal) -> ValidationError? = {
            if (it < BigDecimal.ZERO || it > Decimals.HUNDRED) ValidationError.PERCENT_OUT_OF_RANGE else null
        }
        val hoursOfDay: (BigDecimal) -> ValidationError? = {
            if (it < BigDecimal.ZERO || it > HOURS_PER_DAY) ValidationError.HOURS_OUT_OF_RANGE else null
        }

        val name = form.name.trim()
        if (name.isEmpty()) errors[Field.NAME] = ValidationError.REQUIRED

        // Consumo activo.
        val consumption: Consumption? = when (form.inputMode) {
            ApplianceForm.InputMode.ENERGY_LABEL ->
                decimal(Field.ANNUAL_KWH, form.annualKwh, check = positive)?.let { Consumption.ByEnergyLabel(it) }
            ApplianceForm.InputMode.POWER -> {
                val power = decimal(Field.POWER, form.power, check = positive)?.let {
                    if (form.powerUnit == ApplianceForm.PowerUnit.KILOWATTS) it * Decimals.THOUSAND else it
                }
                val hours = decimal(Field.HOURS, form.hours, check = hoursOfDay)
                val minutes =
                    integer(Field.MINUTES, form.minutes.ifBlank { "0" }, 0..59, ValidationError.MINUTES_OUT_OF_RANGE)
                val days = integer(Field.DAYS_PER_WEEK, form.daysPerWeek, 1..7, ValidationError.DAYS_OUT_OF_RANGE)
                val duty = decimal(Field.DUTY_CYCLE, form.dutyCyclePct, check = percent)

                // Horas decimales (p. ej. 1,5) + minutos -> minutos totales, como máximo 24 h.
                val totalMinutes = if (hours != null && minutes != null) {
                    val total = hours * Decimals.SIXTY + BigDecimal(minutes)
                    if (total > MINUTES_PER_DAY) {
                        errors[Field.HOURS] = ValidationError.HOURS_OUT_OF_RANGE
                        null
                    } else {
                        total.setScale(0, java.math.RoundingMode.HALF_UP).toInt()
                    }
                } else {
                    null
                }
                if (power != null && totalMinutes != null && days != null && duty != null) {
                    Consumption.ByPower(power, totalMinutes, days, duty)
                } else {
                    null
                }
            }
        }

        // Standby (opcional; vacío = 0).
        val standbyW = decimal(Field.STANDBY_W, form.standbyW, required = false, check = nonNegative) ?: BigDecimal.ZERO
        val standbyHours =
            decimal(Field.STANDBY_HOURS, form.standbyHours, required = false, check = hoursOfDay) ?: BigDecimal.ZERO

        // Reparto entre tramos.
        val distribution: TouDistribution? = when (form.touMode) {
            ApplianceForm.TouMode.START_HOUR ->
                integer(Field.START_HOUR, form.startHour, 0..23, ValidationError.HOUR_OF_DAY_OUT_OF_RANGE)
                    ?.let { TouDistribution.StartHour(it) }
            ApplianceForm.TouMode.PERCENTAGES -> {
                val values = listOf(form.peakPct, form.flatPct, form.offPeakPct).map {
                    val value = Decimals.parseOrNull(it.ifBlank { "0" })
                    when {
                        value == null -> {
                            errors[Field.TOU_PERCENTAGES] = ValidationError.NOT_A_NUMBER
                            null
                        }
                        percent(value) != null -> {
                            errors[Field.TOU_PERCENTAGES] = ValidationError.PERCENT_OUT_OF_RANGE
                            null
                        }
                        else -> value
                    }
                }
                if (values.any { it == null }) {
                    null
                } else {
                    val (peak, flat, offPeak) = values.requireNoNulls()
                    if ((peak + flat + offPeak).compareTo(Decimals.HUNDRED) != 0) {
                        errors[Field.TOU_PERCENTAGES] = ValidationError.PERCENTAGES_DO_NOT_ADD_UP
                        null
                    } else {
                        TouDistribution.Percentages(peak, flat, offPeak)
                    }
                }
            }
        }

        val purchasePrice = decimal(Field.PURCHASE_PRICE, form.purchasePrice, required = false, check = nonNegative)

        if (errors.isNotEmpty() || consumption == null || distribution == null) {
            return ApplianceValidation.Invalid(errors)
        }
        return ApplianceValidation.Valid(
            Appliance(
                id = form.id,
                name = name,
                category = form.category,
                presetId = form.presetId,
                consumption = consumption,
                standby = StandbyUsage(standbyW, standbyHours),
                touDistribution = distribution,
                purchasePrice = purchasePrice,
            ),
        )
    }

    private companion object {
        val HOURS_PER_DAY = BigDecimal(24)
        val MINUTES_PER_DAY = BigDecimal(24 * 60)
    }
}

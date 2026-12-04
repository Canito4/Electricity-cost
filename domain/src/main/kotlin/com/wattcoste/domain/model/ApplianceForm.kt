package com.wattcoste.domain.model

/**
 * Datos del formulario de alta/edición tal y como los escribe el usuario (texto sin validar).
 *
 * [com.wattcoste.domain.usecase.ValidateApplianceInputUseCase] lo convierte en un [Appliance]
 * válido o en una lista de errores por campo.
 */
data class ApplianceForm(
    val id: Long = 0,
    val name: String = "",
    val category: ApplianceCategory = ApplianceCategory.OTHER,
    val presetId: String? = null,
    val inputMode: InputMode = InputMode.POWER,
    val power: String = "",
    val powerUnit: PowerUnit = PowerUnit.WATTS,
    val annualKwh: String = "",
    val hours: String = "",
    val minutes: String = "0",
    val daysPerWeek: String = "7",
    val dutyCyclePct: String = "100",
    val standbyW: String = "",
    val standbyHours: String = "",
    val touMode: TouMode = TouMode.PERCENTAGES,
    val peakPct: String = "23.81",
    val flatPct: String = "23.81",
    val offPeakPct: String = "52.38",
    val startHour: String = "",
    val purchasePrice: String = "",
) {
    /** Cómo se introduce el consumo activo. */
    enum class InputMode { POWER, ENERGY_LABEL }

    /** Unidad en que el usuario escribe la potencia. */
    enum class PowerUnit { WATTS, KILOWATTS }

    /** Cómo se reparte el uso entre tramos 2.0TD. */
    enum class TouMode { PERCENTAGES, START_HOUR }

    /** Campos del formulario, para asociar cada error a su campo en la UI. */
    enum class Field {
        NAME,
        POWER,
        ANNUAL_KWH,
        HOURS,
        MINUTES,
        DAYS_PER_WEEK,
        DUTY_CYCLE,
        STANDBY_W,
        STANDBY_HOURS,
        TOU_PERCENTAGES,
        START_HOUR,
        PURCHASE_PRICE,
    }
}

/** Motivo por el que un campo no es válido. La UI muestra un mensaje traducido para cada uno. */
enum class ValidationError {
    /** Campo obligatorio vacío. */
    REQUIRED,

    /** El texto no es un número. */
    NOT_A_NUMBER,

    /** Número negativo donde no se permite. */
    NEGATIVE,

    /** Debe ser mayor que cero. */
    NOT_POSITIVE,

    /** Horas al día fuera de 0-24 (o horas + minutos > 24 h). */
    HOURS_OUT_OF_RANGE,

    /** Minutos fuera de 0-59. */
    MINUTES_OUT_OF_RANGE,

    /** Días por semana fuera de 1-7. */
    DAYS_OUT_OF_RANGE,

    /** Porcentaje fuera de 0-100. */
    PERCENT_OUT_OF_RANGE,

    /** Los porcentajes por tramo no suman 100. */
    PERCENTAGES_DO_NOT_ADD_UP,

    /** Hora de inicio fuera de 0-23. */
    HOUR_OF_DAY_OUT_OF_RANGE,

    /** Se esperaba un número entero. */
    NOT_AN_INTEGER,
}

/** Resultado de validar un [ApplianceForm]. */
sealed interface ApplianceValidation {
    /** El formulario es correcto y se ha convertido en [appliance]. */
    data class Valid(val appliance: Appliance) : ApplianceValidation

    /** Hay errores; como mucho uno por campo. */
    data class Invalid(val errors: Map<ApplianceForm.Field, ValidationError>) : ApplianceValidation
}

/**
 * Convierte un aparato guardado en formulario para editarlo.
 * Los decimales se escriben con punto; la UI puede cambiarlo por el separador de su idioma.
 */
fun Appliance.toForm(): ApplianceForm {
    val byPower = consumption as? Consumption.ByPower
    val label = consumption as? Consumption.ByEnergyLabel
    val percentages = touDistribution as? TouDistribution.Percentages
    val start = touDistribution as? TouDistribution.StartHour
    val defaults = ApplianceForm()
    fun java.math.BigDecimal.text() = stripTrailingZeros().toPlainString()
    return ApplianceForm(
        id = id,
        name = name,
        category = category,
        presetId = presetId,
        inputMode = if (label != null) ApplianceForm.InputMode.ENERGY_LABEL else ApplianceForm.InputMode.POWER,
        power = byPower?.powerW?.text() ?: "",
        powerUnit = ApplianceForm.PowerUnit.WATTS,
        annualKwh = label?.annualKwh?.text() ?: "",
        hours = byPower?.let { (it.usageMinutesPerDay / 60).toString() } ?: "",
        minutes = byPower?.let { (it.usageMinutesPerDay % 60).toString() } ?: "0",
        daysPerWeek = consumption.daysPerWeek.toString(),
        dutyCyclePct = byPower?.dutyCyclePct?.text() ?: "100",
        standbyW = standby.powerW.text(),
        standbyHours = standby.hoursPerDay.text(),
        touMode = if (start != null) ApplianceForm.TouMode.START_HOUR else ApplianceForm.TouMode.PERCENTAGES,
        peakPct = percentages?.peakPct?.text() ?: defaults.peakPct,
        flatPct = percentages?.flatPct?.text() ?: defaults.flatPct,
        offPeakPct = percentages?.offPeakPct?.text() ?: defaults.offPeakPct,
        startHour = start?.hour?.toString() ?: "",
        purchasePrice = purchasePrice?.text() ?: "",
    )
}

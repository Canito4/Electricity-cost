package com.wattcoste.domain.model

import java.math.BigDecimal

/**
 * Un electrodoméstico del hogar con todo lo necesario para calcular su consumo y coste.
 *
 * @property id identificador en la base de datos; 0 si aún no se ha guardado.
 * @property name nombre que le da el usuario.
 * @property category categoría (define icono y algunos consejos).
 * @property presetId id del preset del que se creó, si lo hay (ver [com.wattcoste.domain.preset.PresetCatalog]).
 * @property consumption cómo consume cuando está en uso: por potencia o por etiqueta energética.
 * @property standby consumo en espera; [StandbyUsage.NONE] si no tiene.
 * @property touDistribution cómo se reparte su uso entre los tramos de la tarifa 2.0TD.
 * @property purchasePrice precio de compra en euros, para calcular el periodo de retorno en el comparador.
 */
data class Appliance(
    val id: Long = 0,
    val name: String,
    val category: ApplianceCategory,
    val presetId: String? = null,
    val consumption: Consumption,
    val standby: StandbyUsage = StandbyUsage.NONE,
    val touDistribution: TouDistribution = TouDistribution.DEFAULT,
    val purchasePrice: BigDecimal? = null,
)

/** Forma de indicar el consumo activo de un electrodoméstico. */
sealed interface Consumption {
    /** Días por semana en que se usa el aparato (1-7). */
    val daysPerWeek: Int

    /**
     * Consumo calculado a partir de la potencia.
     *
     * @property powerW potencia nominal en vatios (la UI convierte kW a W antes de llegar aquí).
     * @property usageMinutesPerDay tiempo de uso al día, en minutos (horas × 60 + minutos).
     * @property daysPerWeek días de uso por semana (1-7).
     * @property dutyCyclePct porcentaje del tiempo de uso en que realmente consume a plena potencia
     *   (100 % por defecto; una nevera ronda el 35 % porque el compresor no funciona siempre).
     */
    data class ByPower(
        val powerW: BigDecimal,
        val usageMinutesPerDay: Int,
        override val daysPerWeek: Int,
        val dutyCyclePct: BigDecimal = BigDecimal(100),
    ) : Consumption

    /**
     * Consumo tomado de la etiqueta energética.
     *
     * Se asume uso todos los días: kWh_día = [annualKwh] / 365 y semana = kWh_día × 7.
     *
     * @property annualKwh consumo anual declarado en la etiqueta, en kWh/año.
     */
    data class ByEnergyLabel(val annualKwh: BigDecimal) : Consumption {
        override val daysPerWeek: Int get() = 7
    }
}

/**
 * Consumo en espera (standby). Se cuenta los 7 días de la semana, se use o no el aparato.
 *
 * @property powerW potencia en espera en vatios.
 * @property hoursPerDay horas al día en espera (0-24).
 */
data class StandbyUsage(val powerW: BigDecimal, val hoursPerDay: BigDecimal) {
    companion object {
        /** Sin consumo en espera. */
        val NONE = StandbyUsage(BigDecimal.ZERO, BigDecimal.ZERO)
    }
}

/** Cómo se reparte el uso activo del aparato entre los tramos de la tarifa 2.0TD. */
sealed interface TouDistribution {
    /**
     * Reparto indicado por el usuario en porcentajes. Deben sumar 100.
     */
    data class Percentages(val peakPct: BigDecimal, val flatPct: BigDecimal, val offPeakPct: BigDecimal) :
        TouDistribution

    /**
     * El aparato se enciende cada día a [hour] (0-23) y funciona sus minutos de uso seguidos.
     * La app calcula qué parte cae en cada tramo.
     */
    data class StartHour(val hour: Int) : TouDistribution

    companion object {
        /**
         * Reparto por defecto: proporcional a las horas de cada tramo en una semana
         * (40 h punta, 40 h llano y 88 h valle de 168 h), es decir, uso "repartido" a lo largo del tiempo.
         */
        val DEFAULT: TouDistribution = Percentages(
            peakPct = BigDecimal("23.81"),
            flatPct = BigDecimal("23.81"),
            offPeakPct = BigDecimal("52.38"),
        )
    }
}

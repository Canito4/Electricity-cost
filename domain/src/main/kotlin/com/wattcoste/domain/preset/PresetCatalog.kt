package com.wattcoste.domain.preset

import com.wattcoste.domain.model.ApplianceCategory
import com.wattcoste.domain.model.ApplianceCategory.AIR_CONDITIONER
import com.wattcoste.domain.model.ApplianceCategory.COMPUTER
import com.wattcoste.domain.model.ApplianceCategory.COOKTOP
import com.wattcoste.domain.model.ApplianceCategory.DISHWASHER
import com.wattcoste.domain.model.ApplianceCategory.DRYER
import com.wattcoste.domain.model.ApplianceCategory.EV_CHARGER
import com.wattcoste.domain.model.ApplianceCategory.FREEZER
import com.wattcoste.domain.model.ApplianceCategory.FRIDGE
import com.wattcoste.domain.model.ApplianceCategory.HAIR_DRYER
import com.wattcoste.domain.model.ApplianceCategory.HEATER
import com.wattcoste.domain.model.ApplianceCategory.IRON
import com.wattcoste.domain.model.ApplianceCategory.LIGHTING
import com.wattcoste.domain.model.ApplianceCategory.MICROWAVE
import com.wattcoste.domain.model.ApplianceCategory.OTHER
import com.wattcoste.domain.model.ApplianceCategory.OVEN
import com.wattcoste.domain.model.ApplianceCategory.ROUTER
import com.wattcoste.domain.model.ApplianceCategory.SMALL_KITCHEN
import com.wattcoste.domain.model.ApplianceCategory.TV
import com.wattcoste.domain.model.ApplianceCategory.WASHING_MACHINE
import com.wattcoste.domain.model.ApplianceCategory.WATER_HEATER
import java.math.BigDecimal

/**
 * Catálogo de electrodomésticos típicos con valores ESTIMADOS (potencia, ciclo, uso y standby).
 *
 * Son cifras orientativas de un hogar medio, no medidas de un modelo concreto. La UI lo indica
 * y todos los valores son editables al crear el aparato.
 */
object PresetCatalog {

    /** Lista completa de presets, en el orden en que se muestran. */
    val all: List<AppliancePreset> = listOf(
        // Frío: funcionan 24 h, pero el compresor solo trabaja parte del tiempo (ciclo de trabajo).
        preset("fridge", FRIDGE, w = "150", duty = "35", minutes = 24 * 60, days = 7),
        preset("freezer", FREEZER, w = "120", duty = "40", minutes = 24 * 60, days = 7),
        // Lavado: la resistencia que calienta el agua solo funciona parte del programa.
        preset(
            "washing_machine",
            WASHING_MACHINE,
            w = "2000",
            duty = "40",
            minutes = 90,
            days = 4,
            sbW = "1",
            sbH = "22.5",
        ),
        preset("dryer", DRYER, w = "2500", duty = "70", minutes = 90, days = 3, sbW = "1", sbH = "22.5"),
        preset("dishwasher", DISHWASHER, w = "1800", duty = "50", minutes = 120, days = 5, sbW = "1", sbH = "22"),
        // Cocina.
        preset("oven", OVEN, w = "2200", duty = "60", minutes = 45, days = 3, sbW = "2", sbH = "23"),
        preset("induction_cooktop", COOKTOP, w = "2000", duty = "50", minutes = 60, days = 7, sbW = "1", sbH = "23"),
        preset("ceramic_cooktop", COOKTOP, w = "1800", duty = "60", minutes = 60, days = 7),
        preset("microwave", MICROWAVE, w = "900", duty = "100", minutes = 10, days = 7, sbW = "2", sbH = "23.8"),
        preset("kettle", SMALL_KITCHEN, w = "2000", duty = "100", minutes = 10, days = 7),
        preset(
            "coffee_maker",
            SMALL_KITCHEN,
            w = "1200",
            duty = "100",
            minutes = 15,
            days = 7,
            sbW = "1",
            sbH = "23.7",
        ),
        // Ocio y oficina.
        preset("tv", TV, w = "100", duty = "100", minutes = 4 * 60, days = 7, sbW = "0.5", sbH = "20"),
        preset(
            "desktop_computer",
            COMPUTER,
            w = "150",
            duty = "100",
            minutes = 4 * 60,
            days = 5,
            sbW = "2",
            sbH = "20",
        ),
        preset("laptop", COMPUTER, w = "50", duty = "100", minutes = 6 * 60, days = 5, sbW = "1", sbH = "18"),
        preset("game_console", TV, w = "150", duty = "100", minutes = 2 * 60, days = 7, sbW = "1", sbH = "22"),
        preset("router", ROUTER, w = "10", duty = "100", minutes = 24 * 60, days = 7),
        // Climatización y agua caliente.
        preset(
            "air_conditioner",
            AIR_CONDITIONER,
            w = "1000",
            duty = "60",
            minutes = 6 * 60,
            days = 7,
            sbW = "2",
            sbH = "18",
        ),
        preset("electric_heater", HEATER, w = "1500", duty = "70", minutes = 5 * 60, days = 7),
        preset("water_heater", WATER_HEATER, w = "1500", duty = "100", minutes = 3 * 60, days = 7),
        // Cuidado personal y hogar.
        preset("iron", IRON, w = "2200", duty = "50", minutes = 30, days = 2),
        preset("hair_dryer", HAIR_DRYER, w = "1800", duty = "100", minutes = 10, days = 7),
        preset("vacuum_cleaner", OTHER, w = "800", duty = "100", minutes = 30, days = 3),
        preset("led_bulb", LIGHTING, w = "9", duty = "100", minutes = 5 * 60, days = 7),
        // Coche eléctrico: carga a 16 A (3,7 kW) unas 3 h, 5 días a la semana.
        preset("ev_charger", EV_CHARGER, w = "3700", duty = "100", minutes = 3 * 60, days = 5),
    )

    /** Busca un preset por id; `null` si no existe. */
    fun byId(id: String): AppliancePreset? = all.firstOrNull { it.id == id }

    /** Presets de una categoría. */
    fun byCategory(category: ApplianceCategory): List<AppliancePreset> = all.filter { it.category == category }

    private fun preset(
        id: String,
        category: ApplianceCategory,
        w: String,
        duty: String,
        minutes: Int,
        days: Int,
        sbW: String = "0",
        sbH: String = "0",
    ) = AppliancePreset(
        id = id,
        category = category,
        powerW = BigDecimal(w),
        dutyCyclePct = BigDecimal(duty),
        usageMinutesPerDay = minutes,
        daysPerWeek = days,
        standbyW = BigDecimal(sbW),
        standbyHoursPerDay = BigDecimal(sbH),
    )
}

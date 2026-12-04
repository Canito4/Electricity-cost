package com.wattcoste.ui.components

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.Countertops
import androidx.compose.material.icons.outlined.DryCleaning
import androidx.compose.material.icons.outlined.ElectricCar
import androidx.compose.material.icons.outlined.Iron
import androidx.compose.material.icons.outlined.Kitchen
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.Microwave
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Shower
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import com.wattcoste.R
import com.wattcoste.domain.model.ApplianceCategory

/** Icono de Material asociado a cada categoría. */
val ApplianceCategory.icon: ImageVector
    get() = when (this) {
        ApplianceCategory.FRIDGE -> Icons.Outlined.Kitchen
        ApplianceCategory.FREEZER -> Icons.Outlined.AcUnit
        ApplianceCategory.WASHING_MACHINE -> Icons.Outlined.LocalLaundryService
        ApplianceCategory.DRYER -> Icons.Outlined.DryCleaning
        ApplianceCategory.DISHWASHER -> Icons.Outlined.Countertops
        ApplianceCategory.OVEN -> Icons.Outlined.Whatshot
        ApplianceCategory.COOKTOP -> Icons.Outlined.SoupKitchen
        ApplianceCategory.MICROWAVE -> Icons.Outlined.Microwave
        ApplianceCategory.SMALL_KITCHEN -> Icons.Outlined.Countertops
        ApplianceCategory.TV -> Icons.Outlined.Tv
        ApplianceCategory.COMPUTER -> Icons.Outlined.Computer
        ApplianceCategory.AIR_CONDITIONER -> Icons.Outlined.Air
        ApplianceCategory.HEATER -> Icons.Outlined.Thermostat
        ApplianceCategory.WATER_HEATER -> Icons.Outlined.Shower
        ApplianceCategory.IRON -> Icons.Outlined.Iron
        ApplianceCategory.HAIR_DRYER -> Icons.Outlined.WbSunny
        ApplianceCategory.ROUTER -> Icons.Outlined.Router
        ApplianceCategory.LIGHTING -> Icons.Outlined.Lightbulb
        ApplianceCategory.EV_CHARGER -> Icons.Outlined.ElectricCar
        ApplianceCategory.OTHER -> Icons.Outlined.Bolt
    }

/** Nombre traducido de cada categoría. */
@get:StringRes
val ApplianceCategory.labelRes: Int
    get() = when (this) {
        ApplianceCategory.FRIDGE -> R.string.category_fridge
        ApplianceCategory.FREEZER -> R.string.category_freezer
        ApplianceCategory.WASHING_MACHINE -> R.string.category_washing_machine
        ApplianceCategory.DRYER -> R.string.category_dryer
        ApplianceCategory.DISHWASHER -> R.string.category_dishwasher
        ApplianceCategory.OVEN -> R.string.category_oven
        ApplianceCategory.COOKTOP -> R.string.category_cooktop
        ApplianceCategory.MICROWAVE -> R.string.category_microwave
        ApplianceCategory.SMALL_KITCHEN -> R.string.category_small_kitchen
        ApplianceCategory.TV -> R.string.category_tv
        ApplianceCategory.COMPUTER -> R.string.category_computer
        ApplianceCategory.AIR_CONDITIONER -> R.string.category_air_conditioner
        ApplianceCategory.HEATER -> R.string.category_heater
        ApplianceCategory.WATER_HEATER -> R.string.category_water_heater
        ApplianceCategory.IRON -> R.string.category_iron
        ApplianceCategory.HAIR_DRYER -> R.string.category_hair_dryer
        ApplianceCategory.ROUTER -> R.string.category_router
        ApplianceCategory.LIGHTING -> R.string.category_lighting
        ApplianceCategory.EV_CHARGER -> R.string.category_ev_charger
        ApplianceCategory.OTHER -> R.string.category_other
    }

/**
 * Nombre traducido de un preset a partir de su id (ver `PresetCatalog`).
 * Devuelve [R.string.category_other] para ids desconocidos.
 */
@StringRes
fun presetNameRes(presetId: String): Int = when (presetId) {
    "fridge" -> R.string.preset_fridge
    "freezer" -> R.string.preset_freezer
    "washing_machine" -> R.string.preset_washing_machine
    "dryer" -> R.string.preset_dryer
    "dishwasher" -> R.string.preset_dishwasher
    "oven" -> R.string.preset_oven
    "induction_cooktop" -> R.string.preset_induction_cooktop
    "ceramic_cooktop" -> R.string.preset_ceramic_cooktop
    "microwave" -> R.string.preset_microwave
    "kettle" -> R.string.preset_kettle
    "coffee_maker" -> R.string.preset_coffee_maker
    "tv" -> R.string.preset_tv
    "desktop_computer" -> R.string.preset_desktop_computer
    "laptop" -> R.string.preset_laptop
    "game_console" -> R.string.preset_game_console
    "router" -> R.string.preset_router
    "air_conditioner" -> R.string.preset_air_conditioner
    "electric_heater" -> R.string.preset_electric_heater
    "water_heater" -> R.string.preset_water_heater
    "iron" -> R.string.preset_iron
    "hair_dryer" -> R.string.preset_hair_dryer
    "vacuum_cleaner" -> R.string.preset_vacuum_cleaner
    "led_bulb" -> R.string.preset_led_bulb
    "ev_charger" -> R.string.preset_ev_charger
    else -> R.string.category_other
}

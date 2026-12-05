package com.wattcoste.ui.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag

/** Etiquetas que usan los tests de UI para encontrar elementos. */
object TestTags {
    const val ADD_BUTTON = "add_button"
    const val SAVE_BUTTON = "save_button"
    const val PRESET_SEARCH = "preset_search"
    const val ANNUAL_COST = "annual_cost"
    const val HOME_TOTAL_YEAR = "home_total_year"
    const val NAME_FIELD = "name_field"
    const val POWER_FIELD = "power_field"
    const val HOURS_FIELD = "hours_field"
    const val ANNUAL_SAVING = "annual_saving"
    const val PAYBACK = "payback"
    const val PIE_CHART = "pie_chart"
    const val TARIFF_PRESETS_BUTTON = "tariff_presets_button"
    const val READ_BILL_BUTTON = "read_bill_button"
    const val BILL_PICK_IMAGE = "bill_pick_image"
    const val BILL_SIMPLE_PRICE = "bill_simple_price"
    const val BILL_SAVE = "bill_save"
    const val SETTINGS_SIMPLE_PRICE = "settings_simple_price"

    /** Etiqueta del botón de un preset. */
    fun preset(id: String) = "preset_$id"

    /** Etiqueta de una tarifa típica en la lista. */
    fun tariffPreset(id: String) = "tariff_preset_$id"
}

/** Alias de [testTag] para usar en los componentes comunes. */
fun Modifier.testTagCompat(tag: String): Modifier = testTag(tag)

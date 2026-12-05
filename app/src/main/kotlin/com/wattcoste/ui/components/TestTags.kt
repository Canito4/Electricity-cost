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

    /** Etiqueta del botón de un preset. */
    fun preset(id: String) = "preset_$id"
}

/** Alias de [testTag] para usar en los componentes comunes. */
fun Modifier.testTagCompat(tag: String): Modifier = testTag(tag)

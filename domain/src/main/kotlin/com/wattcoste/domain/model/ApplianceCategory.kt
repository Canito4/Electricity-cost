package com.wattcoste.domain.model

/**
 * Categoría de un electrodoméstico. La UI asocia a cada categoría un icono y un nombre traducido.
 *
 * [isShiftable] indica si es habitual poder retrasar su uso a horas más baratas
 * (lavadora, lavavajillas, carga del coche...). Lo usan los consejos de ahorro.
 */
enum class ApplianceCategory(val isShiftable: Boolean) {
    FRIDGE(isShiftable = false),
    FREEZER(isShiftable = false),
    WASHING_MACHINE(isShiftable = true),
    DRYER(isShiftable = true),
    DISHWASHER(isShiftable = true),
    OVEN(isShiftable = false),
    COOKTOP(isShiftable = false),
    MICROWAVE(isShiftable = false),
    SMALL_KITCHEN(isShiftable = false),
    TV(isShiftable = false),
    COMPUTER(isShiftable = false),
    AIR_CONDITIONER(isShiftable = false),
    HEATER(isShiftable = false),
    WATER_HEATER(isShiftable = true),
    IRON(isShiftable = true),
    HAIR_DRYER(isShiftable = false),
    ROUTER(isShiftable = false),
    LIGHTING(isShiftable = false),
    EV_CHARGER(isShiftable = true),
    OTHER(isShiftable = false),
}

package com.wattcoste.ui.navigation

import kotlinx.serialization.Serializable

/*
 * Rutas tipadas de Navigation Compose. Cada pantalla es una clase serializable;
 * los argumentos (p. ej. el id del aparato) son propiedades de la clase.
 */

/** Inicio / Mi hogar. */
@Serializable
data object HomeRoute

/** Alta (id = 0) o edición de un electrodoméstico. */
@Serializable
data class EditorRoute(val id: Long = 0)

/** Resultado detallado de un electrodoméstico guardado. */
@Serializable
data class ResultRoute(val id: Long)

/** Ajustes de tarifa e impuestos. */
@Serializable
data object SettingsRoute

/** Comparador de escenarios y modelos. */
@Serializable
data object CompareRoute

/** Mejor hora según el PVPC del día. */
@Serializable
data object PvpcRoute

/** Leer el precio de la energía de una foto de la factura. */
@Serializable
data object BillScanRoute

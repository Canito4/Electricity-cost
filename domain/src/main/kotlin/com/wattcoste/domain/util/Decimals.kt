package com.wattcoste.domain.util

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Utilidades de aritmética decimal para todos los cálculos de energía y dinero.
 *
 * Reglas del proyecto:
 * - Todos los importes y cantidades de energía son [BigDecimal]; nunca `Double`.
 * - Las sumas y multiplicaciones son exactas (BigDecimal no pierde precisión en ellas).
 * - Solo las divisiones necesitan redondeo; se hacen con [DIVISION_SCALE] decimales y
 *   [RoundingMode.HALF_EVEN] para no acumular sesgo.
 * - El redondeo a 2 decimales para mostrar se hace únicamente en la capa de UI.
 */
object Decimals {
    /** Decimales que se conservan al dividir. Muy por encima de lo que se muestra al usuario. */
    const val DIVISION_SCALE: Int = 16

    /** Modo de redondeo de las divisiones internas (redondeo del banquero). */
    val DIVISION_ROUNDING: RoundingMode = RoundingMode.HALF_EVEN

    val HUNDRED: BigDecimal = BigDecimal(100)
    val THOUSAND: BigDecimal = BigDecimal(1000)
    val SIXTY: BigDecimal = BigDecimal(60)

    /** Divide [dividend] entre [divisor] con la escala y el redondeo del proyecto. */
    fun divide(dividend: BigDecimal, divisor: BigDecimal): BigDecimal =
        dividend.divide(divisor, DIVISION_SCALE, DIVISION_ROUNDING)

    /** Convierte un porcentaje (p. ej. 21) en fracción (0,21). */
    fun percentToFraction(percent: BigDecimal): BigDecimal = divide(percent, HUNDRED)

    /**
     * Interpreta un texto introducido por el usuario como número decimal.
     *
     * Acepta tanto coma como punto decimal ("1,5" y "1.5") y espacios alrededor.
     * Devuelve `null` si el texto está vacío o no es un número válido.
     */
    fun parseOrNull(text: String?): BigDecimal? {
        val normalized = text?.trim()?.replace(',', '.') ?: return null
        if (normalized.isEmpty()) return null
        return normalized.toBigDecimalOrNull()
    }
}

/** Atajo legible para crear un [BigDecimal] desde un literal de texto exacto, p. ej. `"0.15".bd`. */
val String.bd: BigDecimal get() = BigDecimal(this)

/** Atajo para convertir un entero en [BigDecimal]. */
val Int.bd: BigDecimal get() = BigDecimal(this)

/** Suma una colección de [BigDecimal]; devuelve cero si está vacía. */
fun Iterable<BigDecimal>.sumDecimals(): BigDecimal = fold(BigDecimal.ZERO) { acc, value -> acc + value }

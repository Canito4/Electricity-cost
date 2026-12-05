package com.wattcoste.ui.format

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

/**
 * Formatea números según el idioma del usuario (en es-ES: coma decimal y "€" detrás).
 *
 * Aquí, y solo aquí, se redondea: los cálculos mantienen toda la precisión.
 */
class Formatters(private val locale: Locale) {

    /** Importe en euros con 2 decimales, p. ej. "0,38 €". */
    fun money(value: BigDecimal): String = NumberFormat.getCurrencyInstance(locale).apply {
        currency = EURO
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }.format(value.setScale(2, RoundingMode.HALF_UP))

    /** Precio por kWh con 4 decimales, p. ej. "0,1500". */
    fun pricePerKwh(value: BigDecimal): String = decimal(value, 4, 4)

    /** Energía en kWh con hasta 2 decimales, p. ej. "1,26". */
    fun kwh(value: BigDecimal): String = decimal(value, 0, 2)

    /** Porcentaje sin decimales o con 1, p. ej. "23,8". */
    fun percent(value: BigDecimal): String = decimal(value, 0, 1)

    /** Kilos con 1 decimal. */
    fun kg(value: BigDecimal): String = decimal(value, 0, 1)

    /** Años con 1 decimal. */
    fun years(value: BigDecimal): String = decimal(value, 1, 1)

    /** Número genérico con el número de decimales indicado. */
    fun decimal(value: BigDecimal, minDecimals: Int, maxDecimals: Int): String =
        NumberFormat.getNumberInstance(locale).apply {
            minimumFractionDigits = minDecimals
            maximumFractionDigits = maxDecimals
            isGroupingUsed = true
        }.format(value.setScale(maxDecimals, RoundingMode.HALF_UP))

    /** Número para un campo de texto editable (sin separador de miles), con la coma del idioma. */
    fun editable(value: BigDecimal): String {
        val separator = java.text.DecimalFormatSymbols.getInstance(locale).decimalSeparator
        return value.stripTrailingZeros().toPlainString().replace('.', separator)
    }

    private companion object {
        val EURO: Currency = Currency.getInstance("EUR")
    }
}

/** Formateadores para el idioma actual de la interfaz. */
@Composable
@ReadOnlyComposable
fun rememberFormatters(): Formatters = Formatters(LocalConfiguration.current.locales[0])

package com.wattcoste.domain.usecase

import com.wattcoste.domain.model.BillReading
import com.wattcoste.domain.model.TouPeriod
import com.wattcoste.domain.util.Decimals
import java.math.BigDecimal
import java.text.Normalizer
import javax.inject.Inject

/**
 * Busca el precio de la energía (€/kWh) en el texto reconocido de una factura eléctrica.
 *
 * Reglas, pensadas para las facturas españolas en castellano o catalán:
 * - Solo cuenta números con decimales seguidos de «€/kWh» (o «EUR/kWh», «€ kWh», «/kWh»). Así se
 *   ignoran los kWh consumidos y el término de potencia (€/kW día).
 * - Se descartan las líneas de peajes y cargos, potencia, descuentos, impuestos, alquiler, bono
 *   social y compensación de excedentes, porque no son el precio de la energía que se paga.
 * - El tramo se reconoce por «punta/P1», «llano/pla/P2» y «valle/vall/P3» en la misma línea (la
 *   palabra más cercana antes del precio) o, si no hay, en la línea anterior.
 * - Se aceptan precios entre 0,01 y 1 €/kWh; fuera de ese rango casi seguro es un error de lectura.
 * - Si se repite un tramo, vale el primero. Si los tres tramos tienen el mismo precio, se toma
 *   también como precio único.
 */
class ParseBillTextUseCase @Inject constructor() {

    operator fun invoke(text: String): BillReading {
        val lines = text.lines().map(::normalize).filter { it.isNotBlank() }
        val periodPrices = mutableMapOf<TouPeriod, BigDecimal>()
        var genericPrice: BigDecimal? = null

        lines.forEachIndexed { index, line ->
            if (EXCLUDED.containsMatchIn(line)) return@forEachIndexed
            PRICE.findAll(line).forEach { match ->
                val price = Decimals.parseOrNull(match.groupValues[1]) ?: return@forEach
                if (price < MIN_PRICE || price > MAX_PRICE) return@forEach
                val period = periodBefore(line, match.range.first)
                    ?: periodIn(line)
                    ?: lines.getOrNull(index - 1)?.takeIf { !PRICE.containsMatchIn(it) }?.let(::periodIn)
                if (period == null) {
                    if (genericPrice == null) genericPrice = price
                } else {
                    periodPrices.putIfAbsent(period, price)
                }
            }
        }

        val peak = periodPrices[TouPeriod.PEAK]
        val flat = periodPrices[TouPeriod.FLAT]
        val offPeak = periodPrices[TouPeriod.OFF_PEAK]
        val sameForAll = peak != null &&
            flat != null &&
            offPeak != null &&
            peak.compareTo(flat) == 0 &&
            peak.compareTo(offPeak) == 0
        return BillReading(
            simplePrice = genericPrice ?: peak.takeIf { sameForAll },
            peakPrice = peak,
            flatPrice = flat,
            offPeakPrice = offPeak,
        )
    }

    /** Tramo de la última palabra clave que aparece antes de [end] en la línea. */
    private fun periodBefore(line: String, end: Int): TouPeriod? = PERIODS
        .flatMap { (period, regex) -> regex.findAll(line.substring(0, end)).map { it.range.last to period }.toList() }
        .maxByOrNull { it.first }
        ?.second

    /** Tramo de la línea si solo menciona uno. */
    private fun periodIn(line: String): TouPeriod? =
        PERIODS.filter { (_, regex) -> regex.containsMatchIn(line) }.singleOrNull()?.first

    /** Minúsculas, sin tildes y con espacios simples, para que las búsquedas sean robustas. */
    private fun normalize(line: String): String = Normalizer.normalize(line, Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase()
        .replace(WHITESPACE, " ")
        .trim()

    private companion object {
        val MIN_PRICE = BigDecimal("0.01")
        val MAX_PRICE = BigDecimal.ONE

        val DIACRITICS = Regex("\\p{Mn}+")
        val WHITESPACE = Regex("\\s+")

        /** Número con decimales seguido de la unidad €/kWh en sus variantes habituales. */
        val PRICE = Regex(
            "(?<![\\d.,])(\\d{1,2}[.,]\\d{1,6})\\s*(?:(?:€|eur(?:os)?|e)\\s*/?\\s*|/\\s*)kwh",
        )

        /** Conceptos que llevan €/kWh pero no son el precio de la energía. */
        val EXCLUDED = Regex(
            "potencia|peaje|cargos?\\b|descuento|\\bdto\\b|impuesto|\\biva\\b|alquiler|bono social|" +
                "excedent|compensacio|autoconsum|vertid",
        )

        val PERIODS = listOf(
            TouPeriod.PEAK to Regex("\\b(?:punta|p1)\\b"),
            TouPeriod.FLAT to Regex("\\b(?:llano|pla|p2)\\b"),
            TouPeriod.OFF_PEAK to Regex("\\b(?:valle|vall|p3)\\b"),
        )
    }
}

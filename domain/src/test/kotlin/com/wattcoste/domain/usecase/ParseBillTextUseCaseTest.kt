package com.wattcoste.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.wattcoste.domain.model.BillReading
import com.wattcoste.domain.model.TariffMode
import com.wattcoste.domain.util.bd
import org.junit.jupiter.api.Test

class ParseBillTextUseCaseTest {
    private val parse = ParseBillTextUseCase()

    @Test
    fun `factura de precio unico`() {
        val text = """
            DETALLE DE LA FACTURA
            Potencia contratada 4,6 kW x 30 días x 0,108192 €/kW día   14,93 €
            Energía consumida 245 kWh x 0,1299 €/kWh   31,83 €
            Impuesto eléctrico 5,11269632 %   2,39 €
        """.trimIndent()

        val reading = parse(text)

        assertThat(reading.simplePrice).isEqualTo("0.1299".bd)
        assertThat(reading.hasPeriodPrices).isFalse()
        assertThat(reading.suggestedMode).isEqualTo(TariffMode.SIMPLE)
    }

    @Test
    fun `factura 2_0TD con un tramo por linea`() {
        val text = """
            Término de energía
            Consumo Punta 52 kWh x 0,197340 €/kWh 10,26 €
            Consumo Llano 61 kWh x 0,147120 €/kWh 8,97 €
            Consumo Valle 132 kWh x 0,087450 €/kWh 11,54 €
        """.trimIndent()

        val reading = parse(text)

        assertThat(reading).isEqualTo(
            BillReading(peakPrice = "0.197340".bd, flatPrice = "0.147120".bd, offPeakPrice = "0.087450".bd),
        )
        assertThat(reading.suggestedMode).isEqualTo(TariffMode.TIME_OF_USE)
    }

    @Test
    fun `tramos P1 P2 P3 en una misma linea con punto decimal y EUR`() {
        val reading = parse("Precio energía P1: 0.21 EUR/kWh P2: 0.16 EUR/kWh P3: 0.10 EUR/kWh")

        assertThat(reading.peakPrice).isEqualTo("0.21".bd)
        assertThat(reading.flatPrice).isEqualTo("0.16".bd)
        assertThat(reading.offPeakPrice).isEqualTo("0.10".bd)
    }

    @Test
    fun `factura en catalan con punta pla i vall`() {
        val text = """
            Energia consumida punta 40 kWh x 0,2050 €/kWh
            Energia consumida pla 55 kWh x 0,1500 €/kWh
            Energia consumida vall 120 kWh x 0,0900 €/kWh
        """.trimIndent()

        val reading = parse(text)

        assertThat(reading.peakPrice).isEqualTo("0.2050".bd)
        assertThat(reading.flatPrice).isEqualTo("0.1500".bd)
        assertThat(reading.offPeakPrice).isEqualTo("0.0900".bd)
    }

    @Test
    fun `el tramo puede estar en la linea anterior al precio`() {
        val text = """
            Valle
            120 kWh x 0,085 €/kWh
        """.trimIndent()

        assertThat(parse(text).offPeakPrice).isEqualTo("0.085".bd)
    }

    @Test
    fun `ignora peajes, cargos, excedentes, descuentos y termino de potencia`() {
        val text = """
            Peajes y cargos P1 52 kWh x 0,092 €/kWh
            Compensación de excedentes 80 kWh x 0,06 €/kWh
            Descuento 10 % sobre energía 0,013 €/kWh
            Potencia P1 4,6 kW x 0,0753 €/kW día
            Energía P1 52 kWh x 0,1850 €/kWh
        """.trimIndent()

        val reading = parse(text)

        assertThat(reading.peakPrice).isEqualTo("0.1850".bd)
        assertThat(reading.simplePrice).isNull()
    }

    @Test
    fun `admite variantes de la unidad que deja el OCR`() {
        assertThat(parse("Precio 0,135 € / kWh").simplePrice).isEqualTo("0.135".bd)
        assertThat(parse("Precio 0,135€/KWh").simplePrice).isEqualTo("0.135".bd)
        assertThat(parse("Precio 0,135 €kWh").simplePrice).isEqualTo("0.135".bd)
        assertThat(parse("Precio 0,135 /kWh").simplePrice).isEqualTo("0.135".bd)
    }

    @Test
    fun `descarta precios fuera de rango y kWh consumidos`() {
        assertThat(parse("Consumo 245,50 kWh").isEmpty).isTrue()
        assertThat(parse("Precio 12,50 €/kWh").isEmpty).isTrue()
        assertThat(parse("Precio 0,001 €/kWh").isEmpty).isTrue()
    }

    @Test
    fun `si un tramo se repite vale el primero`() {
        val text = """
            Punta 0,20 €/kWh
            Punta 0,25 €/kWh
        """.trimIndent()

        assertThat(parse(text).peakPrice).isEqualTo("0.20".bd)
    }

    @Test
    fun `tres tramos con el mismo precio se proponen como precio unico`() {
        val text = """
            P1 0,1400 €/kWh
            P2 0,1400 €/kWh
            P3 0,1400 €/kWh
        """.trimIndent()

        val reading = parse(text)

        assertThat(reading.simplePrice).isEqualTo("0.1400".bd)
        assertThat(reading.suggestedMode).isEqualTo(TariffMode.SIMPLE)
    }

    @Test
    fun `texto sin precios da una lectura vacia`() {
        val reading = parse("Hola, esto no es una factura")
        assertThat(reading.isEmpty).isTrue()
        assertThat(reading.suggestedMode).isEqualTo(TariffMode.SIMPLE)
    }
}
